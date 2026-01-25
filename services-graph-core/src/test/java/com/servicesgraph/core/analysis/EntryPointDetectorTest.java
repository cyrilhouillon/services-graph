package com.servicesgraph.core.analysis;

import com.servicesgraph.core.config.AnalysisConfig.EntryPointConfig;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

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

    @Nested
    @DisplayName("detectEntryPoints with config")
    class DetectEntryPointsWithConfigTests {

        private Node createNodeWithClass(String className, String methodName) {
            return Node.builder()
                    .className(className)
                    .methodName(methodName)
                    .methodDescriptor("()V")
                    .build();
        }

        private EntryPointConfig configWithExclude(String... patterns) {
            EntryPointConfig config = new EntryPointConfig();
            config.setExclude(List.of(patterns));
            return config;
        }

        private EntryPointConfig configWithForceInclude(String... patterns) {
            EntryPointConfig config = new EntryPointConfig();
            config.setForceInclude(List.of(patterns));
            return config;
        }

        private EntryPointConfig configWithBoth(List<String> exclude, List<String> forceInclude) {
            EntryPointConfig config = new EntryPointConfig();
            config.setExclude(exclude);
            config.setForceInclude(forceInclude);
            return config;
        }

        @Test
        @DisplayName("should exclude matching entry points when exclude pattern")
        void should_exclude_matching_entry_points_when_exclude_pattern() {
            Graph graph = new Graph();
            Node testNode = createNodeWithClass("com.example.OrderServiceTest", "testCreate");
            Node normalNode = createNodeWithClass("com.example.OrderService", "create");
            graph.addNode(testNode);
            graph.addNode(normalNode);

            // Both have no callers → both would be entry points without config
            EntryPointConfig config = configWithExclude("*Test.*");

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isEqualTo(1);
            assertThat(testNode.isEntryPoint()).isFalse();
            assertThat(normalNode.isEntryPoint()).isTrue();
        }

        @Test
        @DisplayName("should keep non-matching entry points when exclude pattern")
        void should_keep_non_matching_entry_points_when_exclude_pattern() {
            Graph graph = new Graph();
            Node controller = createNodeWithClass("com.example.OrderController", "create");
            Node service = createNodeWithClass("com.example.OrderService", "process");
            graph.addNode(controller);
            graph.addNode(service);

            EntryPointConfig config = configWithExclude("*Config.*");

            int count = detector.detectEntryPoints(graph, config);

            // Neither matches "*Config.*", both remain entry points
            assertThat(count).isEqualTo(2);
            assertThat(controller.isEntryPoint()).isTrue();
            assertThat(service.isEntryPoint()).isTrue();
        }

        @Test
        @DisplayName("should force include when forceInclude pattern")
        void should_force_include_when_forceInclude_pattern() {
            Graph graph = new Graph();
            Node controller = createNodeWithClass("com.example.OrderController", "create");
            Node service = createNodeWithClass("com.example.OrderService", "process");
            graph.addNode(controller);
            graph.addNode(service);
            // service is called by controller
            graph.addEdge(createEdge(controller.getId(), service.getId()));

            // service has callers → not entry point by default
            // forceInclude should mark it as entry point
            EntryPointConfig config = configWithForceInclude("*Service.*");

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isEqualTo(2);
            assertThat(controller.isEntryPoint()).isTrue();
            assertThat(controller.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_NO_CALLERS);
            assertThat(service.isEntryPoint()).isTrue();
            assertThat(service.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_FORCE_INCLUDED);
        }

        @Test
        @DisplayName("should force include node with callers when pattern matches")
        void should_force_include_node_with_callers_when_pattern_matches() {
            Graph graph = new Graph();
            Node caller = createNodeWithClass("com.example.App", "main");
            Node target = createNodeWithClass("com.example.OrderController", "handle");
            graph.addNode(caller);
            graph.addNode(target);
            graph.addEdge(createEdge(caller.getId(), target.getId()));

            // target has a caller, normally not an entry point
            EntryPointConfig config = configWithForceInclude("*Controller.*");

            int count = detector.detectEntryPoints(graph, config);

            assertThat(target.isEntryPoint()).isTrue();
            assertThat(target.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_FORCE_INCLUDED);
        }

        @Test
        @DisplayName("should prioritize forceInclude over exclude when both match")
        void should_prioritize_forceInclude_over_exclude_when_both_match() {
            Graph graph = new Graph();
            // Node that matches both exclude and forceInclude
            Node node = createNodeWithClass("com.example.TestController", "test");
            graph.addNode(node);

            EntryPointConfig config = configWithBoth(
                    List.of("*Test*.*"),       // Would exclude
                    List.of("*Controller.*")   // Should force-include (wins)
            );

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isEqualTo(1);
            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_FORCE_INCLUDED);
        }

        @Test
        @DisplayName("should match wildcard in class name")
        void should_match_wildcard_in_class_name() {
            Graph graph = new Graph();
            Node node1 = createNodeWithClass("com.example.UserTest", "run");
            Node node2 = createNodeWithClass("com.example.OrderTest", "run");
            Node node3 = createNodeWithClass("com.example.OrderService", "run");
            graph.addNode(node1);
            graph.addNode(node2);
            graph.addNode(node3);

            // Label is "UserTest.run()", "OrderTest.run()", "OrderService.run()"
            EntryPointConfig config = configWithExclude("*Test.*");

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isEqualTo(1);
            assertThat(node1.isEntryPoint()).isFalse();
            assertThat(node2.isEntryPoint()).isFalse();
            assertThat(node3.isEntryPoint()).isTrue();
        }

        @Test
        @DisplayName("should match wildcard in method name")
        void should_match_wildcard_in_method_name() {
            Graph graph = new Graph();
            Node node = createNodeWithClass("com.example.Service", "testCreate");
            graph.addNode(node);

            // Label: "Service.testCreate()"
            // ID: "com.example.Service.testCreate()V"
            // Pattern "*.*Create*" should match label "Service.testCreate()"
            EntryPointConfig config = configWithExclude("*.*Create*");

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isZero();
            assertThat(node.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should match double wildcard across packages")
        void should_match_double_wildcard_across_packages() {
            Graph graph = new Graph();
            Node node = createNodeWithClass("com.example.deep.nested.OrderService", "create");
            graph.addNode(node);

            // ID: "com.example.deep.nested.OrderService.create()V"
            EntryPointConfig config = configWithExclude("**OrderService.*");

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isZero();
            assertThat(node.isEntryPoint()).isFalse();
        }

        @Test
        @DisplayName("should use default behavior when null config")
        void should_use_default_behavior_when_null_config() {
            Graph graph = new Graph();
            Node node = createNode("method");
            graph.addNode(node);

            int count = detector.detectEntryPoints(graph, null);

            assertThat(count).isEqualTo(1);
            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_NO_CALLERS);
        }

        @Test
        @DisplayName("should use default behavior when empty config")
        void should_use_default_behavior_when_empty_config() {
            Graph graph = new Graph();
            Node node = createNode("method");
            graph.addNode(node);

            EntryPointConfig config = new EntryPointConfig();

            int count = detector.detectEntryPoints(graph, config);

            assertThat(count).isEqualTo(1);
            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_NO_CALLERS);
        }

        @Test
        @DisplayName("should set type force included when forced")
        void should_set_type_force_included_when_forced() {
            Graph graph = new Graph();
            Node caller = createNodeWithClass("com.example.App", "main");
            Node forced = createNodeWithClass("com.example.OrderEndpoint", "handle");
            graph.addNode(caller);
            graph.addNode(forced);
            graph.addEdge(createEdge(caller.getId(), forced.getId()));

            EntryPointConfig config = configWithForceInclude("*Endpoint.*");

            detector.detectEntryPoints(graph, config);

            assertThat(forced.getEntryPointType()).isEqualTo(EntryPointDetector.TYPE_FORCE_INCLUDED);
        }
    }

    @Nested
    @DisplayName("globToRegex")
    class GlobToRegexTests {

        @Test
        @DisplayName("should convert single star to non-dot matcher")
        void should_convert_single_star_to_non_dot_matcher() {
            String regex = EntryPointDetector.globToRegex("*Test");

            assertThat("OrderTest").matches(regex);
            assertThat("Test").matches(regex);
            assertThat("com.example.Test").doesNotMatch(regex); // dot not allowed
        }

        @Test
        @DisplayName("should convert double star to match across dots")
        void should_convert_double_star_to_match_across_dots() {
            String regex = EntryPointDetector.globToRegex("**Test");

            assertThat("OrderTest").matches(regex);
            assertThat("com.example.OrderTest").matches(regex);
        }

        @Test
        @DisplayName("should escape dots")
        void should_escape_dots() {
            String regex = EntryPointDetector.globToRegex("*Controller.*");

            assertThat("OrderController.create").matches(regex);
            assertThat("OrderControllerXcreate").doesNotMatch(regex); // dot is literal
        }

        @Test
        @DisplayName("should handle complex patterns")
        void should_handle_complex_patterns() {
            String regex = EntryPointDetector.globToRegex("**.controller.*Controller.*");

            assertThat("com.example.controller.OrderController.create").matches(regex);
            assertThat("app.controller.UserController.get").matches(regex);
            // "controller.UserController.get" does not match because ** needs
            // at least the dot before "controller" to anchor
            assertThat("controller.UserController.get").doesNotMatch(regex);
        }
    }
}
