package com.servicesgraph.core.analysis;

import com.servicesgraph.core.config.AnalysisConfig;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import com.servicesgraph.core.model.UseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Orchestrates bytecode analysis for directories and JAR files.
 *
 * <p>This is the main entry point for analyzing compiled Java code. It discovers
 * all {@code .class} files in a given directory or JAR, delegates to
 * {@link ClassAnalyzer} for each file, and aggregates results into a single
 * {@link Graph}.</p>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * BytecodeAnalyzer analyzer = new BytecodeAnalyzer();
 *
 * // Analyze a directory of compiled classes
 * AnalysisResult result = analyzer.analyzeDirectory(Path.of("target/classes"));
 *
 * // Analyze a JAR file
 * AnalysisResult result = analyzer.analyzeJar(Path.of("lib/myapp.jar"));
 *
 * // Auto-detect (directory or JAR)
 * AnalysisResult result = analyzer.analyze(path);
 * }</pre>
 *
 * <h2>Graceful Degradation</h2>
 * <p>If malformed class files are encountered, they are skipped and a warning
 * is logged. Analysis continues with the remaining files. All warnings are
 * collected in the {@link AnalysisResult}.</p>
 *
 * <p><strong>Thread Safety:</strong> This class is <em>not</em> thread-safe.
 * It maintains mutable state ({@code analyzedClassNames}) across analysis phases.
 * Each instance should be used from a single thread only.</p>
 *
 * @see ClassAnalyzer
 * @see AnalysisResult
 * @see Graph
 */
