package com.servicesgraph.core.analysis;

import com.servicesgraph.core.config.AnalysisConfig.OutputPointConfig;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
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

    @Nested
    @DisplayName("detection with config")
    class DetectionWithConfig {

        private OutputPointConfig configWithExclude(String... patterns) {
            OutputPointConfig config = new OutputPointConfig();
            config.setExclude(List.of(patterns));
            return config;
        }

        private OutputPointConfig configWithForceInclude(String... patterns) {
            OutputPointConfig config = new OutputPointConfig();
            config.setForceInclude(List.of(patterns));
            return config;
        }

        private OutputPointConfig configWithBoth(List<String> exclude, List<String> forceInclude) {
            OutputPointConfig config = new OutputPointConfig();
            config.setExclude(exclude);
            config.setForceInclude(forceInclude);
            return config;
        }

        @Test
        @DisplayName("should exclude matching output points when exclude patterns configured")
        void should_exclude_matching_output_points_when_exclude_patterns_configured() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "call", "()V");
            Node slf4j = createNode("org.slf4j.Logger", "info", "(Ljava/lang/String;)V");
            Node rabbitmq = createNode("com.rabbitmq.Client", "send", "(Ljava/lang/String;)V");
            graph.addNode(internal);
            graph.addNode(slf4j);
            graph.addNode(rabbitmq);

            OutputPointConfig config = configWithExclude("org.slf4j.**");
            OutputPointResult result = detector.detectOutputPointsWithResult(
                    graph, Set.of("com.example.Service"), config);

            assertThat(slf4j.isOutputPoint()).isFalse();
            assertThat(rabbitmq.isOutputPoint()).isTrue();
            assertThat(result.finalCount()).isEqualTo(1);
            assertThat(result.excludedCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should force include when forceInclude overrides exclude")
        void should_force_include_when_forceInclude_overrides_exclude() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "call", "()V");
            Node jdbc = createNode("org.springframework.jdbc.JdbcTemplate", "query", "(Ljava/lang/String;)V");
            Node web = createNode("org.springframework.web.RestTemplate", "get", "(Ljava/lang/String;)V");
            graph.addNode(internal);
            graph.addNode(jdbc);
            graph.addNode(web);

            OutputPointConfig config = configWithBoth(
                    List.of("org.springframework.**"),
                    List.of("org.springframework.jdbc.**")
            );
            OutputPointResult result = detector.detectOutputPointsWithResult(
                    graph, Set.of("com.example.Service"), config);

            // jdbc matches forceInclude → should be output point
            assertThat(jdbc.isOutputPoint()).isTrue();
            assertThat(jdbc.getOutputPointType()).isEqualTo(OutputPointDetector.TYPE_FORCE_INCLUDED);
            // web excluded and NOT force-included → should NOT be output point
            assertThat(web.isOutputPoint()).isFalse();

            assertThat(result.finalCount()).isEqualTo(1);
            assertThat(result.excludedCount()).isEqualTo(2);
            assertThat(result.forceIncludedCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should use force included type when force included")
        void should_use_force_included_type_when_force_included() {
            Graph graph = new Graph();
            Node external = createNode("org.springframework.jdbc.JdbcTemplate", "query", "()V");
            graph.addNode(external);

            OutputPointConfig config = configWithBoth(
                    List.of("org.springframework.**"),
                    List.of("org.springframework.jdbc.**")
            );
            detector.detectOutputPointsWithResult(graph, Set.of(), config);

            assertThat(external.getOutputPointType()).isEqualTo(OutputPointDetector.TYPE_FORCE_INCLUDED);
        }

        @Test
        @DisplayName("should return correct result counts")
        void should_return_correct_result_counts() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "call", "()V");
            Node ext1 = createNode("org.slf4j.Logger", "info", "()V");
            Node ext2 = createNode("com.rabbitmq.Client", "send", "()V");
            Node ext3 = createNode("org.apache.http.HttpClient", "execute", "()V");
            graph.addNode(internal);
            graph.addNode(ext1);
            graph.addNode(ext2);
            graph.addNode(ext3);

            OutputPointConfig config = configWithExclude("org.slf4j.**");
            OutputPointResult result = detector.detectOutputPointsWithResult(
                    graph, Set.of("com.example.Service"), config);

            assertThat(result.finalCount()).isEqualTo(2);
            assertThat(result.excludedCount()).isEqualTo(1);
            assertThat(result.forceIncludedCount()).isZero();
        }

        @Test
        @DisplayName("should behave same as no config when config is empty")
        void should_behave_same_as_no_config_when_config_is_empty() {
            Graph graph = new Graph();
            Node ext = createNode("org.lib.Client", "send", "()V");
            graph.addNode(ext);

            OutputPointResult withEmpty = detector.detectOutputPointsWithResult(
                    graph, Set.of(), new OutputPointConfig());

            assertThat(withEmpty.finalCount()).isEqualTo(1);
            assertThat(withEmpty.excludedCount()).isZero();
            assertThat(withEmpty.forceIncludedCount()).isZero();
            assertThat(ext.isOutputPoint()).isTrue();
            assertThat(ext.getOutputPointType()).isEqualTo(OutputPointDetector.TYPE_EXTERNAL_CALL);
        }

        @Test
        @DisplayName("should behave same as no config when config is null")
        void should_behave_same_as_no_config_when_config_is_null() {
            Graph graph = new Graph();
            Node ext = createNode("org.lib.Client", "send", "()V");
            graph.addNode(ext);

            OutputPointResult withNull = detector.detectOutputPointsWithResult(
                    graph, Set.of(), null);

            assertThat(withNull.finalCount()).isEqualTo(1);
            assertThat(withNull.excludedCount()).isZero();
            assertThat(withNull.forceIncludedCount()).isZero();
        }

        @Test
        @DisplayName("should match glob star single segment")
        void should_match_glob_star_single_segment() {
            Graph graph = new Graph();
            Node directChild = createNode("org.slf4j.Logger", "info", "()V");
            Node deepChild = createNode("org.slf4j.impl.SimpleLogger", "info", "()V");
            graph.addNode(directChild);
            graph.addNode(deepChild);

            // Single * should match "org.slf4j.Logger" label "Logger.info()" but NOT
            // "org.slf4j.impl.SimpleLogger" because * doesn't cross dots
            // We match on ID: "org.slf4j.Logger.info()V" and "org.slf4j.impl.SimpleLogger.info()V"
            // Pattern "org.slf4j.*.*" matches org.slf4j.Logger.info()V but NOT org.slf4j.impl.SimpleLogger.info()V
            OutputPointConfig config = configWithExclude("org.slf4j.*.*");
            detector.detectOutputPointsWithResult(graph, Set.of(), config);

            assertThat(directChild.isOutputPoint()).isFalse(); // excluded
            assertThat(deepChild.isOutputPoint()).isTrue(); // not excluded - deeper package
        }

        @Test
        @DisplayName("should match glob doublestar cross package")
        void should_match_glob_doublestar_cross_package() {
            Graph graph = new Graph();
            Node directChild = createNode("org.slf4j.Logger", "info", "()V");
            Node deepChild = createNode("org.slf4j.impl.SimpleLogger", "info", "()V");
            graph.addNode(directChild);
            graph.addNode(deepChild);

            // Double ** should match both
            OutputPointConfig config = configWithExclude("org.slf4j.**");
            detector.detectOutputPointsWithResult(graph, Set.of(), config);

            assertThat(directChild.isOutputPoint()).isFalse(); // excluded
            assertThat(deepChild.isOutputPoint()).isFalse(); // also excluded (crosses packages)
        }

        @Test
        @DisplayName("should not forceInclude internal nodes")
        void should_not_forceInclude_internal_nodes() {
            Graph graph = new Graph();
            Node internal = createNode("com.example.Service", "process", "()V");
            graph.addNode(internal);

            OutputPointConfig config = configWithForceInclude("com.example.**");
            OutputPointResult result = detector.detectOutputPointsWithResult(
                    graph, Set.of("com.example.Service"), config);

            // internal node should NOT become output point even with forceInclude
            assertThat(internal.isOutputPoint()).isFalse();
            assertThat(result.finalCount()).isZero();
            assertThat(result.forceIncludedCount()).isZero();
        }

        @Test
        @DisplayName("should exclude all output points when pattern matches everything")
        void should_exclude_all_output_points_when_pattern_matches_everything() {
            Graph graph = new Graph();
            Node ext1 = createNode("org.lib.A", "call", "()V");
            Node ext2 = createNode("org.lib.B", "invoke", "()V");
            graph.addNode(ext1);
            graph.addNode(ext2);

            OutputPointConfig config = configWithExclude("**");
            OutputPointResult result = detector.detectOutputPointsWithResult(
                    graph, Set.of(), config);

            assertThat(result.finalCount()).isZero();
            assertThat(result.excludedCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("should handle multiple exclude patterns")
        void should_handle_multiple_exclude_patterns() {
            Graph graph = new Graph();
            Node slf4j = createNode("org.slf4j.Logger", "info", "()V");
            Node logging = createNode("org.apache.logging.log4j.Logger", "info", "()V");
            Node rabbitmq = createNode("com.rabbitmq.Client", "send", "()V");
            graph.addNode(slf4j);
            graph.addNode(logging);
            graph.addNode(rabbitmq);

            OutputPointConfig config = configWithExclude("org.slf4j.**", "org.apache.logging.**");
            OutputPointResult result = detector.detectOutputPointsWithResult(
                    graph, Set.of(), config);

            assertThat(slf4j.isOutputPoint()).isFalse();
            assertThat(logging.isOutputPoint()).isFalse();
            assertThat(rabbitmq.isOutputPoint()).isTrue();
            assertThat(result.finalCount()).isEqualTo(1);
            assertThat(result.excludedCount()).isEqualTo(2);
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
