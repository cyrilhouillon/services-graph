package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("EntryPointDetector")
class EntryPointDetectorTest {

    private EntryPointDetector detector;

    @BeforeEach
    void setUp() {
        detector = new EntryPointDetector();
    }

    private Node createNode(String id) {
        return Node.builder()
                .className("com.example.Test")
                .methodName(id)
                .methodDescriptor("()V")
                .build();
    }

    private Edge createEdge(String source, String target) {
        return Edge.builder()
                .source(source)
                .target(target)
                .build();
    }

    @Nested
    @DisplayName("detectEntryPoints")
    class DetectEntryPointsTests {

        @Test
        @DisplayName("should return zero when graph is null")
        void should_return_zero_when_graph_is_null() {
            int count = detector.detectEntryPoints(null);

            assertThat(count).isZero();
        }

        @Test
        @DisplayName("should return zero when graph is empty")
        void should_return_zero_when_graph_is_empty() {
            Graph graph = new Graph();

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isZero();
        }

        @Test
        @DisplayName("should mark single node as entry point when no edges")
        void should_mark_single_node_as_entry_point_when_no_edges() {
            Graph graph = new Graph();
            Node node = createNode("method1");
            graph.addNode(node);

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isEqualTo(1);
            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_NO_CALLERS);
        }

        @Test
        @DisplayName("should not mark node as entry point when it has caller")
        void should_not_mark_node_as_entry_point_when_it_has_caller() {
            Graph graph = new Graph();
            Node caller = createNode("caller");
            Node callee = createNode("callee");
            graph.addNode(caller);
            graph.addNode(callee);
            graph.addEdge(createEdge(caller.getId(), callee.getId()));

            detector.detectEntryPoints(graph);

            assertThat(caller.isEntryPoint()).isTrue();  // No incoming edge
            assertThat(callee.isEntryPoint()).isFalse(); // Has incoming edge
        }

