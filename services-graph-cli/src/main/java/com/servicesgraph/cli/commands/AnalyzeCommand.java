package com.servicesgraph.cli.commands;

import com.servicesgraph.core.analysis.AnalysisResult;
import com.servicesgraph.core.analysis.BytecodeAnalyzer;
import com.servicesgraph.core.config.AnalysisConfig;
import com.servicesgraph.core.config.ConfigLoader;
import com.servicesgraph.core.store.GraphStore;
import com.servicesgraph.core.store.JsonGraphStore;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * CLI command for analyzing bytecode and generating a dependency graph.
 *
 * <p>This command analyzes compiled Java classes in a Maven project and produces
 * a {@code services-graph.json} file containing the call graph in Cytoscape.js format.</p>
 *
 * <h2>Usage Examples</h2>
 * <pre>{@code
 * # Analyze current directory
 * sg analyze
 *
 * # Analyze specific project
 * sg analyze --project /path/to/project
 *
 * # Specify custom output file
 * sg analyze --output custom-graph.json
 * }</pre>
 *
 * @see BytecodeAnalyzer
 * @see JsonGraphStore
 */
@Component
@Command(
    name = "analyze",
    description = "Analyze bytecode and generate dependency graph",
    mixinStandardHelpOptions = true
)
public class AnalyzeCommand implements Callable<Integer> {

    /** Default output filename for the generated graph. */
    public static final String DEFAULT_OUTPUT_FILE = "services-graph.json";

    /** Directory containing compiled classes in a Maven project. */
    public static final String CLASSES_DIR = "target/classes";

    @Option(
        names = {"-p", "--project"},
        description = "Project root directory (default: current directory)",
        defaultValue = "."
    )
    private Path projectPath;

    @Option(
        names = {"-o", "--output"},
        description = "Output file path (default: services-graph.json in project root)"
    )
    private Path outputPath;

    @Option(
        names = {"-c", "--config"},
        description = "Configuration file path (default: .services-graph.yaml in project root)"
    )
    private Path configPath;

    private final BytecodeAnalyzer analyzer;
    private final GraphStore graphStore;
    private final PrintStream out;
    private final PrintStream err;

    /**
     * Creates a new AnalyzeCommand with default dependencies.
     */
    public AnalyzeCommand() {
        this(new BytecodeAnalyzer(), new JsonGraphStore(), System.out, System.err);
    }

    /**
     * Creates a new AnalyzeCommand with custom dependencies.
     *
     * <p>This constructor allows dependency injection for testing or custom configurations.</p>
     *
     * @param analyzer the bytecode analyzer to use
     * @param graphStore the graph store for persistence
     * @param out the output stream for normal messages
     * @param err the output stream for error messages
     */
    public AnalyzeCommand(BytecodeAnalyzer analyzer, GraphStore graphStore,
                          PrintStream out, PrintStream err) {
        this.analyzer = analyzer;
        this.graphStore = graphStore;
        this.out = out;
        this.err = err;
    }

    /**
     * Sets the project path (for testing).
     *
     * @param projectPath the project root directory
     */
    public void setProjectPath(Path projectPath) {
        this.projectPath = projectPath;
    }

    /**
     * Sets the output path (for testing).
     *
     * @param outputPath the output file path
     */
    public void setOutputPath(Path outputPath) {
        this.outputPath = outputPath;
    }

    /**
     * Sets the config path (for testing).
     *
     * @param configPath the configuration file path
     */
    public void setConfigPath(Path configPath) {
        this.configPath = configPath;
    }

    @Override
    public Integer call() {
        try {
            // Resolve paths
            Path resolvedProjectPath = projectPath.toAbsolutePath().normalize();
            Path classesPath = resolvedProjectPath.resolve(CLASSES_DIR);
            Path resolvedOutputPath = outputPath != null
                ? outputPath.toAbsolutePath().normalize()
                : resolvedProjectPath.resolve(DEFAULT_OUTPUT_FILE);

            // Validate project path exists
            if (!Files.isDirectory(resolvedProjectPath)) {
                err.println("Project path not found: " + resolvedProjectPath);
                return 1;
            }

            // Validate classes directory exists
            if (!Files.isDirectory(classesPath)) {
                err.println("No compiled classes found. Run 'mvn compile' first.");
                err.println("Expected: " + classesPath);
                return 1;
            }

            // Load configuration
            ConfigLoader configLoader = new ConfigLoader();
            AnalysisConfig config;
            if (configPath != null) {
                config = configLoader.loadConfigFile(configPath.toAbsolutePath().normalize());
            } else {
                config = configLoader.loadConfig(resolvedProjectPath);
            }
            analyzer.setAnalysisConfig(config);

            // Run analysis
            out.println("Analyzing project: " + resolvedProjectPath);
            AnalysisResult result = analyzer.analyzeDirectory(classesPath);

            // Set project metadata
            Path fileName = resolvedProjectPath.getFileName();
            String projectName = fileName != null ? fileName.toString() : resolvedProjectPath.toString();
            result.getGraph().getMetadata().setProjectName(projectName);

            // Save graph
            graphStore.save(result.getGraph(), resolvedOutputPath);

            // Print summary
            out.println("Analysis complete: " + result.getSummary());
            out.println("Output: " + resolvedOutputPath);

            // Print warnings if any
            if (result.hasWarnings()) {
                err.println();
                err.println("Warnings:");
                result.getWarnings().forEach(w -> err.println("  - " + w));
            }

            return 0;

        } catch (IOException e) {
            err.println("Analysis failed: " + e.getMessage());
            return 1;
        }
    }
}
