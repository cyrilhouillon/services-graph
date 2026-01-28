package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.UseCase;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assumptions.assumeThat;

/**
 * Integration tests for {@link BytecodeAnalyzer} using real project artifacts.
 *
 * <p>These tests analyze the services-graph-annotations module to verify that
 * the analyzer correctly processes real-world bytecode (dogfooding).</p>
 */
@DisplayName("BytecodeAnalyzer Integration Tests")
class BytecodeAnalyzerIntegrationTest {

    private static Path annotationsClassesDir;
    private static boolean classesAvailable;

    @BeforeAll
    static void findAnnotationsModule() {
        // Try to find the annotations module classes directory
        // This assumes the project has been compiled with 'mvn compile'
        Path projectRoot = findProjectRoot();
        if (projectRoot != null) {
            Path classesDir = projectRoot.resolve("services-graph-annotations/target/classes");
            if (Files.isDirectory(classesDir)) {
                annotationsClassesDir = classesDir;
                classesAvailable = true;
            }
        }

        if (!classesAvailable) {
            // Try to locate via classpath (when running from IDE)
            try {
                Class<?> useCaseClass = Class.forName("com.servicesgraph.annotations.UseCase");
                var location = useCaseClass.getProtectionDomain().getCodeSource().getLocation();
                if (location != null) {
                    Path path = Paths.get(location.toURI());
                    if (Files.isDirectory(path)) {
                        annotationsClassesDir = path;
                        classesAvailable = true;
                    }
                }
            } catch (ClassNotFoundException | URISyntaxException e) {
                // Annotations module not on classpath
            }
        }
    }

    /**
     * Finds the project root directory by looking for pom.xml.
     */
    private static Path findProjectRoot() {
        Path current = Paths.get("").toAbsolutePath();
        while (current != null) {
            if (Files.exists(current.resolve("pom.xml")) &&
                Files.isDirectory(current.resolve("services-graph-annotations"))) {
                return current;
            }
            current = current.getParent();
        }
        return null;
    }

    @Test
    @DisplayName("Should discover UseCase annotation class")
    void should_discover_use_case_annotation_class() throws IOException {
        assumeThat(classesAvailable)
                .as("annotations module classes available")
                .isTrue();

        // Given
        BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

        // When
        AnalysisResult result = analyzer.analyzeDirectory(annotationsClassesDir);

        // Then
        Graph graph = result.getGraph();

        // Find the UseCase annotation
        Optional<Node> useCaseNode = graph.getNodes().stream()
                .filter(n -> n.getClassName().equals("com.servicesgraph.annotations.UseCase"))
                .findFirst();

        assertThat(useCaseNode).isPresent();
    }

    @Test
    @DisplayName("Should extract methods from UseCase annotation")
    void should_extract_methods_from_use_case_annotation() throws IOException {
        assumeThat(classesAvailable)
                .as("annotations module classes available")
                .isTrue();

        // Given
        BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

        // When
        AnalysisResult result = analyzer.analyzeDirectory(annotationsClassesDir);

        // Then
        Graph graph = result.getGraph();

        // UseCase annotation should have a 'value' method
        boolean hasValueMethod = graph.getNodes().stream()
                .anyMatch(n ->
                    n.getClassName().equals("com.servicesgraph.annotations.UseCase") &&
                    n.getMethodName().equals("value")
                );

        assertThat(hasValueMethod)
                .as("UseCase.value() method should be discovered")
                .isTrue();
    }

    @Test
    @DisplayName("Should produce valid analysis statistics")
    void should_produce_valid_analysis_statistics() throws IOException {
        assumeThat(classesAvailable)
                .as("annotations module classes available")
                .isTrue();

        // Given
        BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

        // When
        AnalysisResult result = analyzer.analyzeDirectory(annotationsClassesDir);

        // Then
        assertThat(result.getClassCount()).isGreaterThan(0);
        assertThat(result.getMethodCount()).isGreaterThan(0);
        assertThat(result.hasWarnings()).isFalse();

        // Log summary for visibility
        // Removed debug output:("Integration test analysis: " + result.getSummary());
    }

