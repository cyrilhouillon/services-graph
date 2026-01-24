package com.servicesgraph.core.store;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.servicesgraph.core.analysis.AnalysisResult;
import com.servicesgraph.core.analysis.BytecodeAnalyzer;
import com.servicesgraph.core.model.Graph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Integration tests for {@link JsonGraphStore}.
 *
 * <p>These tests verify the complete workflow of analyzing a real project,
 * saving the graph, and reloading it with full integrity.</p>
 */
class JsonGraphStoreIntegrationTest {

    @TempDir
    Path tempDir;

    private JsonGraphStore store;
    private BytecodeAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        store = new JsonGraphStore();
        analyzer = new BytecodeAnalyzer();
    }

    // ========== Task 5.1: Analyze real project, save, reload, verify integrity ==========

    @Test
    void should_preserve_analysis_results_through_save_and_load_cycle() throws IOException {
        // Given - analyze a real compiled module (the annotations module)
        Path annotationsPath = Path.of("../services-graph-annotations/target/classes");

        // Skip test if module not compiled yet
        assumeTrue(Files.exists(annotationsPath),
                "Skipping: annotations module not compiled (run 'mvn compile' first)");

        AnalysisResult originalResult = analyzer.analyze(annotationsPath);
        Graph original = originalResult.getGraph();
        original.getMetadata().setProjectName("services-graph-annotations");

        Path graphFile = tempDir.resolve("integration-test-graph.json");

        // When
        store.save(original, graphFile);
        Graph loaded = store.load(graphFile);

        // Then - verify integrity
        assertThat(loaded.getNodeCount()).isEqualTo(original.getNodeCount());
        assertThat(loaded.getEdgeCount()).isEqualTo(original.getEdgeCount());
        assertThat(loaded.getUseCaseCount()).isEqualTo(original.getUseCaseCount());

        // Verify all nodes are present
        for (var originalNode : original.getNodes()) {
            var loadedNode = loaded.getNode(originalNode.getId());
            assertThat(loadedNode)
                    .as("Node %s should be present after reload", originalNode.getId())
                    .isPresent();
            assertThat(loadedNode.get().getUseCases())
                    .as("Use cases for node %s should match", originalNode.getId())
                    .containsExactlyInAnyOrderElementsOf(originalNode.getUseCases());
        }

        // Verify all edges are present
        for (var originalEdge : original.getEdges()) {
            boolean found = loaded.getEdges().stream()
                    .anyMatch(e -> e.getId().equals(originalEdge.getId()));
            assertThat(found)
                    .as("Edge %s should be present after reload", originalEdge.getId())
                    .isTrue();
        }

        // Verify indexes work after reload
        for (var node : loaded.getNodes()) {
            // These should not throw - they use indexes
            loaded.getOutgoingEdges(node.getId());
            loaded.getIncomingEdges(node.getId());
        }
    }

    @Test
    void should_preserve_usecase_annotations_through_save_and_load_cycle() throws IOException {
        // Given - analyze the test fixtures which have @UseCase annotations
        Path testFixturesPath = Path.of("target/test-classes/com/servicesgraph/core/analysis/testfixtures");

        // Skip test if test classes not compiled yet
        assumeTrue(Files.exists(testFixturesPath),
                "Skipping: test fixtures not compiled (run 'mvn test-compile' first)");

        AnalysisResult result = analyzer.analyze(testFixturesPath);
        Graph original = result.getGraph();
        original.getMetadata().setProjectName("test-fixtures");

        Path graphFile = tempDir.resolve("usecase-integration-test.json");

        // When
        store.save(original, graphFile);
        Graph loaded = store.load(graphFile);

        // Then - verify use cases are preserved
        assertThat(loaded.getUseCaseCount()).isEqualTo(original.getUseCaseCount());

        // Verify each use case has the same nodes
        for (var originalUseCase : original.getUseCases()) {
            var loadedUseCase = loaded.getUseCase(originalUseCase.getId());
            assertThat(loadedUseCase)
                    .as("UseCase %s should be present after reload", originalUseCase.getId())
                    .isPresent();
            assertThat(loadedUseCase.get().getNodeIds())
                    .as("Node IDs for use case %s should match", originalUseCase.getId())
                    .containsExactlyInAnyOrderElementsOf(originalUseCase.getNodeIds());
        }
    }

    // ========== Task 5.2: Verify JSON format matches Cytoscape.js specification ==========

    @Test
    void should_produce_cytoscape_js_compatible_json_format() throws IOException {
        // Given - analyze test fixtures
        Path testFixturesPath = Path.of("target/test-classes/com/servicesgraph/core/analysis/testfixtures");

        // Skip test if test classes not compiled yet
        assumeTrue(Files.exists(testFixturesPath),
                "Skipping: test fixtures not compiled (run 'mvn test-compile' first)");

        AnalysisResult result = analyzer.analyze(testFixturesPath);
        Graph graph = result.getGraph();
        graph.getMetadata().setProjectName("cytoscape-format-test");

        Path graphFile = tempDir.resolve("cytoscape-format.json");
        store.save(graph, graphFile);

        // When - parse the JSON and verify structure
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(graphFile.toFile());

        // Then - verify Cytoscape.js structure

        // 1. Root should have "elements" and "metadata"
        assertThat(root.has("elements"))
                .as("Root should have 'elements' property")
                .isTrue();
        assertThat(root.has("metadata"))
                .as("Root should have 'metadata' property")
                .isTrue();

        // 2. Elements should have "nodes" and "edges" arrays
        JsonNode elements = root.get("elements");
        assertThat(elements.has("nodes"))
                .as("Elements should have 'nodes' array")
                .isTrue();
        assertThat(elements.has("edges"))
                .as("Elements should have 'edges' array")
                .isTrue();
        assertThat(elements.get("nodes").isArray())
                .as("'nodes' should be an array")
                .isTrue();
        assertThat(elements.get("edges").isArray())
                .as("'edges' should be an array")
                .isTrue();

        // 3. Each node should have a "data" wrapper with required fields
        JsonNode nodes = elements.get("nodes");
        if (nodes.size() > 0) {
            JsonNode firstNode = nodes.get(0);
            assertThat(firstNode.has("data"))
                    .as("Each node should have 'data' wrapper")
                    .isTrue();

            JsonNode nodeData = firstNode.get("data");
            assertThat(nodeData.has("id"))
                    .as("Node data should have 'id'")
                    .isTrue();
            assertThat(nodeData.has("label"))
                    .as("Node data should have 'label'")
                    .isTrue();
        }

        // 4. Each edge should have a "data" wrapper with source/target
        JsonNode edges = elements.get("edges");
        if (edges.size() > 0) {
            JsonNode firstEdge = edges.get(0);
            assertThat(firstEdge.has("data"))
                    .as("Each edge should have 'data' wrapper")
                    .isTrue();

            JsonNode edgeData = firstEdge.get("data");
            assertThat(edgeData.has("id"))
                    .as("Edge data should have 'id'")
                    .isTrue();
            assertThat(edgeData.has("source"))
                    .as("Edge data should have 'source'")
                    .isTrue();
            assertThat(edgeData.has("target"))
                    .as("Edge data should have 'target'")
                    .isTrue();
        }

        // 5. Metadata should have required fields
        JsonNode metadata = root.get("metadata");
        assertThat(metadata.has("projectName"))
                .as("Metadata should have 'projectName'")
                .isTrue();
        assertThat(metadata.has("analyzedAt"))
                .as("Metadata should have 'analyzedAt'")
                .isTrue();
        assertThat(metadata.has("nodeCount"))
                .as("Metadata should have 'nodeCount'")
                .isTrue();
        assertThat(metadata.has("edgeCount"))
                .as("Metadata should have 'edgeCount'")
                .isTrue();
    }

    @Test
    void should_serialize_dates_in_iso8601_format() throws IOException {
        // Given - analyze test fixtures
        Path testFixturesPath = Path.of("target/test-classes/com/servicesgraph/core/analysis/testfixtures");

        assumeTrue(Files.exists(testFixturesPath),
                "Skipping: test fixtures not compiled (run 'mvn test-compile' first)");

        AnalysisResult result = analyzer.analyze(testFixturesPath);
        Graph graph = result.getGraph();
        Path graphFile = tempDir.resolve("date-format-test.json");
        store.save(graph, graphFile);

        // When
        String content = Files.readString(graphFile);

        // Then - analyzedAt should be in ISO 8601 format (YYYY-MM-DDTHH:MM:SSZ)
        assertThat(content).containsPattern("\"analyzedAt\" : \"\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}");
    }
}
