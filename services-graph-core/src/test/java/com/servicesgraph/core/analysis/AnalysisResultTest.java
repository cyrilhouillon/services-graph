package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AnalysisResult")
class AnalysisResultTest {

    @Nested
    @DisplayName("getSummary")
    class GetSummaryTests {

        @Test
        @DisplayName("should include output point count in summary")
        void should_include_output_point_count_in_summary() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setOutputPointCount(5);

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            assertThat(result.getSummary()).contains("5 output points");
        }

        @Test
        @DisplayName("should show excluded output points in parentheses")
        void should_show_excluded_output_points_in_parentheses() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setOutputPointCount(3);
            graph.getMetadata().setExcludedOutputPointCount(2);

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            assertThat(result.getSummary()).contains("3 output points (2 excluded)");
        }

        @Test
        @DisplayName("should show force-included output points in parentheses")
        void should_show_force_included_output_points_in_parentheses() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setOutputPointCount(4);
            graph.getMetadata().setForceIncludedOutputPointCount(1);

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            assertThat(result.getSummary()).contains("4 output points (1 force-included)");
        }

        @Test
        @DisplayName("should show both excluded and force-included output points")
        void should_show_both_excluded_and_force_included_output_points() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setOutputPointCount(5);
            graph.getMetadata().setExcludedOutputPointCount(3);
            graph.getMetadata().setForceIncludedOutputPointCount(1);

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            assertThat(result.getSummary()).contains("5 output points (3 excluded, 1 force-included)");
        }

        @Test
        @DisplayName("should not show parentheses when no output point config applied")
        void should_not_show_parentheses_when_no_output_point_config_applied() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setOutputPointCount(5);

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            String summary = result.getSummary();
            assertThat(summary).contains("5 output points");
            assertThat(summary).doesNotContain("output points (");
        }

        @Test
        @DisplayName("should show entry point and output point config breakdown together")
        void should_show_entry_point_and_output_point_config_breakdown_together() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setEntryPointCount(10);
            graph.getMetadata().setExcludedEntryPointCount(2);
            graph.getMetadata().setOutputPointCount(8);
            graph.getMetadata().setExcludedOutputPointCount(3);

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            String summary = result.getSummary();
            assertThat(summary).contains("10 entry points (2 excluded)");
            assertThat(summary).contains("8 output points (3 excluded)");
        }

        @Test
        @DisplayName("should include scope info when classes were skipped")
        void should_include_scope_info_when_classes_skipped() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());
            graph.getMetadata().setSkippedByScopeCount(5);

            AnalysisResult result = new AnalysisResult(graph, 1, null, 5);

            assertThat(result.getSummary()).contains("scope: 1 analyzed, 5 skipped");
            assertThat(result.getSkippedByScopeCount()).isEqualTo(5);
        }

        @Test
        @DisplayName("should include source mapping info in summary")
        void should_include_source_mapping_info_in_summary() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .sourceFile("Service.java")
                    .lineNumber(10)
                    .build());
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("stop")
                    .methodDescriptor("()V")
                    .build());

            AnalysisResult result = new AnalysisResult(graph, 1, null, 0, 1);

            assertThat(result.getSummary()).contains("source mapping: 1 of 2 methods with line numbers");
            assertThat(result.getSourceMappedMethodCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should not include scope info when no classes were skipped")
        void should_not_include_scope_info_when_no_classes_skipped() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            assertThat(result.getSummary()).doesNotContain("scope:");
            assertThat(result.getSkippedByScopeCount()).isZero();
        }

        @Test
        @DisplayName("should include Spring DI info when components detected")
        void should_include_spring_di_info_when_components_detected() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());

            AnalysisResult result = new AnalysisResult(graph, 1, null, 0, 1, 3, 5, 2);

            assertThat(result.getSummary()).contains("Spring DI: 3 components, 5 injected fields, 2 resolved calls");
            assertThat(result.getSpringComponentCount()).isEqualTo(3);
            assertThat(result.getInjectedFieldCount()).isEqualTo(5);
            assertThat(result.getResolvedCallCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("should not include Spring DI info when no components detected")
        void should_not_include_spring_di_info_when_no_components() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());

            AnalysisResult result = new AnalysisResult(graph, 1, null);

            assertThat(result.getSummary()).doesNotContain("Spring DI:");
            assertThat(result.getSpringComponentCount()).isZero();
        }

        @Test
        @DisplayName("should build Spring DI stats via builder")
        void should_build_spring_di_stats_via_builder() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Service")
                    .methodName("run")
                    .methodDescriptor("()V")
                    .build());

            AnalysisResult result = AnalysisResult.builder()
                    .graph(graph)
                    .classCount(1)
                    .springComponentCount(2)
                    .injectedFieldCount(4)
                    .resolvedCallCount(3)
                    .build();

            assertThat(result.getSpringComponentCount()).isEqualTo(2);
            assertThat(result.getInjectedFieldCount()).isEqualTo(4);
            assertThat(result.getResolvedCallCount()).isEqualTo(3);
            assertThat(result.getSummary()).contains("Spring DI: 2 components, 4 injected fields, 3 resolved calls");
            // Verify metadata is also updated
            assertThat(graph.getMetadata().getSpringComponentCount()).isEqualTo(2);
            assertThat(graph.getMetadata().getInjectedFieldCount()).isEqualTo(4);
            assertThat(graph.getMetadata().getResolvedCallCount()).isEqualTo(3);
        }
    }
}