    @Test
    @DisplayName("Should analyze services-graph-core classes if available")
    void should_analyze_core_module_classes() throws IOException {
        // Find core module classes
        Path projectRoot = findProjectRoot();
        assumeThat(projectRoot).isNotNull();

        Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
        assumeThat(Files.isDirectory(coreClassesDir))
                .as("core module classes available")
                .isTrue();

        // Given
        BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

        // When
        AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

        // Then
        Graph graph = result.getGraph();

        // Should find our analyzer classes
        boolean hasClassAnalyzer = graph.getNodes().stream()
                .anyMatch(n -> n.getClassName().equals("com.servicesgraph.core.analysis.ClassAnalyzer"));
        boolean hasBytecodeAnalyzer = graph.getNodes().stream()
                .anyMatch(n -> n.getClassName().equals("com.servicesgraph.core.analysis.BytecodeAnalyzer"));

        assertThat(hasClassAnalyzer).isTrue();
        assertThat(hasBytecodeAnalyzer).isTrue();

        // Should have edges (method calls)
        assertThat(result.getEdgeCount()).isGreaterThan(0);

        // Removed debug output:("Core module analysis: " + result.getSummary());
    }

    @Test
    @DisplayName("Should correctly identify call graph edges")
    void should_correctly_identify_call_graph_edges() throws IOException {
        Path projectRoot = findProjectRoot();
        assumeThat(projectRoot).isNotNull();

        Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
        assumeThat(Files.isDirectory(coreClassesDir))
                .as("core module classes available")
                .isTrue();

        // Given
        BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

        // When
        AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

        // Then
        Graph graph = result.getGraph();

        // BytecodeAnalyzer.analyze() calls ClassAnalyzer.analyze()
        // Let's verify we capture some realistic edges
        boolean hasEdgesFromBytecodeAnalyzer = graph.getEdges().stream()
                .anyMatch(e -> e.getSource().contains("BytecodeAnalyzer"));

        assertThat(hasEdgesFromBytecodeAnalyzer)
                .as("Should have edges from BytecodeAnalyzer methods")
                .isTrue();
    }

    @Nested
    @DisplayName("Output Point Integration Tests")
    class OutputPointIntegrationTests {

        @Test
        @DisplayName("Should detect output points when analyzing core module (external library calls)")
        void should_detect_output_points_for_external_calls() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
            assumeThat(Files.isDirectory(coreClassesDir))
                    .as("core module classes available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

            // Then - core module calls ASM, SLF4J, Jackson etc. so output points must exist
            Graph graph = result.getGraph();
            assertThat(result.getOutputPointCount()).isGreaterThan(0);
            assertThat(graph.getMetadata().getOutputPointCount()).isEqualTo(result.getOutputPointCount());

            // Verify output point nodes are properly flagged
            long flaggedCount = graph.getNodes().stream()
                    .filter(Node::isOutputPoint)
                    .count();
            assertThat(flaggedCount).isEqualTo(result.getOutputPointCount());

            // Verify all output points have the EXTERNAL_CALL type
            boolean allHaveType = graph.getNodes().stream()
                    .filter(Node::isOutputPoint)
                    .allMatch(n -> "EXTERNAL_CALL".equals(n.getOutputPointType()));
            assertThat(allHaveType)
                    .as("All output points should have EXTERNAL_CALL type")
                    .isTrue();

            // Verify summary includes output points
            assertThat(result.getSummary()).contains("output points");
        }

