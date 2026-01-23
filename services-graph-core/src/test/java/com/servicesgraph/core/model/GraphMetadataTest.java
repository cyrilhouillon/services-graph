package com.servicesgraph.core.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GraphMetadata")
class GraphMetadataTest {

    @Nested
    @DisplayName("constructor")
    class ConstructorTests {

        @Test
        @DisplayName("should create metadata with default values")
        void should_create_metadata_with_default_values() {
            GraphMetadata metadata = new GraphMetadata();

            assertThat(metadata.getProjectName()).isNull();
            assertThat(metadata.getAnalyzedAt()).isNotNull();
            assertThat(metadata.getNodeCount()).isZero();
            assertThat(metadata.getEdgeCount()).isZero();
            assertThat(metadata.getUseCaseCount()).isZero();
        }

        @Test
        @DisplayName("should create metadata with project name")
        void should_create_metadata_with_project_name() {
            GraphMetadata metadata = new GraphMetadata("my-project");

            assertThat(metadata.getProjectName()).isEqualTo("my-project");
            assertThat(metadata.getAnalyzedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("fromGraph")
    class FromGraphTests {

        @Test
        @DisplayName("should create metadata from graph")
        void should_create_metadata_from_graph() {
            Graph graph = new Graph();
            graph.addNode(Node.builder()
                    .className("com.example.Test")
                    .methodName("method1")
                    .methodDescriptor("()V")
                    .build());
            graph.addNode(Node.builder()
                    .className("com.example.Test")
                    .methodName("method2")
                    .methodDescriptor("()V")
                    .build());
            graph.addEdge(new Edge("e1",
                    "com.example.Test.method1()V",
                    "com.example.Test.method2()V"));
            graph.addUseCase(new UseCase("UC1"));

            GraphMetadata metadata = GraphMetadata.fromGraph("test-project", graph);

            assertThat(metadata.getProjectName()).isEqualTo("test-project");
            assertThat(metadata.getNodeCount()).isEqualTo(2);
            assertThat(metadata.getEdgeCount()).isEqualTo(1);
            assertThat(metadata.getUseCaseCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("setters")
    class SetterTests {

        @Test
        @DisplayName("should set all fields")
        void should_set_all_fields() {
            GraphMetadata metadata = new GraphMetadata();
            Instant timestamp = Instant.parse("2026-01-23T14:30:00Z");

            metadata.setProjectName("updated-project");
            metadata.setAnalyzedAt(timestamp);
            metadata.setNodeCount(42);
            metadata.setEdgeCount(67);
            metadata.setUseCaseCount(5);

            assertThat(metadata.getProjectName()).isEqualTo("updated-project");
            assertThat(metadata.getAnalyzedAt()).isEqualTo(timestamp);
            assertThat(metadata.getNodeCount()).isEqualTo(42);
            assertThat(metadata.getEdgeCount()).isEqualTo(67);
            assertThat(metadata.getUseCaseCount()).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("equals and hashCode")
    class EqualsHashCodeTests {

        @Test
        @DisplayName("should be equal when all fields match")
        void should_be_equal_when_all_fields_match() {
            Instant timestamp = Instant.parse("2026-01-23T14:30:00Z");

            GraphMetadata metadata1 = new GraphMetadata("project");
            metadata1.setAnalyzedAt(timestamp);
            metadata1.setNodeCount(10);
            metadata1.setEdgeCount(20);
            metadata1.setUseCaseCount(3);

            GraphMetadata metadata2 = new GraphMetadata("project");
            metadata2.setAnalyzedAt(timestamp);
            metadata2.setNodeCount(10);
            metadata2.setEdgeCount(20);
            metadata2.setUseCaseCount(3);

            assertThat(metadata1).isEqualTo(metadata2);
            assertThat(metadata1.hashCode()).isEqualTo(metadata2.hashCode());
        }

        @Test
        @DisplayName("should not be equal when project name differs")
        void should_not_be_equal_when_project_name_differs() {
            Instant timestamp = Instant.now();

            GraphMetadata metadata1 = new GraphMetadata("project1");
            metadata1.setAnalyzedAt(timestamp);

            GraphMetadata metadata2 = new GraphMetadata("project2");
            metadata2.setAnalyzedAt(timestamp);

            assertThat(metadata1).isNotEqualTo(metadata2);
        }

        @Test
        @DisplayName("should not be equal when counts differ")
        void should_not_be_equal_when_counts_differ() {
            Instant timestamp = Instant.now();

            GraphMetadata metadata1 = new GraphMetadata("project");
            metadata1.setAnalyzedAt(timestamp);
            metadata1.setNodeCount(10);

            GraphMetadata metadata2 = new GraphMetadata("project");
            metadata2.setAnalyzedAt(timestamp);
            metadata2.setNodeCount(20);

            assertThat(metadata1).isNotEqualTo(metadata2);
        }

        @Test
        @DisplayName("should not be equal to null")
        void should_not_be_equal_to_null() {
            GraphMetadata metadata = new GraphMetadata("project");
            assertThat(metadata).isNotEqualTo(null);
        }

        @Test
        @DisplayName("should not be equal to different type")
        void should_not_be_equal_to_different_type() {
            GraphMetadata metadata = new GraphMetadata("project");
            assertThat(metadata).isNotEqualTo("project");
        }
    }

    @Nested
    @DisplayName("toString")
    class ToStringTests {

        @Test
        @DisplayName("should include all fields")
        void should_include_all_fields() {
            GraphMetadata metadata = new GraphMetadata("my-project");
            metadata.setNodeCount(42);
            metadata.setEdgeCount(67);
            metadata.setUseCaseCount(5);

            String toString = metadata.toString();

            assertThat(toString).contains("my-project");
            assertThat(toString).contains("42");
            assertThat(toString).contains("67");
            assertThat(toString).contains("5");
        }
    }
}
