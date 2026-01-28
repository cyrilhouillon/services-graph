package com.servicesgraph.core.store;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.GraphMetadata;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import com.servicesgraph.core.model.UseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link JsonGraphStore}.
 */
class JsonGraphStoreTest {

    @TempDir
    Path tempDir;

    private JsonGraphStore store;

    @BeforeEach
    void setUp() {
        store = new JsonGraphStore();
    }

    // ========== Task 4.1: Test save creates valid JSON file ==========

    @Test
    void should_create_json_file_when_saving_graph() throws IOException {
        // Given
        Graph graph = createSampleGraph();
        Path path = tempDir.resolve("test-graph.json");

        // When
        store.save(graph, path);

        // Then
        assertThat(path).exists();
        String content = Files.readString(path);
        assertThat(content).contains("\"elements\"");
        assertThat(content).contains("\"nodes\"");
        assertThat(content).contains("\"edges\"");
        assertThat(content).contains("\"metadata\"");
    }

    @Test
    void should_serialize_nodes_in_cytoscape_format_when_saving() throws IOException {
        // Given
        Graph graph = createSampleGraph();
        Path path = tempDir.resolve("test-graph.json");

        // When
        store.save(graph, path);

        // Then
        String content = Files.readString(path);
        // Cytoscape.js format wraps data in "data" property
        assertThat(content).contains("\"data\" : {");
        assertThat(content).contains("\"id\" : \"com.example.ServiceA.methodA()V\"");
    }

    @Test
    void should_include_metadata_when_saving() throws IOException {
        // Given
        Graph graph = createSampleGraph();
        graph.getMetadata().setProjectName("test-project");
        Path path = tempDir.resolve("test-graph.json");

        // When
        store.save(graph, path);

        // Then
        String content = Files.readString(path);
        assertThat(content).contains("\"projectName\" : \"test-project\"");
        assertThat(content).contains("\"nodeCount\"");
        assertThat(content).contains("\"edgeCount\"");
        assertThat(content).contains("\"analyzedAt\"");
    }

    @Test
    void should_include_usecases_in_json_output() throws IOException {
        // Given
        Graph graph = createGraphWithUseCases();
        graph.getUseCase("OrderCreation").ifPresent(uc -> {
            uc.setName("Order Creation Flow");
            uc.setEntryPointId("com.example.ServiceA.methodA()V");
        });
        Path path = tempDir.resolve("usecases-json-test.json");

        // When
        store.save(graph, path);

        // Then
        String content = Files.readString(path);
        assertThat(content).contains("\"useCases\"");
        assertThat(content).contains("\"OrderCreation\"");
        assertThat(content).contains("\"Order Creation Flow\"");
        assertThat(content).contains("\"entryPointId\"");
    }

    @Test
    void should_use_iso8601_format_for_dates_when_saving() throws IOException {
        // Given
        Graph graph = createSampleGraph();
        graph.getMetadata().setAnalyzedAt(Instant.parse("2026-01-23T14:30:00Z"));
        Path path = tempDir.resolve("test-graph.json");

        // When
        store.save(graph, path);

        // Then
        String content = Files.readString(path);
        assertThat(content).contains("\"analyzedAt\" : \"2026-01-23T14:30:00Z\"");
    }

    // ========== Task 4.2: Test load reconstructs Graph correctly (roundtrip) ==========

