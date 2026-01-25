package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// Note: These tests set metadata counts (entryPointCount, excludedEntryPointCount,
// forceIncludedEntryPointCount) directly on the graph before calling builder.build().
// build() calls graph.updateMetadataCounts() which recalculates nodeCount/edgeCount/etc.
// but does NOT reset excluded/forceIncluded counts. If updateMetadataCounts() is ever
// changed to reset those fields, these tests will need to be updated.
@DisplayName("AnalysisResult summary")
class AnalysisResultSummaryTest {

    @Test
    @DisplayName("should include exclude count in summary when entry points excluded")
    void should_include_exclude_count_in_summary_when_entry_points_excluded() {
        Graph graph = new Graph();
        Node node = Node.builder()
                .className("com.example.Service")
                .methodName("run")
                .methodDescriptor("()V")
                .build();
        graph.addNode(node);
        graph.getMetadata().setEntryPointCount(3);
        graph.getMetadata().setExcludedEntryPointCount(2);

        AnalysisResult result = AnalysisResult.builder()
                .graph(graph)
                .classCount(5)
                .build();

        assertThat(result.getSummary()).contains("3 entry points (2 excluded)");
    }

    @Test
    @DisplayName("should include force-included count in summary when entry points forced")
    void should_include_force_included_count_in_summary_when_entry_points_forced() {
        Graph graph = new Graph();
        Node node = Node.builder()
                .className("com.example.Service")
                .methodName("run")
                .methodDescriptor("()V")
                .build();
        graph.addNode(node);
        graph.getMetadata().setEntryPointCount(5);
        graph.getMetadata().setForceIncludedEntryPointCount(3);

        AnalysisResult result = AnalysisResult.builder()
                .graph(graph)
                .classCount(5)
                .build();

        assertThat(result.getSummary()).contains("5 entry points (3 force-included)");
    }

    @Test
    @DisplayName("should include both counts in summary when both exclude and force-include")
    void should_include_both_counts_in_summary_when_both() {
        Graph graph = new Graph();
        Node node = Node.builder()
                .className("com.example.Service")
                .methodName("run")
                .methodDescriptor("()V")
                .build();
        graph.addNode(node);
        graph.getMetadata().setEntryPointCount(4);
        graph.getMetadata().setExcludedEntryPointCount(2);
        graph.getMetadata().setForceIncludedEntryPointCount(1);

        AnalysisResult result = AnalysisResult.builder()
                .graph(graph)
                .classCount(5)
                .build();

        assertThat(result.getSummary()).contains("4 entry points (2 excluded, 1 force-included)");
    }

    @Test
    @DisplayName("should not include breakdown in summary when no config patterns used")
    void should_not_include_breakdown_in_summary_when_no_config_patterns() {
        Graph graph = new Graph();
        Node node = Node.builder()
                .className("com.example.Service")
                .methodName("run")
                .methodDescriptor("()V")
                .build();
        graph.addNode(node);
        graph.getMetadata().setEntryPointCount(3);

        AnalysisResult result = AnalysisResult.builder()
                .graph(graph)
                .classCount(5)
                .build();

        String summary = result.getSummary();
        assertThat(summary).contains("3 entry points");
        assertThat(summary).doesNotContain("excluded");
        assertThat(summary).doesNotContain("force-included");
    }
}