public class BytecodeAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(BytecodeAnalyzer.class);

    private final ClassAnalyzer classAnalyzer;
    private final SpringDiResolver springDiResolver;
    private AnalysisConfig analysisConfig;
    private final Set<String> analyzedClassNames = new HashSet<>();
    private final List<ClassAnalyzer.Result> classResults = new ArrayList<>();
    private List<Pattern> scopeIncludePatterns = List.of();
    private List<Pattern> scopeExcludePatterns = List.of();

    /**
     * Creates a new BytecodeAnalyzer with default settings.
     */
    public BytecodeAnalyzer() {
        this.classAnalyzer = new ClassAnalyzer();
        this.springDiResolver = new SpringDiResolver();
    }

    /**
     * Sets the analysis configuration for entry point detection rules.
     *
     * @param analysisConfig the configuration (null uses defaults)
     */
    public void setAnalysisConfig(AnalysisConfig analysisConfig) {
        this.analysisConfig = analysisConfig;
        compileScopePatterns();
    }

    /**
     * Pre-compiles scope include/exclude patterns for performance.
     */
    private void compileScopePatterns() {
        if (analysisConfig != null && analysisConfig.getAnalysis().hasPatterns()) {
            scopeIncludePatterns = PatternMatcher.compileGlobPatterns(
                    analysisConfig.getAnalysis().getInclude());
            scopeExcludePatterns = PatternMatcher.compileGlobPatterns(
                    analysisConfig.getAnalysis().getExclude());
        } else {
            scopeIncludePatterns = List.of();
            scopeExcludePatterns = List.of();
        }
    }

    /**
     * Checks if a class should be excluded based on analysis scope configuration.
     *
     * <p>Filtering logic:</p>
     * <ul>
     *   <li>If no scope patterns are configured, the class is included (returns false).</li>
     *   <li>If include patterns exist, the class must match at least one.</li>
     *   <li>If exclude patterns exist and the class matches any, it is excluded (exclude wins).</li>
     * </ul>
     *
     * @param className the fully-qualified class name
     * @return true if the class should be excluded from analysis
     */
    private boolean isExcludedByScope(String className) {
        if (className == null) {
            return false;
        }
        if (scopeIncludePatterns.isEmpty() && scopeExcludePatterns.isEmpty()) {
            return false;
        }
        if (!scopeIncludePatterns.isEmpty()) {
            if (!PatternMatcher.matchesAny(className, scopeIncludePatterns)) {
                return true;
            }
        }
        if (!scopeExcludePatterns.isEmpty()) {
            return PatternMatcher.matchesAny(className, scopeExcludePatterns);
        }
        return false;
    }

    /**
     * Analyzes a path, auto-detecting whether it's a directory or JAR file.
     *
     * @param path the path to analyze (directory or JAR file)
     * @return the analysis result
     * @throws IOException          if an I/O error occurs
     * @throws NullPointerException if path is null
     */
    public AnalysisResult analyze(Path path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");

        if (Files.isDirectory(path)) {
            return analyzeDirectory(path);
        } else if (path.toString().toLowerCase().endsWith(".jar")) {
            return analyzeJar(path);
        } else {
            throw new IllegalArgumentException(
                    "Path must be a directory or JAR file: " + path
            );
        }
    }

    /**
     * Analyzes all class files in a directory recursively.
     *
     * @param directory the directory containing compiled classes
     * @return the analysis result
     * @throws IOException          if an I/O error occurs
     * @throws NullPointerException if directory is null
     */
    public AnalysisResult analyzeDirectory(Path directory) throws IOException {
        Objects.requireNonNull(directory, "directory must not be null");

        log.info("Starting analysis of directory: {}", directory);

        analyzedClassNames.clear();
        classResults.clear();
        Graph graph = new Graph();
        AnalysisResult.Builder resultBuilder = AnalysisResult.builder().graph(graph);

        try (Stream<Path> paths = Files.walk(directory)) {
            paths.filter(p -> p.toString().endsWith(".class"))
                    .forEach(classFile -> analyzeClassFile(classFile, graph, resultBuilder));
        }

        // Post-processing: Spring DI resolution (BEFORE entry/output point detection)
        resolveSpringDi(graph, resultBuilder);

        // Post-processing: detect entry points and output points
        int entryPointCount = detectEntryPoints(graph);
        log.debug("Detected {} entry points", entryPointCount);

        int outputPointCount = detectOutputPoints(graph);
        log.debug("Detected {} output points", outputPointCount);

        AnalysisResult result = resultBuilder.build();
        log.info("Analysis complete: {}", result.getSummary());

        return result;
    }

    /**
     * Analyzes all class files in a JAR file.
     *
     * @param jarPath the path to the JAR file
     * @return the analysis result
     * @throws IOException          if an I/O error occurs
     * @throws NullPointerException if jarPath is null
     */
    public AnalysisResult analyzeJar(Path jarPath) throws IOException {
        Objects.requireNonNull(jarPath, "jarPath must not be null");

        log.info("Starting analysis of JAR: {}", jarPath);

        analyzedClassNames.clear();
        classResults.clear();
        Graph graph = new Graph();
        AnalysisResult.Builder resultBuilder = AnalysisResult.builder().graph(graph);

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            jarFile.stream()
                    .filter(entry -> entry.getName().endsWith(".class"))
                    .forEach(entry -> analyzeJarEntry(jarFile, entry, graph, resultBuilder));
        }

        // Post-processing: Spring DI resolution (BEFORE entry/output point detection)
        resolveSpringDi(graph, resultBuilder);

        // Post-processing: detect entry points and output points
        int entryPointCount = detectEntryPoints(graph);
        log.debug("Detected {} entry points", entryPointCount);

        int outputPointCount = detectOutputPoints(graph);
        log.debug("Detected {} output points", outputPointCount);

        AnalysisResult result = resultBuilder.build();
        log.info("Analysis complete: {}", result.getSummary());

        return result;
    }

    /**
     * Analyzes a single class file from the filesystem.
     */
    private void analyzeClassFile(Path classFile, Graph graph, AnalysisResult.Builder resultBuilder) {
        try {
            log.debug("Analyzing class file: {}", classFile);

            byte[] bytecode = Files.readAllBytes(classFile);
            processClassBytecode(bytecode, graph, resultBuilder);

        } catch (Exception e) {
            String warning = "Skipped: " + classFile.getFileName() + " - " + e.getMessage();
            log.warn("Skipping malformed class: {} - {}", classFile, e.getMessage());
            resultBuilder.addWarning(warning);
        }
    }

    /**
     * Analyzes a single class file from a JAR entry.
     */
    private void analyzeJarEntry(JarFile jarFile, JarEntry entry,
                                  Graph graph, AnalysisResult.Builder resultBuilder) {
        try {
            log.debug("Analyzing JAR entry: {}", entry.getName());

            try (InputStream is = jarFile.getInputStream(entry)) {
                byte[] bytecode = is.readAllBytes();
                processClassBytecode(bytecode, graph, resultBuilder);
            }

        } catch (Exception e) {
            String warning = "Skipped: " + entry.getName() + " - " + e.getMessage();
            log.warn("Skipping malformed class in JAR: {} - {}", entry.getName(), e.getMessage());
            resultBuilder.addWarning(warning);
        }
    }

    /**
     * Processes bytecode and adds results to the graph.
     */
    private void processClassBytecode(byte[] bytecode, Graph graph,
                                       AnalysisResult.Builder resultBuilder) {
        ClassAnalyzer.Result classResult = classAnalyzer.analyze(bytecode);

        // Scope filtering: skip classes excluded by analysis scope config
        if (isExcludedByScope(classResult.getClassName())) {
            log.debug("Skipping class by scope filter: {}", classResult.getClassName());
            resultBuilder.incrementSkippedByScopeCount();
            return;
        }

        // Track analyzed class name for output point detection
        analyzedClassNames.add(classResult.getClassName());

        // Collect class result for Spring DI resolution post-processing
        classResults.add(classResult);

        // Add nodes first (Graph.addEdge validates that source/target exist)
        for (Node node : classResult.getNodes()) {
            if (!graph.containsNode(node.getId())) {
                graph.addNode(node);
            }

            // Count source-mapped methods
            if (node.getLineNumber() != null) {
                resultBuilder.incrementSourceMappedMethodCount();
            }

            // Register node with its use cases
            registerNodeUseCases(node, graph);
        }

        // Add edges (target nodes may not exist if they're external)
        for (Edge edge : classResult.getEdges()) {
            addEdgeSafely(graph, edge);
        }

        resultBuilder.incrementClassCount();
    }

    /**
     * Registers a node's use cases in the graph.
     *
     * <p>For each use case annotation found on the node, this method ensures
     * a UseCase object exists in the graph and registers the node as belonging
     * to that use case.</p>
     *
     * @param node  the node with potential use case annotations
     * @param graph the graph to register use cases in
     */
    private void registerNodeUseCases(Node node, Graph graph) {
        for (String useCaseName : node.getUseCases()) {
            // Get existing UseCase or create new one
            UseCase useCase = graph.getUseCase(useCaseName)
                    .orElseGet(() -> {
                        UseCase uc = new UseCase(useCaseName);
                        graph.addUseCase(uc);
                        log.debug("Created UseCase: {}", useCaseName);
                        return uc;
                    });

            // Register node as belonging to this use case
            useCase.addNodeId(node.getId());
        }
    }

    /**
     * Adds an edge to the graph, creating placeholder target nodes if needed.
     *
     * <p>Target nodes may be external (JDK classes, third-party libraries) and
     * not present in the analyzed code. We create placeholder nodes for non-JDK
     * external classes to maintain graph integrity.</p>
     *
     * <p>JDK classes (java.*, javax.*, sun.*, jdk.*) are skipped to avoid
     * bloating the graph with thousands of standard library nodes.</p>
     */
    private void addEdgeSafely(Graph graph, Edge edge) {
        // Source should always exist (we just added nodes from this class)
        // but check anyway for safety
        if (!graph.containsNode(edge.getSource())) {
            log.debug("Source node not found, skipping edge: {}", edge.getId());
            return;
        }

        // Target may be external - check if it's a JDK class to skip
        if (!graph.containsNode(edge.getTarget())) {
            if (isJdkClass(edge.getTarget())) {
                // Skip JDK classes to avoid bloating the graph
                log.debug("Skipping JDK edge target: {}", edge.getTarget());
                return;
            }
            // Non-JDK external class - create placeholder
            Node placeholderTarget = createPlaceholderNode(edge.getTarget());
            graph.addNode(placeholderTarget);
        }

        graph.addEdge(edge);
    }

    /**
     * Checks if a node ID represents a JDK class.
     *
     * <p>JDK classes are identified by their package prefix:</p>
     * <ul>
     *   <li>java.* - Core Java classes</li>
     *   <li>javax.* - Java extension classes</li>
     *   <li>sun.* - Sun internal classes</li>
     *   <li>jdk.* - JDK internal classes</li>
     *   <li>com.sun.* - Sun implementation classes</li>
     * </ul>
     *
     * @param nodeId the node ID to check
     * @return true if the node represents a JDK class
     */
    private boolean isJdkClass(String nodeId) {
        return nodeId.startsWith("java.") ||
               nodeId.startsWith("javax.") ||
               nodeId.startsWith("sun.") ||
               nodeId.startsWith("jdk.") ||
               nodeId.startsWith("com.sun.");
    }

    /**
     * Creates a placeholder node for an external method.
     *
     * <p>External methods are those not defined in the analyzed code
     * (e.g., JDK methods, third-party library methods).</p>
     */
    private Node createPlaceholderNode(String nodeId) {
        // Parse node ID to extract components
        // Format: className.methodName(descriptor)
        int lastDot = nodeId.lastIndexOf('.');
        int parenIndex = nodeId.indexOf('(');

        String className;
        String methodName;
        String descriptor;

        if (lastDot > 0 && parenIndex > lastDot) {
            // Find the correct last dot (before method name, not in package)
            // The method name is between lastDot and paren
            int methodDot = nodeId.substring(0, parenIndex).lastIndexOf('.');
            className = nodeId.substring(0, methodDot);
            methodName = nodeId.substring(methodDot + 1, parenIndex);
            descriptor = nodeId.substring(parenIndex);
        } else {
            // Fallback: use entire ID as class name (should not happen with valid bytecode)
            log.debug("Unexpected node ID format (no method separator): {}", nodeId);
            className = nodeId;
            methodName = "unknown";
            descriptor = "()V";
        }

        String label = Node.createHumanReadableLabel(className, methodName, descriptor);
        return new Node(nodeId, label, className, methodName, descriptor,
                NodeType.METHOD);
    }

    /**
     * Detects entry points in the graph.
     *
     * <p>An entry point is a method with no incoming edges (no callers) within
     * the analyzed codebase. These are typically REST controllers, message listeners,
     * scheduled tasks, or other methods that are called from outside the application.</p>
     *
     * <p>This method should be called after all nodes and edges have been added
     * to the graph, as it relies on the complete call graph structure.</p>
     *
     * <p>Entry points are marked with both:</p>
     * <ul>
     *   <li>{@link NodeType#ENTRY_POINT} - for backwards compatibility</li>
     *   <li>{@link Node#isEntryPoint()} = true and {@link Node#getEntryPointType()} = "NO_CALLERS" - for explicit detection</li>
     * </ul>
     *
     * @param graph the graph to analyze
     * @return the number of entry points detected
     */
    private int detectEntryPoints(Graph graph) {
        // Use EntryPointDetector to mark entryPoint and entryPointType fields
        EntryPointDetector detector = new EntryPointDetector();
        EntryPointResult result = analysisConfig != null
                ? detector.detectEntryPointsWithResult(graph, analysisConfig.getEntryPoints())
                : detector.detectEntryPointsWithResult(graph, null);

        // Also set NodeType.ENTRY_POINT for backwards compatibility
        for (Node node : graph.getNodes()) {
            if (node.isEntryPoint()) {
                node.setType(NodeType.ENTRY_POINT);
            }
        }

        // Store entry point counts in metadata for reporting
        graph.getMetadata().setEntryPointCount(result.finalCount());
        graph.getMetadata().setExcludedEntryPointCount(result.excludedCount());
        graph.getMetadata().setForceIncludedEntryPointCount(result.forceIncludedCount());

        return result.finalCount();
    }

    /**
     * Detects output points in the graph.
     *
     * <p>An output point is a method from an external library (no implementation
     * in the analyzed project). These are placeholder nodes created during analysis
     * for non-JDK external call targets.</p>
     *
     * <p>This method should be called after all nodes and edges have been added
     * to the graph, as it relies on the complete set of analyzed class names.</p>
     *
     * @param graph the graph to analyze
     * @return the number of output points detected
     */
    private int detectOutputPoints(Graph graph) {
        OutputPointDetector detector = new OutputPointDetector();
        OutputPointResult result = analysisConfig != null
                ? detector.detectOutputPointsWithResult(graph, analyzedClassNames, analysisConfig.getOutputPoints())
                : detector.detectOutputPointsWithResult(graph, analyzedClassNames, null);

        // Also set NodeType.OUTPUT_POINT for consistency
        for (Node node : graph.getNodes()) {
            if (node.isOutputPoint()) {
                node.setType(NodeType.OUTPUT_POINT);
            }
        }

        // Store output point counts in metadata for reporting
        graph.getMetadata().setOutputPointCount(result.finalCount());
        graph.getMetadata().setExcludedOutputPointCount(result.excludedCount());
        graph.getMetadata().setForceIncludedOutputPointCount(result.forceIncludedCount());

        return result.finalCount();
    }

    /**
     * Resolves Spring Dependency Injection by replacing interface-targeted edges
     * with implementation-targeted edges.
     *
     * <p>This method must be called AFTER all classes are analyzed (classResults is populated)
     * and BEFORE entry/output point detection, so that resolved edges are considered
     * for entry/output point analysis.</p>
     *
     * @param graph         the graph to modify
     * @param resultBuilder the result builder to update with Spring DI statistics
     */
    private void resolveSpringDi(Graph graph, AnalysisResult.Builder resultBuilder) {
        if (classResults.isEmpty()) {
            return;
        }

        // Build implementation map from class hierarchy data
        Map<String, Set<String>> implementationMap = springDiResolver.buildImplementationMap(classResults);

        // Resolve injected field calls
        SpringDiResolver.ResolutionResult diResult = springDiResolver.resolve(graph, classResults, implementationMap);

        // Update result builder with Spring DI statistics
        if (diResult.springComponentCount() > 0) {
            resultBuilder.springComponentCount(diResult.springComponentCount());
            resultBuilder.injectedFieldCount(diResult.injectedFieldCount());
            resultBuilder.resolvedCallCount(diResult.resolvedCallCount());

            log.debug("Spring DI: {} components, {} injected fields, {} resolved calls",
                    diResult.springComponentCount(), diResult.injectedFieldCount(), diResult.resolvedCallCount());
        }
    }
}
