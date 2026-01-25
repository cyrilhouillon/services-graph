package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OutputPointDetector")
class OutputPointDetectorTest {

    private OutputPointDetector detector;

    @BeforeEach
    void setUp() {
        detector = new OutputPointDetector();
    }

    @Nested
    @DisplayName("edge cases")
    class EdgeCases {

        @Test
        @DisplayName("should return zero when graph is null")
        void should_return_zero_when_graph_is_null() {
            int count = detector.detectOutputPoints(null, Set.of());
            assertThat(count).isZero();
        }

        @Test
        @DisplayName("should return zero when graph is empty")
        void should_return_zero_when_graph_is_empty() {
            Graph graph = new Graph();
            int count = detector.detectOutputPoints(graph, Set.of());
            assertThat(count).isZero();
        }

        @Test
        @DisplayName("should return zero when all nodes are internal")
        void should_return_zero_when_all_nodes_are_internal() {
            Graph graph = new Graph();
            graph.addNode(createNode("com.example.A", "method", "()V"));
            graph.addNode(createNode("com.example.B", "process", "()V"));
            graph.addEdge(createEdge("com.example.A.method()V", "com.example.B.process()V"));

            Set<String> analyzed = Set.of("com.example.A", "com.example.B");
            int count = detector.detectOutputPoints(graph, analyzed);

            assertThat(count).isZero();
        }

        @Test
        @DisplayName("should handle null analyzedClassNames as empty set")
        void should_handle_null_analyzedClassNames_as_empty_set() {
            Graph graph = new Graph();
            graph.addNode(createNode("com.example.A", "method", "()V"));

            int count = detector.detectOutputPoints(graph, null);

            assertThat(count).isEqualTo(1);
        }

        @Test
        @DisplayName("should handle graph with no edges")
        void should_handle_graph_with_no_edges() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "run", "()V");
            graph.addNode(internal);

            int count = detector.detectOutputPoints(graph, Set.of("com.example.Service"));

            assertThat(count).isZero();
            assertThat(internal.isOutputPoint()).isFalse();
        }
    }

    @Nested
    @DisplayName("standard detection")
    class StandardDetection {

        @Test
        @DisplayName("should detect output point when target is external")
        void should_detect_output_point_when_target_is_external() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "call", "()V");
            Node external = createNode("org.lib.Client", "send", "(Ljava/lang/String;)V");
            graph.addNode(internal);
            graph.addNode(external);
            graph.addEdge(createEdge(internal.getId(), external.getId()));

            int count = detector.detectOutputPoints(graph, Set.of("com.example.Service"));

            assertThat(count).isEqualTo(1);
            assertThat(external.isOutputPoint()).isTrue();
            assertThat(external.getOutputPointType()).isEqualTo("EXTERNAL_CALL");
            assertThat(internal.isOutputPoint()).isFalse();
        }

        @Test
        @DisplayName("should detect multiple output points")
        void should_detect_multiple_output_points() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "process", "()V");
            Node ext1 = createNode("org.db.JdbcTemplate", "query", "(Ljava/lang/String;)V");
            Node ext2 = createNode("org.http.RestClient", "get", "(Ljava/lang/String;)V");
            graph.addNode(internal);
            graph.addNode(ext1);
            graph.addNode(ext2);
            graph.addEdge(createEdge(internal.getId(), ext1.getId()));
            graph.addEdge(createEdge(internal.getId(), ext2.getId()));

            int count = detector.detectOutputPoints(graph, Set.of("com.example.Service"));

            assertThat(count).isEqualTo(2);
            assertThat(ext1.isOutputPoint()).isTrue();
            assertThat(ext2.isOutputPoint()).isTrue();
            assertThat(internal.isOutputPoint()).isFalse();
        }

        @Test
        @DisplayName("should not double mark shared external node")
        void should_not_double_mark_shared_external_node() {
            Graph graph = new Graph();
            Node caller1 = createNode("com.example.A", "call", "()V");
            Node caller2 = createNode("com.example.B", "invoke", "()V");
            Node external = createNode("org.lib.Client", "send", "()V");
            graph.addNode(caller1);
            graph.addNode(caller2);
            graph.addNode(external);
            graph.addEdge(createEdge(caller1.getId(), external.getId()));
            graph.addEdge(createEdge(caller2.getId(), external.getId()));

            int count = detector.detectOutputPoints(graph, Set.of("com.example.A", "com.example.B"));

            // Only 1 output point (the external node), not 2
            assertThat(count).isEqualTo(1);
            assertThat(external.isOutputPoint()).isTrue();
        }

        @Test
        @DisplayName("should mark all as output points when analyzed set is empty")
        void should_mark_all_as_output_points_when_analyzed_set_is_empty() {
            Graph graph = new Graph();
            Node node1 = createNode("com.example.A", "method", "()V");
            Node node2 = createNode("com.example.B", "method", "()V");
            graph.addNode(node1);
            graph.addNode(node2);

            int count = detector.detectOutputPoints(graph, Set.of());

            assertThat(count).isEqualTo(2);
            assertThat(node1.isOutputPoint()).isTrue();
            assertThat(node2.isOutputPoint()).isTrue();
        }

        @Test
        @DisplayName("should set TYPE_EXTERNAL_CALL constant correctly")
        void should_set_type_external_call_constant() {
            assertThat(OutputPointDetector.TYPE_EXTERNAL_CALL).isEqualTo("EXTERNAL_CALL");
        }

        @Test
        @DisplayName("should not modify internal nodes")
        void should_not_modify_internal_nodes() {
            Graph graph = new Graph();
            Node internal1 = createNode("com.example.Service", "run", "()V");
            Node internal2 = createNode("com.example.Repository", "save", "(Ljava/lang/Object;)V");
            Node external = createNode("org.lib.Client", "send", "()V");
            graph.addNode(internal1);
            graph.addNode(internal2);
            graph.addNode(external);
            graph.addEdge(createEdge(internal1.getId(), internal2.getId()));
            graph.addEdge(createEdge(internal1.getId(), external.getId()));

            detector.detectOutputPoints(graph, Set.of("com.example.Service", "com.example.Repository"));

            assertThat(internal1.isOutputPoint()).isFalse();
            assertThat(internal1.getOutputPointType()).isNull();
            assertThat(internal2.isOutputPoint()).isFalse();
            assertThat(internal2.getOutputPointType()).isNull();
            assertThat(external.isOutputPoint()).isTrue();
            assertThat(external.getOutputPointType()).isEqualTo("EXTERNAL_CALL");
        }
    }

    // Helper methods

    private Node createNode(String className, String methodName, String descriptor) {
        return Node.builder()
                .className(className)
                .methodName(methodName)
                .methodDescriptor(descriptor)
                .build();
    }

    private Edge createEdge(String sourceId, String targetId) {
        return new Edge(Edge.createId(sourceId, targetId), sourceId, targetId);
    }
}