    @Test
    void should_reconstruct_graph_when_loading_saved_file() throws IOException {
        // Given
        Graph original = createSampleGraph();
        original.getMetadata().setProjectName("roundtrip-test");
        Path path = tempDir.resolve("roundtrip-graph.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        assertThat(loaded.getNodeCount()).isEqualTo(original.getNodeCount());
        assertThat(loaded.getEdgeCount()).isEqualTo(original.getEdgeCount());
    }

    @Test
    void should_preserve_node_properties_in_roundtrip() throws IOException {
        // Given
        Graph original = createSampleGraph();
        Path path = tempDir.resolve("node-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        Node originalNode = original.getNode("com.example.ServiceA.methodA()V").orElseThrow();
        Node loadedNode = loaded.getNode("com.example.ServiceA.methodA()V").orElseThrow();

        assertThat(loadedNode.getId()).isEqualTo(originalNode.getId());
        assertThat(loadedNode.getLabel()).isEqualTo(originalNode.getLabel());
        assertThat(loadedNode.getClassName()).isEqualTo(originalNode.getClassName());
        assertThat(loadedNode.getMethodName()).isEqualTo(originalNode.getMethodName());
        assertThat(loadedNode.getMethodDescriptor()).isEqualTo(originalNode.getMethodDescriptor());
        assertThat(loadedNode.getType()).isEqualTo(originalNode.getType());
    }

    @Test
    void should_preserve_edge_properties_in_roundtrip() throws IOException {
        // Given
        Graph original = createSampleGraph();
        Path path = tempDir.resolve("edge-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        assertThat(loaded.getEdges()).hasSize(1);
        Edge loadedEdge = loaded.getEdges().get(0);
        Edge originalEdge = original.getEdges().get(0);

        assertThat(loadedEdge.getId()).isEqualTo(originalEdge.getId());
        assertThat(loadedEdge.getSource()).isEqualTo(originalEdge.getSource());
        assertThat(loadedEdge.getTarget()).isEqualTo(originalEdge.getTarget());
        assertThat(loadedEdge.getCallType()).isEqualTo(originalEdge.getCallType());
    }

    // ========== Task 4.3: Test load throws IOException for non-existent file ==========

    @Test
    void should_throw_ioexception_when_file_does_not_exist() {
        // Given
        Path nonExistentPath = tempDir.resolve("non-existent.json");

        // When/Then
        assertThatThrownBy(() -> store.load(nonExistentPath))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("Graph file not found");
    }

    // ========== Task 4.4: Test save creates parent directories ==========

    @Test
    void should_create_parent_directories_when_saving() throws IOException {
        // Given
        Graph graph = createSampleGraph();
        Path path = tempDir.resolve("nested/dir/structure/graph.json");

        // When
        store.save(graph, path);

        // Then
        assertThat(path).exists();
        assertThat(path.getParent()).exists();
    }

    // ========== Task 4.5: Test load throws IOException for corrupted JSON ==========

    @Test
    void should_throw_ioexception_when_json_is_corrupted() throws IOException {
        // Given
        Path path = tempDir.resolve("corrupted.json");
        Files.writeString(path, "{ invalid json content }}}");

        // When/Then
        assertThatThrownBy(() -> store.load(path))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("Failed to parse graph file");
    }

    @Test
    void should_throw_ioexception_when_json_is_empty() throws IOException {
        // Given
        Path path = tempDir.resolve("empty.json");
        Files.writeString(path, "");

        // When/Then
        assertThatThrownBy(() -> store.load(path))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("Failed to parse graph file");
    }

    // ========== Task 4.6: Test roundtrip preserves all use cases ==========

    @Test
    void should_preserve_use_cases_in_roundtrip() throws IOException {
        // Given
        Graph original = createGraphWithUseCases();
        Path path = tempDir.resolve("usecases-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        assertThat(loaded.getUseCaseCount()).isEqualTo(original.getUseCaseCount());
        assertThat(loaded.getUseCase("OrderCreation")).isPresent();
        assertThat(loaded.getUseCase("OrderModification")).isPresent();
    }

    @Test
    void should_preserve_node_usecase_associations_in_roundtrip() throws IOException {
        // Given
        Graph original = createGraphWithUseCases();
        Path path = tempDir.resolve("node-usecases-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        Node loadedNode = loaded.getNode("com.example.ServiceA.methodA()V").orElseThrow();
        assertThat(loadedNode.getUseCases()).containsExactlyInAnyOrder("OrderCreation");

        Node loadedNodeB = loaded.getNode("com.example.ServiceB.methodB()V").orElseThrow();
        assertThat(loadedNodeB.getUseCases()).containsExactlyInAnyOrder("OrderCreation", "OrderModification");
    }

    @Test
    void should_preserve_usecase_entryPointId_in_roundtrip() throws IOException {
        // Given
        Graph original = createGraphWithUseCases();
        // Set entryPointId on the use cases
        original.getUseCase("OrderCreation").ifPresent(uc ->
                uc.setEntryPointId("com.example.ServiceA.methodA()V"));
        original.getUseCase("OrderModification").ifPresent(uc ->
                uc.setEntryPointId("com.example.ServiceB.methodB()V"));
        Path path = tempDir.resolve("entrypoint-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        UseCase orderCreation = loaded.getUseCase("OrderCreation").orElseThrow();
        assertThat(orderCreation.getEntryPointId())
                .as("entryPointId should be preserved")
                .isEqualTo("com.example.ServiceA.methodA()V");

        UseCase orderModification = loaded.getUseCase("OrderModification").orElseThrow();
        assertThat(orderModification.getEntryPointId())
                .as("entryPointId should be preserved")
                .isEqualTo("com.example.ServiceB.methodB()V");
    }

    @Test
    void should_rebuild_usecase_nodeids_in_roundtrip() throws IOException {
        // Given
        Graph original = createGraphWithUseCases();
        Path path = tempDir.resolve("usecase-nodeids-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        UseCase orderCreation = loaded.getUseCase("OrderCreation").orElseThrow();
        assertThat(orderCreation.getNodeIds()).contains(
                "com.example.ServiceA.methodA()V",
                "com.example.ServiceB.methodB()V"
        );
    }

    // ========== Task 4.7: Test roundtrip preserves GraphMetadata ==========

    @Test
    void should_preserve_metadata_in_roundtrip() throws IOException {
        // Given
        Graph original = createSampleGraph();
        original.getMetadata().setProjectName("metadata-test-project");
        Instant analysisTime = Instant.parse("2026-01-23T10:00:00Z");
        original.getMetadata().setAnalyzedAt(analysisTime);
        Path path = tempDir.resolve("metadata-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then
        GraphMetadata loadedMetadata = loaded.getMetadata();
        assertThat(loadedMetadata.getProjectName()).isEqualTo("metadata-test-project");
        assertThat(loadedMetadata.getAnalyzedAt()).isEqualTo(analysisTime);
        assertThat(loadedMetadata.getNodeCount()).isEqualTo(original.getNodeCount());
        assertThat(loadedMetadata.getEdgeCount()).isEqualTo(original.getEdgeCount());
    }

    // ========== Task 4.8: Test indexes are rebuilt correctly after load ==========

    @Test
    void should_rebuild_outgoing_edges_index_after_load() throws IOException {
        // Given
        Graph original = createSampleGraph();
        Path path = tempDir.resolve("index-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then - verify getOutgoingEdges works (uses outgoingEdgesIndex)
        assertThat(loaded.getOutgoingEdges("com.example.ServiceA.methodA()V")).hasSize(1);
        assertThat(loaded.getOutgoingEdges("com.example.ServiceB.methodB()V")).isEmpty();
    }

    @Test
    void should_rebuild_incoming_edges_index_after_load() throws IOException {
        // Given
        Graph original = createSampleGraph();
        Path path = tempDir.resolve("incoming-index-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then - verify getIncomingEdges works (uses incomingEdgesIndex)
        assertThat(loaded.getIncomingEdges("com.example.ServiceA.methodA()V")).isEmpty();
        assertThat(loaded.getIncomingEdges("com.example.ServiceB.methodB()V")).hasSize(1);
    }

    @Test
    void should_rebuild_usecase_to_nodeids_index_after_load() throws IOException {
        // Given
        Graph original = createGraphWithUseCases();
        Path path = tempDir.resolve("usecase-index-roundtrip.json");
        store.save(original, path);

        // When
        Graph loaded = store.load(path);

        // Then - verify getNodesByUseCase works (uses useCaseToNodeIdsIndex)
        assertThat(loaded.getNodesByUseCase("OrderCreation")).hasSize(2);
        assertThat(loaded.getNodesByUseCase("OrderModification")).hasSize(1);
    }

    // ========== Task 5.1: Test roundtrip preserves source location ==========

    @Test
    void should_preserve_source_location_in_roundtrip() throws IOException {
        // Given
        Graph original = new Graph();
        Node nodeWithSource = new Node(
                "com.example.ServiceA.methodA()V",
                "ServiceA.methodA()",
                "com.example.ServiceA",
                "methodA",
                "()V",
                NodeType.METHOD
        );
        nodeWithSource.setSourceFile("ServiceA.java");
        nodeWithSource.setLineNumber(42);

        Node nodeWithoutSource = new Node(
                "com.example.ServiceB.methodB()V",
                "ServiceB.methodB()",
                "com.example.ServiceB",
                "methodB",
                "()V",
                NodeType.METHOD
        );
        // No source location set — should remain null

        original.addNode(nodeWithSource);
        original.addNode(nodeWithoutSource);

        Path path = tempDir.resolve("source-location-roundtrip.json");

        // When
        store.save(original, path);
        Graph loaded = store.load(path);

        // Then — node with source location preserved
        Node loadedWithSource = loaded.getNode("com.example.ServiceA.methodA()V").orElseThrow();
        assertThat(loadedWithSource.getSourceFile()).isEqualTo("ServiceA.java");
        assertThat(loadedWithSource.getLineNumber()).isEqualTo(42);

        // Node without source location stays null
        Node loadedWithoutSource = loaded.getNode("com.example.ServiceB.methodB()V").orElseThrow();
        assertThat(loadedWithoutSource.getSourceFile()).isNull();
        assertThat(loadedWithoutSource.getLineNumber()).isNull();
    }

    // ========== Edge Cases ==========

    @Test
    void should_handle_empty_graph() throws IOException {
        // Given
        Graph original = new Graph();
        original.getMetadata().setProjectName("empty-project");
        Path path = tempDir.resolve("empty-graph.json");

        // When
        store.save(original, path);
        Graph loaded = store.load(path);

        // Then
        assertThat(loaded.getNodeCount()).isZero();
        assertThat(loaded.getEdgeCount()).isZero();
        assertThat(loaded.getUseCaseCount()).isZero();
    }

    @Test
    void should_handle_graph_with_no_edges() throws IOException {
        // Given
        Graph original = new Graph();
        Node nodeA = new Node(
                "com.example.ServiceA.methodA()V",
                "ServiceA.methodA()",
                "com.example.ServiceA",
                "methodA",
                "()V",
                NodeType.METHOD
        );
        original.addNode(nodeA);
        Path path = tempDir.resolve("no-edges-graph.json");

        // When
        store.save(original, path);
        Graph loaded = store.load(path);

        // Then
        assertThat(loaded.getNodeCount()).isEqualTo(1);
        assertThat(loaded.getEdgeCount()).isZero();
    }

    @Test
    void should_throw_npe_when_saving_null_graph() {
        // Given
        Path path = tempDir.resolve("test.json");

        // When/Then
        assertThatThrownBy(() -> store.save(null, path))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("graph must not be null");
    }

    @Test
    void should_throw_npe_when_saving_to_null_path() {
        // Given
        Graph graph = new Graph();

        // When/Then
        assertThatThrownBy(() -> store.save(graph, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("path must not be null");
    }

    @Test
    void should_throw_npe_when_loading_from_null_path() {
        // When/Then
        assertThatThrownBy(() -> store.load(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("path must not be null");
    }

    @Test
    void should_handle_unicode_in_usecase_names() throws IOException {
        // Given - graph with Unicode use case names
        Graph original = new Graph();
        Node node = new Node(
                "com.example.Service.method()V",
                "Service.method()",
                "com.example.Service",
                "method",
                "()V",
                NodeType.METHOD
        );
        node.addUseCase("Création de commande");  // French
        node.addUseCase("订单创建");  // Chinese
        node.addUseCase("🚀 Launch");  // Emoji
        original.addNode(node);

        UseCase french = new UseCase("Création de commande");
        french.addNodeId(node.getId());
        original.addUseCase(french);

        UseCase chinese = new UseCase("订单创建");
        chinese.addNodeId(node.getId());
        original.addUseCase(chinese);

        UseCase emoji = new UseCase("🚀 Launch");
        emoji.addNodeId(node.getId());
        original.addUseCase(emoji);

        Path path = tempDir.resolve("unicode-test.json");

        // When
        store.save(original, path);
        Graph loaded = store.load(path);

        // Then
        Node loadedNode = loaded.getNode(node.getId()).orElseThrow();
        assertThat(loadedNode.getUseCases()).containsExactlyInAnyOrder(
                "Création de commande", "订单创建", "🚀 Launch"
        );

        assertThat(loaded.getUseCase("Création de commande")).isPresent();
        assertThat(loaded.getUseCase("订单创建")).isPresent();
        assertThat(loaded.getUseCase("🚀 Launch")).isPresent();
    }

    @Test
    void should_overwrite_existing_file_when_saving() throws IOException {
        // Given
        Graph original = createSampleGraph();
        original.getMetadata().setProjectName("first-save");
        Path path = tempDir.resolve("overwrite-test.json");
        store.save(original, path);

        // When - save a different graph to the same path
        Graph updated = createSampleGraph();
        updated.getMetadata().setProjectName("second-save");
        store.save(updated, path);

        // Then
        Graph loaded = store.load(path);
        assertThat(loaded.getMetadata().getProjectName()).isEqualTo("second-save");
    }

    // ========== Helper Methods ==========

    /**
     * Creates a sample graph with 2 nodes and 1 edge for basic testing.
     */
    private Graph createSampleGraph() {
        Graph graph = new Graph();

        Node nodeA = new Node(
                "com.example.ServiceA.methodA()V",
                "ServiceA.methodA()",
                "com.example.ServiceA",
                "methodA",
                "()V",
                NodeType.METHOD
        );
        Node nodeB = new Node(
                "com.example.ServiceB.methodB()V",
                "ServiceB.methodB()",
                "com.example.ServiceB",
                "methodB",
                "()V",
                NodeType.METHOD
        );

        graph.addNode(nodeA);
        graph.addNode(nodeB);

        Edge edge = Edge.builder()
                .source(nodeA.getId())
                .target(nodeB.getId())
                .callType("INVOKE_VIRTUAL")
                .build();
        graph.addEdge(edge);

        return graph;
    }

    /**
     * Creates a graph with use cases for testing use case preservation.
     */
    private Graph createGraphWithUseCases() {
        Graph graph = new Graph();

        Node nodeA = new Node(
                "com.example.ServiceA.methodA()V",
                "ServiceA.methodA()",
                "com.example.ServiceA",
                "methodA",
                "()V",
                NodeType.METHOD
        );
        nodeA.addUseCase("OrderCreation");

        Node nodeB = new Node(
                "com.example.ServiceB.methodB()V",
                "ServiceB.methodB()",
                "com.example.ServiceB",
                "methodB",
                "()V",
                NodeType.METHOD
        );
        nodeB.addUseCase("OrderCreation");
        nodeB.addUseCase("OrderModification");

        graph.addNode(nodeA);
        graph.addNode(nodeB);

        Edge edge = Edge.builder()
                .source(nodeA.getId())
                .target(nodeB.getId())
                .callType("INVOKE_VIRTUAL")
                .build();
        graph.addEdge(edge);

        // Create use case objects
        UseCase orderCreation = new UseCase("OrderCreation");
        orderCreation.addNodeId(nodeA.getId());
        orderCreation.addNodeId(nodeB.getId());
        graph.addUseCase(orderCreation);

        UseCase orderModification = new UseCase("OrderModification");
        orderModification.addNodeId(nodeB.getId());
        graph.addUseCase(orderModification);

        return graph;
    }
}
