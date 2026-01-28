package com.servicesgraph.core.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Graph")
class GraphTest {

    private Graph graph;

    @BeforeEach
    void setUp() {
        graph = new Graph();
    }

    private Node createNode(String className, String methodName, String descriptor) {
        return Node.builder()
                .className(className)
                .methodName(methodName)
                .methodDescriptor(descriptor)
                .build();
    }

    @Nested
    @DisplayName("addNode")
    class AddNodeTests {

        @Test
        @DisplayName("should add node successfully")
        void should_add_node_successfully() {
            Node node = createNode("com.example.Service", "process", "()V");

            graph.addNode(node);

            assertThat(graph.containsNode(node.getId())).isTrue();
            assertThat(graph.getNodeCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should throw when node is null")
        void should_throw_when_node_is_null() {
            assertThatThrownBy(() -> graph.addNode(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("node must not be null");
        }

        @Test
        @DisplayName("should throw when duplicate node id")
        void should_throw_when_duplicate_node_id() {
            Node node1 = createNode("com.example.Service", "process", "()V");
            Node node2 = createNode("com.example.Service", "process", "()V"); // Same ID

            graph.addNode(node1);

            assertThatThrownBy(() -> graph.addNode(node2))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("should add multiple nodes with different ids")
        void should_add_multiple_nodes_with_different_ids() {
            Node node1 = createNode("com.example.Service", "methodA", "()V");
            Node node2 = createNode("com.example.Service", "methodB", "()V");

            graph.addNode(node1);
            graph.addNode(node2);

            assertThat(graph.getNodeCount()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("getNode")
    class GetNodeTests {

        @Test
        @DisplayName("should return node when exists")
        void should_return_node_when_exists() {
            Node node = createNode("com.example.Service", "process", "()V");
            graph.addNode(node);

            Optional<Node> found = graph.getNode(node.getId());

            assertThat(found).isPresent();
            assertThat(found.get()).isEqualTo(node);
        }

        @Test
        @DisplayName("should return empty when node not found")
        void should_return_empty_when_not_found() {
            Optional<Node> found = graph.getNode("non-existent-id");

            assertThat(found).isEmpty();
        }
    }

    @Nested
    @DisplayName("addEdge")
    class AddEdgeTests {

        @Test
        @DisplayName("should add edge when source and target exist")
        void should_add_edge_when_nodes_exist() {
            Node source = createNode("com.example.Controller", "handle", "()V");
            Node target = createNode("com.example.Service", "process", "()V");
            graph.addNode(source);
            graph.addNode(target);

            Edge edge = Edge.builder()
                    .source(source.getId())
                    .target(target.getId())
                    .build();
            graph.addEdge(edge);

            assertThat(graph.getEdgeCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should throw when source node not found")
        void should_throw_when_source_not_found() {
            Node target = createNode("com.example.Service", "process", "()V");
            graph.addNode(target);

            Edge edge = Edge.builder()
                    .source("non-existent-source")
                    .target(target.getId())
                    .build();

            assertThatThrownBy(() -> graph.addEdge(edge))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Source node")
                    .hasMessageContaining("does not exist");
        }

        @Test
        @DisplayName("should throw when target node not found")
        void should_throw_when_target_not_found() {
            Node source = createNode("com.example.Controller", "handle", "()V");
            graph.addNode(source);

            Edge edge = Edge.builder()
                    .source(source.getId())
                    .target("non-existent-target")
                    .build();

            assertThatThrownBy(() -> graph.addEdge(edge))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Target node")
                    .hasMessageContaining("does not exist");
        }

        @Test
        @DisplayName("should throw when edge is null")
        void should_throw_when_edge_is_null() {
            assertThatThrownBy(() -> graph.addEdge(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("edge must not be null");
        }
    }

    @Nested
    @DisplayName("removeEdge")
    class RemoveEdgeTests {

        @Test
        @DisplayName("should remove existing edge by id")
        void should_remove_existing_edge() {
            Node source = createNode("com.example.Controller", "handle", "()V");
            Node target = createNode("com.example.Service", "process", "()V");
            graph.addNode(source);
            graph.addNode(target);

            Edge edge = Edge.builder().source(source.getId()).target(target.getId()).build();
            graph.addEdge(edge);
            assertThat(graph.getEdgeCount()).isEqualTo(1);

            boolean removed = graph.removeEdge(edge.getId());

            assertThat(removed).isTrue();
            assertThat(graph.getEdgeCount()).isZero();
            assertThat(graph.getEdges()).isEmpty();
        }

        @Test
        @DisplayName("should return false when edge id does not exist")
        void should_return_false_when_edge_not_found() {
            boolean removed = graph.removeEdge("non-existent-id");

            assertThat(removed).isFalse();
        }

        @Test
        @DisplayName("should batch remove multiple edges efficiently")
        void should_batch_remove_multiple_edges() {
            Node source = createNode("com.example.Controller", "handle", "()V");
            Node target1 = createNode("com.example.Service1", "process", "()V");
            Node target2 = createNode("com.example.Service2", "process", "()V");
            Node target3 = createNode("com.example.Service3", "process", "()V");
            graph.addNode(source);
            graph.addNode(target1);
            graph.addNode(target2);
            graph.addNode(target3);

            Edge e1 = Edge.builder().source(source.getId()).target(target1.getId()).build();
            Edge e2 = Edge.builder().source(source.getId()).target(target2.getId()).build();
            Edge e3 = Edge.builder().source(source.getId()).target(target3.getId()).build();
            graph.addEdge(e1);
            graph.addEdge(e2);
            graph.addEdge(e3);
            assertThat(graph.getEdgeCount()).isEqualTo(3);

            int removed = graph.removeEdges(Set.of(e1.getId(), e3.getId()));

            assertThat(removed).isEqualTo(2);
            assertThat(graph.getEdgeCount()).isEqualTo(1);
            assertThat(graph.getEdges().get(0).getId()).isEqualTo(e2.getId());
            assertThat(graph.getOutgoingEdges(source.getId())).hasSize(1);
            assertThat(graph.getIncomingEdges(target1.getId())).isEmpty();
            assertThat(graph.getIncomingEdges(target3.getId())).isEmpty();
        }

        @Test
        @DisplayName("should return zero when batch removing with empty set")
        void should_return_zero_for_empty_batch_removal() {
            assertThat(graph.removeEdges(Set.of())).isZero();
            assertThat(graph.removeEdges(null)).isZero();
        }

        @Test
        @DisplayName("should update outgoing and incoming indexes after removal")
        void should_update_indexes_after_removal() {
            Node source = createNode("com.example.Controller", "handle", "()V");
            Node target = createNode("com.example.Service", "process", "()V");
            graph.addNode(source);
            graph.addNode(target);

            Edge edge = Edge.builder().source(source.getId()).target(target.getId()).build();
            graph.addEdge(edge);

            graph.removeEdge(edge.getId());

            assertThat(graph.getOutgoingEdges(source.getId())).isEmpty();
            assertThat(graph.getIncomingEdges(target.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("getOutgoingEdges")
    class GetOutgoingEdgesTests {

        @Test
        @DisplayName("should return outgoing edges")
        void should_return_outgoing_edges() {
            Node controller = createNode("com.example.Controller", "handle", "()V");
            Node service1 = createNode("com.example.Service1", "process", "()V");
            Node service2 = createNode("com.example.Service2", "process", "()V");
            graph.addNode(controller);
            graph.addNode(service1);
            graph.addNode(service2);

            Edge edge1 = Edge.builder().source(controller.getId()).target(service1.getId()).build();
            Edge edge2 = Edge.builder().source(controller.getId()).target(service2.getId()).build();
            graph.addEdge(edge1);
            graph.addEdge(edge2);

            List<Edge> outgoing = graph.getOutgoingEdges(controller.getId());

            assertThat(outgoing).hasSize(2);
            assertThat(outgoing).extracting(Edge::getTarget)
                    .containsExactlyInAnyOrder(service1.getId(), service2.getId());
        }

        @Test
        @DisplayName("should return empty list when no outgoing edges")
        void should_return_empty_when_no_outgoing_edges() {
            Node node = createNode("com.example.Service", "process", "()V");
            graph.addNode(node);

            List<Edge> outgoing = graph.getOutgoingEdges(node.getId());

            assertThat(outgoing).isEmpty();
        }

        @Test
        @DisplayName("should return empty list for non-existent node")
        void should_return_empty_for_non_existent_node() {
            List<Edge> outgoing = graph.getOutgoingEdges("non-existent");

            assertThat(outgoing).isEmpty();
        }
    }

    @Nested
    @DisplayName("getIncomingEdges")
    class GetIncomingEdgesTests {

        @Test
        @DisplayName("should return incoming edges")
        void should_return_incoming_edges() {
            Node controller1 = createNode("com.example.Controller1", "handle", "()V");
            Node controller2 = createNode("com.example.Controller2", "handle", "()V");
            Node service = createNode("com.example.Service", "process", "()V");
            graph.addNode(controller1);
            graph.addNode(controller2);
            graph.addNode(service);

            Edge edge1 = Edge.builder().source(controller1.getId()).target(service.getId()).build();
            Edge edge2 = Edge.builder().source(controller2.getId()).target(service.getId()).build();
            graph.addEdge(edge1);
            graph.addEdge(edge2);

            List<Edge> incoming = graph.getIncomingEdges(service.getId());

            assertThat(incoming).hasSize(2);
            assertThat(incoming).extracting(Edge::getSource)
                    .containsExactlyInAnyOrder(controller1.getId(), controller2.getId());
        }

        @Test
        @DisplayName("should return empty list when no incoming edges")
        void should_return_empty_when_no_incoming_edges() {
            Node node = createNode("com.example.Controller", "handle", "()V");
            graph.addNode(node);

            List<Edge> incoming = graph.getIncomingEdges(node.getId());

            assertThat(incoming).isEmpty();
        }
    }

    @Nested
    @DisplayName("getNodesByUseCase")
    class GetNodesByUseCaseTests {

        @Test
        @DisplayName("should return nodes belonging to use case")
        void should_return_nodes_by_use_case() {
            Node node1 = Node.builder()
                    .className("com.example.Controller")
                    .methodName("createOrder")
                    .methodDescriptor("()V")
                    .addUseCase("OrderCreation")
                    .build();
            Node node2 = Node.builder()
                    .className("com.example.Service")
                    .methodName("processOrder")
                    .methodDescriptor("()V")
                    .addUseCase("OrderCreation")
                    .build();
            Node node3 = Node.builder()
                    .className("com.example.Other")
                    .methodName("doSomething")
                    .methodDescriptor("()V")
                    .addUseCase("OtherUseCase")
                    .build();

            graph.addNode(node1);
            graph.addNode(node2);
            graph.addNode(node3);

            Set<Node> orderNodes = graph.getNodesByUseCase("OrderCreation");

            assertThat(orderNodes).hasSize(2);
            assertThat(orderNodes).containsExactlyInAnyOrder(node1, node2);
        }

        @Test
        @DisplayName("should return empty set when no nodes match")
        void should_return_empty_when_no_match() {
            Node node = Node.builder()
                    .className("com.example.Service")
                    .methodName("process")
                    .methodDescriptor("()V")
                    .addUseCase("SomeUseCase")
                    .build();
            graph.addNode(node);

            Set<Node> nodes = graph.getNodesByUseCase("NonExistentUseCase");

            assertThat(nodes).isEmpty();
        }

        @Test
        @DisplayName("should find nodes belonging to multiple use cases")
        void should_find_nodes_with_multiple_use_cases() {
            Node sharedNode = Node.builder()
                    .className("com.example.SharedService")
                    .methodName("validate")
                    .methodDescriptor("()V")
                    .addUseCase("OrderCreation")
                    .addUseCase("OrderModification")
                    .build();
            graph.addNode(sharedNode);

            Set<Node> orderCreationNodes = graph.getNodesByUseCase("OrderCreation");
            Set<Node> orderModificationNodes = graph.getNodesByUseCase("OrderModification");

            assertThat(orderCreationNodes).contains(sharedNode);
            assertThat(orderModificationNodes).contains(sharedNode);
        }
    }

    @Nested
    @DisplayName("useCase operations")
    class UseCaseOperationsTests {

        @Test
        @DisplayName("should add and retrieve use case")
        void should_add_and_retrieve_use_case() {
            UseCase useCase = new UseCase("OrderCreation", "Order Creation");
            graph.addUseCase(useCase);

            Optional<UseCase> found = graph.getUseCase("OrderCreation");

            assertThat(found).isPresent();
            assertThat(found.get().getName()).isEqualTo("Order Creation");
        }

        @Test
        @DisplayName("should return empty when use case not found")
        void should_return_empty_when_use_case_not_found() {
            Optional<UseCase> found = graph.getUseCase("NonExistent");

            assertThat(found).isEmpty();
        }

        @Test
        @DisplayName("should update use case count")
        void should_update_use_case_count() {
            graph.addUseCase(new UseCase("UC1"));
            graph.addUseCase(new UseCase("UC2"));

            assertThat(graph.getUseCaseCount()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("metadata")
    class MetadataTests {

        @Test
        @DisplayName("should have default metadata")
        void should_have_default_metadata() {
            assertThat(graph.getMetadata()).isNotNull();
        }

        @Test
        @DisplayName("should update metadata counts")
        void should_update_metadata_counts() {
            Node node1 = createNode("com.example.A", "m", "()V");
            Node node2 = createNode("com.example.B", "m", "()V");
            graph.addNode(node1);
            graph.addNode(node2);
            graph.addEdge(Edge.builder().source(node1.getId()).target(node2.getId()).build());
            graph.addUseCase(new UseCase("UC1"));

            graph.updateMetadataCounts();

            assertThat(graph.getMetadata().getNodeCount()).isEqualTo(2);
            assertThat(graph.getMetadata().getEdgeCount()).isEqualTo(1);
            assertThat(graph.getMetadata().getUseCaseCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("collections")
    class CollectionsTests {

        @Test
        @DisplayName("should return unmodifiable nodes collection")
        void should_return_unmodifiable_nodes() {
            Node node = createNode("com.example.Service", "process", "()V");
            graph.addNode(node);

            assertThatThrownBy(() -> graph.getNodes().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("should return unmodifiable edges list")
        void should_return_unmodifiable_edges() {
            Node n1 = createNode("com.example.A", "m", "()V");
            Node n2 = createNode("com.example.B", "m", "()V");
            graph.addNode(n1);
            graph.addNode(n2);
            graph.addEdge(Edge.builder().source(n1.getId()).target(n2.getId()).build());

            assertThatThrownBy(() -> graph.getEdges().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("should return unmodifiable use cases collection")
        void should_return_unmodifiable_use_cases() {
            graph.addUseCase(new UseCase("UC1"));

            assertThatThrownBy(() -> graph.getUseCases().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