        @Test
        @DisplayName("Should not mark internal classes as output points")
        void should_not_mark_internal_classes_as_output_points() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
            assumeThat(Files.isDirectory(coreClassesDir))
                    .as("core module classes available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

            // Then - our own classes should NOT be output points
            Graph graph = result.getGraph();
            boolean internalMarkedAsOutput = graph.getNodes().stream()
                    .filter(n -> n.getClassName().startsWith("com.servicesgraph.core."))
                    .anyMatch(Node::isOutputPoint);

            assertThat(internalMarkedAsOutput)
                    .as("Internal project classes should not be marked as output points")
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("Source Mapping Integration Tests")
    class SourceMappingIntegrationTests {

        @Test
        @DisplayName("Should populate sourceFile on methods from compiled classes")
        void should_populate_source_file_on_real_compiled_classes() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
            assumeThat(Files.isDirectory(coreClassesDir))
                    .as("core module classes available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

            // Then - Maven compiles with debug info by default, so sourceFile should be present
            // on at least some nodes (placeholder nodes from cross-class edges may lack it)
            Graph graph = result.getGraph();
            long nodesWithSourceFile = graph.getNodes().stream()
                    .filter(n -> n.getSourceFile() != null)
                    .count();

            assertThat(nodesWithSourceFile)
                    .as("some nodes should have sourceFile populated for Maven-compiled classes")
                    .isGreaterThan(0);

            // All populated sourceFiles should end with .java
            boolean allJavaFiles = graph.getNodes().stream()
                    .filter(n -> n.getSourceFile() != null)
                    .allMatch(n -> n.getSourceFile().endsWith(".java"));
            assertThat(allJavaFiles)
                    .as("all sourceFile values should end with .java")
                    .isTrue();
        }

        @Test
        @DisplayName("Should populate lineNumber on methods from compiled classes")
        void should_populate_line_number_on_real_compiled_classes() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
            assumeThat(Files.isDirectory(coreClassesDir))
                    .as("core module classes available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

            // Then - source-mapped method count should match nodes with lineNumber
            Graph graph = result.getGraph();
            long nodesWithLineNumber = graph.getNodes().stream()
                    .filter(n -> n.getLineNumber() != null)
                    .count();

            assertThat(nodesWithLineNumber)
                    .as("some nodes should have lineNumber populated for Maven-compiled classes")
                    .isGreaterThan(0);

            // All populated lineNumbers should be positive
            boolean allPositive = graph.getNodes().stream()
                    .filter(n -> n.getLineNumber() != null)
                    .allMatch(n -> n.getLineNumber() > 0);
            assertThat(allPositive)
                    .as("all lineNumber values should be positive")
                    .isTrue();
        }

        @Test
        @DisplayName("Should report source mapping statistics in analysis result")
        void should_report_source_mapping_statistics() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path coreClassesDir = projectRoot.resolve("services-graph-core/target/classes");
            assumeThat(Files.isDirectory(coreClassesDir))
                    .as("core module classes available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(coreClassesDir);

            // Then - most methods should have source mapping (Maven default includes debug info)
            assertThat(result.getSourceMappedMethodCount())
                    .as("source-mapped method count should be positive")
                    .isGreaterThan(0);
            assertThat(result.getSummary()).contains("source mapping:");
            assertThat(result.getSummary()).contains("methods with line numbers");
        }
    }

    @Nested
    @DisplayName("UseCase Integration Tests")
    class UseCaseIntegrationTests {

        @Test
        @DisplayName("Should extract use cases from annotated test fixtures")
        void should_extract_use_cases_from_test_fixtures() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            // Test classes are in target/test-classes
            Path testClassesDir = projectRoot.resolve("services-graph-core/target/test-classes");
            assumeThat(Files.isDirectory(testClassesDir))
                    .as("test-classes directory available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(testClassesDir);

            // Then
            Graph graph = result.getGraph();

            // Should have discovered use cases from test fixtures
            assertThat(result.getUseCaseCount()).isGreaterThan(0);

            // Should have specific use cases from AnnotatedService
            assertThat(graph.getUseCase("OrderCreation")).isPresent();
            assertThat(graph.getUseCase("OrderModification")).isPresent();
            assertThat(graph.getUseCase("InternalProcess")).isPresent();  // From private method

            // Should have use cases from AnnotatedClass
            assertThat(graph.getUseCase("UserManagement")).isPresent();
            assertThat(graph.getUseCase("SpecificUseCase")).isPresent();
        }

        @Test
        @DisplayName("Should register nodes in UseCase objects")
        void should_register_nodes_in_use_case_objects() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path testClassesDir = projectRoot.resolve("services-graph-core/target/test-classes");
            assumeThat(Files.isDirectory(testClassesDir))
                    .as("test-classes directory available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(testClassesDir);

            // Then
            Graph graph = result.getGraph();

            // OrderCreation use case should have nodes
            Optional<UseCase> orderCreation = graph.getUseCase("OrderCreation");
            assertThat(orderCreation).isPresent();
            assertThat(orderCreation.get().getNodeCount()).isGreaterThan(0);

            // UserManagement should have multiple nodes (inherited to all methods)
            // AnnotatedClass has 5 members: <init>, inheritedUseCase, methodAndClassUseCase, privateMethod, staticMethod
            Optional<UseCase> userManagement = graph.getUseCase("UserManagement");
            assertThat(userManagement).isPresent();
            assertThat(userManagement.get().getNodeCount())
                    .as("AnnotatedClass has 5 members that inherit UserManagement use case")
                    .isGreaterThanOrEqualTo(5);
        }

        @Test
        @DisplayName("Should include use case count in analysis summary")
        void should_include_use_case_count_in_summary() throws IOException {
            Path projectRoot = findProjectRoot();
            assumeThat(projectRoot).isNotNull();

            Path testClassesDir = projectRoot.resolve("services-graph-core/target/test-classes");
            assumeThat(Files.isDirectory(testClassesDir))
                    .as("test-classes directory available")
                    .isTrue();

            // Given
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();

            // When
            AnalysisResult result = analyzer.analyzeDirectory(testClassesDir);

            // Then
            String summary = result.getSummary();
            assertThat(summary).contains("use cases");
            assertThat(result.getUseCaseCount()).isGreaterThan(0);
        }
    }
}
