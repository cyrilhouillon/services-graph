package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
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
        System.out.println("Integration test analysis: " + result.getSummary());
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

        System.out.println("Core module analysis: " + result.getSummary());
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
}
