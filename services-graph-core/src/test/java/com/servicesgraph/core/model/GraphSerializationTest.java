package com.servicesgraph.core.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Graph Serialization (Cytoscape.js Format)")
class GraphSerializationTest {

    private ObjectMapper objectMapper;
    private Graph graph;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        graph = new Graph();
    }

    @Nested
    @DisplayName("Graph serialization")
    class GraphSerializationTests {

        @Test
        @DisplayName("should serialize to Cytoscape.js format with elements and metadata")
        void should_serialize_to_cytoscape_format() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("createOrder")
                    .methodDescriptor("(Lcom/example/OrderRequest;)Lcom/example/Order;")
                    .type(NodeType.ENTRY_POINT)
                    .addUseCase("OrderCreation")
                    .build();
            graph.addNode(node);
            graph.getMetadata().setProjectName("test-project");

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);

            // Then
            assertThat(root.has("elements")).isTrue();
            assertThat(root.has("metadata")).isTrue();
            assertThat(root.get("elements").has("nodes")).isTrue();
            assertThat(root.get("elements").has("edges")).isTrue();
        }

        @Test
        @DisplayName("should serialize nodes with data wrapper")
        void should_serialize_nodes_with_data_wrapper() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("createOrder")
                    .methodDescriptor("(Lcom/example/OrderRequest;)Lcom/example/Order;")
                    .type(NodeType.ENTRY_POINT)
                    .addUseCase("OrderCreation")
                    .build();
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodesArray = root.path("elements").path("nodes");

            // Then
            assertThat(nodesArray.isArray()).isTrue();
            assertThat(nodesArray.size()).isEqualTo(1);

            JsonNode nodeWrapper = nodesArray.get(0);
            assertThat(nodeWrapper.has("data")).isTrue();

            JsonNode nodeData = nodeWrapper.get("data");
            assertThat(nodeData.get("id").asText()).isEqualTo(node.getId());
            assertThat(nodeData.get("label").asText()).isEqualTo("OrderController.createOrder(OrderRequest)");
            assertThat(nodeData.get("className").asText()).isEqualTo("com.example.OrderController");
            assertThat(nodeData.get("methodName").asText()).isEqualTo("createOrder");
            assertThat(nodeData.get("methodDescriptor").asText()).isEqualTo("(Lcom/example/OrderRequest;)Lcom/example/Order;");
            assertThat(nodeData.get("type").asText()).isEqualTo("ENTRY_POINT");
            assertThat(nodeData.get("useCases").isArray()).isTrue();
            assertThat(nodeData.get("useCases").get(0).asText()).isEqualTo("OrderCreation");
        }

        @Test
        @DisplayName("should serialize edges with data wrapper")
        void should_serialize_edges_with_data_wrapper() throws JsonProcessingException {
            // Given
            Node source = Node.builder()
                    .className("com.example.Controller")
                    .methodName("handle")
                    .methodDescriptor("()V")
                    .build();
            Node target = Node.builder()
                    .className("com.example.Service")
                    .methodName("process")
                    .methodDescriptor("()V")
                    .build();
            graph.addNode(source);
            graph.addNode(target);

            Edge edge = Edge.builder()
                    .id("e1")
                    .source(source.getId())
                    .target(target.getId())
                    .callType("INVOKE_VIRTUAL")
                    .build();
            graph.addEdge(edge);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode edgesArray = root.path("elements").path("edges");

            // Then
            assertThat(edgesArray.isArray()).isTrue();
            assertThat(edgesArray.size()).isEqualTo(1);

            JsonNode edgeWrapper = edgesArray.get(0);
            assertThat(edgeWrapper.has("data")).isTrue();

            JsonNode edgeData = edgeWrapper.get("data");
            assertThat(edgeData.get("id").asText()).isEqualTo("e1");
            assertThat(edgeData.get("source").asText()).isEqualTo(source.getId());
            assertThat(edgeData.get("target").asText()).isEqualTo(target.getId());
            assertThat(edgeData.get("callType").asText()).isEqualTo("INVOKE_VIRTUAL");
        }

        @Test
        @DisplayName("should serialize metadata with all fields")
        void should_serialize_metadata_with_all_fields() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();
            graph.addNode(node);
            graph.addUseCase(new UseCase("UC1"));
            graph.getMetadata().setProjectName("my-project");
            graph.getMetadata().setAnalyzedAt(Instant.parse("2026-01-23T14:30:00Z"));
            graph.updateMetadataCounts();

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode metadata = root.path("metadata");

            // Then
            assertThat(metadata.get("projectName").asText()).isEqualTo("my-project");
            assertThat(metadata.get("analyzedAt").asText()).isEqualTo("2026-01-23T14:30:00Z");
            assertThat(metadata.get("nodeCount").asInt()).isEqualTo(1);
            assertThat(metadata.get("edgeCount").asInt()).isEqualTo(0);
            assertThat(metadata.get("useCaseCount").asInt()).isEqualTo(1);
        }

        @Test
        @DisplayName("should not include empty useCases array")
        void should_not_include_empty_use_cases_array() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();
            // Note: no use cases added
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodeData = root.path("elements").path("nodes").get(0).path("data");

            // Then - useCases should not be present when empty
            assertThat(nodeData.has("useCases")).isFalse();
        }

        @Test
        @DisplayName("should not include null optional fields")
        void should_not_include_null_optional_fields() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();
            // Note: sourceFile and lineNumber not set
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodeData = root.path("elements").path("nodes").get(0).path("data");

            // Then
            assertThat(nodeData.has("sourceFile")).isFalse();
            assertThat(nodeData.has("lineNumber")).isFalse();
        }

        @Test
        @DisplayName("should serialize entry point fields when set")
        void should_serialize_entry_point_fields_when_set() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Controller")
                    .methodName("handleRequest")
                    .methodDescriptor("()V")
                    .entryPoint(true)
                    .entryPointType("NO_CALLERS")
                    .build();
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodeData = root.path("elements").path("nodes").get(0).path("data");

            // Then
            assertThat(nodeData.get("entryPoint").asBoolean()).isTrue();
            assertThat(nodeData.get("entryPointType").asText()).isEqualTo("NO_CALLERS");
        }

        @Test
        @DisplayName("should not include entryPoint field when false")
        void should_not_include_entryPoint_field_when_false() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Service")
                    .methodName("process")
                    .methodDescriptor("()V")
                    .build();
            // Note: entryPoint defaults to false
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodeData = root.path("elements").path("nodes").get(0).path("data");

            // Then - entryPoint should not be present when false (NON_DEFAULT)
            assertThat(nodeData.has("entryPoint")).isFalse();
            assertThat(nodeData.has("entryPointType")).isFalse();
        }

        @Test
        @DisplayName("should serialize entry point count in metadata")
        void should_serialize_entry_point_count_in_metadata() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();
            graph.addNode(node);
            graph.getMetadata().setEntryPointCount(5);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode metadata = root.path("metadata");

            // Then
            assertThat(metadata.get("entryPointCount").asInt()).isEqualTo(5);
        }

        @Test
        @DisplayName("should serialize output point fields when set")
        void should_serialize_output_point_fields_when_set() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("org.lib.JdbcTemplate")
                    .methodName("query")
                    .methodDescriptor("(Ljava/lang/String;)V")
                    .outputPoint(true)
                    .outputPointType("EXTERNAL_CALL")
                    .build();
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodeData = root.path("elements").path("nodes").get(0).path("data");

            // Then
            assertThat(nodeData.get("outputPoint").asBoolean()).isTrue();
            assertThat(nodeData.get("outputPointType").asText()).isEqualTo("EXTERNAL_CALL");
        }

        @Test
        @DisplayName("should not include outputPoint field when false")
        void should_not_include_outputPoint_field_when_false() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Service")
                    .methodName("process")
                    .methodDescriptor("()V")
                    .build();
            // Note: outputPoint defaults to false
            graph.addNode(node);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode nodeData = root.path("elements").path("nodes").get(0).path("data");

            // Then - outputPoint should not be present when false (NON_DEFAULT)
            assertThat(nodeData.has("outputPoint")).isFalse();
            assertThat(nodeData.has("outputPointType")).isFalse();
        }

        @Test
        @DisplayName("should serialize output point count in metadata")
        void should_serialize_output_point_count_in_metadata() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();
            graph.addNode(node);
            graph.getMetadata().setOutputPointCount(7);

            // When
            String json = objectMapper.writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);
            JsonNode metadata = root.path("metadata");

            // Then
            assertThat(metadata.get("outputPointCount").asInt()).isEqualTo(7);
        }
    }

    @Nested
    @DisplayName("Node serialization")
    class NodeSerializationTests {

        @Test
        @DisplayName("should serialize node with all fields")
        void should_serialize_node_with_all_fields() throws JsonProcessingException {
            // Given
            Node node = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("createOrder")
                    .methodDescriptor("(Lcom/example/OrderRequest;)Lcom/example/Order;")
                    .type(NodeType.ENTRY_POINT)
                    .sourceFile("OrderController.java")
                    .lineNumber(42)
                    .addUseCase("OrderCreation")
                    .addUseCase("OrderModification")
                    .build();

            // When
            String json = objectMapper.writeValueAsString(node);
            JsonNode nodeJson = objectMapper.readTree(json);

            // Then
            assertThat(nodeJson.get("id").asText()).contains("OrderController");
            assertThat(nodeJson.get("label").asText()).isEqualTo("OrderController.createOrder(OrderRequest)");
            assertThat(nodeJson.get("className").asText()).isEqualTo("com.example.OrderController");
            assertThat(nodeJson.get("methodName").asText()).isEqualTo("createOrder");
            assertThat(nodeJson.get("methodDescriptor").asText()).isEqualTo("(Lcom/example/OrderRequest;)Lcom/example/Order;");
            assertThat(nodeJson.get("type").asText()).isEqualTo("ENTRY_POINT");
            assertThat(nodeJson.get("sourceLocation").get("file").asText()).isEqualTo("OrderController.java");
            assertThat(nodeJson.get("sourceLocation").get("line").asInt()).isEqualTo(42);
            assertThat(nodeJson.get("useCases").isArray()).isTrue();
            assertThat(nodeJson.get("useCases").size()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Edge serialization")
    class EdgeSerializationTests {

        @Test
        @DisplayName("should serialize edge with all fields")
        void should_serialize_edge_with_all_fields() throws JsonProcessingException {
            // Given
            Edge edge = Edge.builder()
                    .id("e1")
                    .source("source-node-id")
                    .target("target-node-id")
                    .label("calls")
                    .callType("INVOKE_STATIC")
                    .build();

            // When
            String json = objectMapper.writeValueAsString(edge);
            JsonNode edgeJson = objectMapper.readTree(json);

            // Then
            assertThat(edgeJson.get("id").asText()).isEqualTo("e1");
            assertThat(edgeJson.get("source").asText()).isEqualTo("source-node-id");
            assertThat(edgeJson.get("target").asText()).isEqualTo("target-node-id");
            assertThat(edgeJson.get("label").asText()).isEqualTo("calls");
            assertThat(edgeJson.get("callType").asText()).isEqualTo("INVOKE_STATIC");
        }

        @Test
        @DisplayName("should not include null label and callType")
        void should_not_include_null_optional_fields() throws JsonProcessingException {
            // Given
            Edge edge = new Edge("e1", "source", "target");

            // When
            String json = objectMapper.writeValueAsString(edge);
            JsonNode edgeJson = objectMapper.readTree(json);

            // Then
            assertThat(edgeJson.has("label")).isFalse();
            assertThat(edgeJson.has("callType")).isFalse();
        }
    }

    @Nested
    @DisplayName("Complete graph serialization")
    class CompleteGraphSerializationTests {

        @Test
        @DisplayName("should produce valid Cytoscape.js JSON structure")
        void should_produce_valid_cytoscape_json_structure() throws JsonProcessingException {
            // Given - create a realistic graph
            Node controller = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("createOrder")
                    .methodDescriptor("(Lcom/example/OrderRequest;)Lcom/example/Order;")
                    .type(NodeType.ENTRY_POINT)
                    .addUseCase("OrderCreation")
                    .build();

            Node service = Node.builder()
                    .className("com.example.OrderService")
                    .methodName("processOrder")
                    .methodDescriptor("(Lcom/example/Order;)V")
                    .addUseCase("OrderCreation")
                    .build();

            Node repository = Node.builder()
                    .className("com.example.OrderRepository")
                    .methodName("save")
                    .methodDescriptor("(Lcom/example/Order;)Lcom/example/Order;")
                    .type(NodeType.OUTPUT_POINT)
                    .addUseCase("OrderCreation")
                    .build();

            graph.addNode(controller);
            graph.addNode(service);
            graph.addNode(repository);

            graph.addEdge(Edge.builder()
                    .source(controller.getId())
                    .target(service.getId())
                    .callType("INVOKE_VIRTUAL")
                    .build());

            graph.addEdge(Edge.builder()
                    .source(service.getId())
                    .target(repository.getId())
                    .callType("INVOKE_INTERFACE")
                    .build());

            graph.addUseCase(new UseCase("OrderCreation", "Order Creation"));
            graph.getMetadata().setProjectName("order-service");
            graph.updateMetadataCounts();

            // When
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(graph);
            JsonNode root = objectMapper.readTree(json);

            // Then - verify structure
            assertThat(root.path("elements").path("nodes").size()).isEqualTo(3);
            assertThat(root.path("elements").path("edges").size()).isEqualTo(2);
            assertThat(root.path("metadata").path("nodeCount").asInt()).isEqualTo(3);
            assertThat(root.path("metadata").path("edgeCount").asInt()).isEqualTo(2);
            assertThat(root.path("metadata").path("useCaseCount").asInt()).isEqualTo(1);

            // Verify each node has data wrapper
            for (JsonNode nodeWrapper : root.path("elements").path("nodes")) {
                assertThat(nodeWrapper.has("data")).isTrue();
                assertThat(nodeWrapper.get("data").has("id")).isTrue();
                assertThat(nodeWrapper.get("data").has("label")).isTrue();
            }

            // Verify each edge has data wrapper
            for (JsonNode edgeWrapper : root.path("elements").path("edges")) {
                assertThat(edgeWrapper.has("data")).isTrue();
                assertThat(edgeWrapper.get("data").has("source")).isTrue();
                assertThat(edgeWrapper.get("data").has("target")).isTrue();
            }
        }
    }
}