        @Test
        @DisplayName("should mark node with only outgoing edges as entry point")
        void should_mark_node_with_only_outgoing_edges_as_entry_point() {
            Graph graph = new Graph();
            Node entryNode = createNode("entry");
            Node service1 = createNode("service1");
            Node service2 = createNode("service2");
            graph.addNode(entryNode);
            graph.addNode(service1);
            graph.addNode(service2);
            graph.addEdge(createEdge(entryNode.getId(), service1.getId()));
            graph.addEdge(createEdge(entryNode.getId(), service2.getId()));

            detector.detectEntryPoints(graph);

            assertThat(entryNode.isEntryPoint()).isTrue();
            assertThat(entryNode.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_NO_CALLERS);
            assertThat(service1.isEntryPoint()).isFalse();
            assertThat(service2.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should detect multiple entry points")
        void should_detect_multiple_entry_points() {
            Graph graph = new Graph();
            Node entry1 = createNode("entry1");
            Node entry2 = createNode("entry2");
            Node internal = createNode("internal");
            graph.addNode(entry1);
            graph.addNode(entry2);
            graph.addNode(internal);
            graph.addEdge(createEdge(entry1.getId(), internal.getId()));
            graph.addEdge(createEdge(entry2.getId(), internal.getId()));

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isEqualTo(2);
            assertThat(entry1.isEntryPoint()).isTrue();
            assertThat(entry2.isEntryPoint()).isTrue();
            assertThat(internal.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should handle circular dependency - both nodes have callers")
        void should_handle_circular_dependency_both_nodes_have_callers() {
            Graph graph = new Graph();
            Node nodeA = createNode("a");
            Node nodeB = createNode("b");
            graph.addNode(nodeA);
            graph.addNode(nodeB);
            graph.addEdge(createEdge(nodeA.getId(), nodeB.getId()));
            graph.addEdge(createEdge(nodeB.getId(), nodeA.getId()));

            int count = detector.detectEntryPoints(graph);

            // Both have incoming edges, neither is an entry point
            assertThat(count).isZero();
            assertThat(nodeA.isEntryPoint()).isFalse();
            assertThat(nodeB.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should handle self-calling method - has caller (itself)")
        void should_handle_self_calling_method_has_caller() {
            Graph graph = new Graph();
            Node recursive = createNode("recursive");
            graph.addNode(recursive);
            graph.addEdge(createEdge(recursive.getId(), recursive.getId()));

            int count = detector.detectEntryPoints(graph);

            // Self-call counts as a caller, so NOT an entry point
            assertThat(count).isZero();
            assertThat(recursive.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should handle entry point calling recursive method")
        void should_handle_entry_point_calling_recursive_method() {
            Graph graph = new Graph();
            Node entry = createNode("entry");
            Node recursive = createNode("recursive");
            graph.addNode(entry);
            graph.addNode(recursive);
            graph.addEdge(createEdge(entry.getId(), recursive.getId()));
            graph.addEdge(createEdge(recursive.getId(), recursive.getId()));

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isEqualTo(1);
            assertThat(entry.isEntryPoint()).isTrue();
            assertThat(recursive.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should handle all nodes calling each other - no entry points")
        void should_handle_all_nodes_calling_each_other_no_entry_points() {
            Graph graph = new Graph();
            Node a = createNode("a");
            Node b = createNode("b");
            Node c = createNode("c");
            graph.addNode(a);
            graph.addNode(b);
            graph.addNode(c);
            // Full mesh: everyone calls everyone
            graph.addEdge(Edge.builder().id("1").source(a.getId()).target(b.getId()).build());
            graph.addEdge(Edge.builder().id("2").source(a.getId()).target(c.getId()).build());
            graph.addEdge(Edge.builder().id("3").source(b.getId()).target(a.getId()).build());
            graph.addEdge(Edge.builder().id("4").source(b.getId()).target(c.getId()).build());
            graph.addEdge(Edge.builder().id("5").source(c.getId()).target(a.getId()).build());
            graph.addEdge(Edge.builder().id("6").source(c.getId()).target(b.getId()).build());

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isZero();
            assertThat(a.isEntryPoint()).isFalse();
            assertThat(b.isEntryPoint()).isFalse();
            assertThat(c.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should handle disconnected subgraphs - entry points in each")
        void should_handle_disconnected_subgraphs_entry_points_in_each() {
            Graph graph = new Graph();
            // Subgraph 1: entry1 -> internal1
            Node entry1 = createNode("entry1");
            Node internal1 = createNode("internal1");
            graph.addNode(entry1);
            graph.addNode(internal1);
            graph.addEdge(createEdge(entry1.getId(), internal1.getId()));

            // Subgraph 2: entry2 -> internal2
            Node entry2 = createNode("entry2");
            Node internal2 = createNode("internal2");
            graph.addNode(entry2);
            graph.addNode(internal2);
            graph.addEdge(createEdge(entry2.getId(), internal2.getId()));

            // Isolated node (no edges at all)
            Node isolated = createNode("isolated");
            graph.addNode(isolated);

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isEqualTo(3);
            assertThat(entry1.isEntryPoint()).isTrue();
            assertThat(entry2.isEntryPoint()).isTrue();
            assertThat(isolated.isEntryPoint()).isTrue();
            assertThat(internal1.isEntryPoint()).isFalse();
            assertThat(internal2.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should not double-mark already marked entry point")
        void should_not_double_mark_already_marked_entry_point() {
            Graph graph = new Graph();
            Node node = createNode("method");
            node.setEntryPoint(true);
            node.setEntryPointType("ALREADY_SET");
            graph.addNode(node);

            int count = detector.detectEntryPoints(graph);

            // Still counts it and overwrites the type
            assertThat(count).isEqualTo(1);
            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_NO_CALLERS);
        }

        @Test
        @DisplayName("should return accurate count")
        void should_return_accurate_count() {
            Graph graph = new Graph();
            // Add 5 nodes: 3 entry points, 2 internal
            Node e1 = createNode("e1");
            Node e2 = createNode("e2");
            Node e3 = createNode("e3");
            Node i1 = createNode("i1");
            Node i2 = createNode("i2");
            graph.addNode(e1);
            graph.addNode(e2);
            graph.addNode(e3);
            graph.addNode(i1);
            graph.addNode(i2);

            // e1 -> i1, e2 -> i1, e3 -> i2, i1 -> i2
            graph.addEdge(createEdge(e1.getId(), i1.getId()));
            graph.addEdge(createEdge(e2.getId(), i1.getId()));
            graph.addEdge(createEdge(e3.getId(), i2.getId()));
            graph.addEdge(createEdge(i1.getId(), i2.getId()));

            int count = detector.detectEntryPoints(graph);

            assertThat(count).isEqualTo(3);
        }
    }
}
