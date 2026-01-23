package com.servicesgraph.core.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Edge")
class EdgeTest {

    @Nested
    @DisplayName("constructor")
    class ConstructorTests {

        @Test
        @DisplayName("should create edge with required fields")
        void should_create_edge_with_required_fields() {
            Edge edge = new Edge("e1", "source-node", "target-node");

            assertThat(edge.getId()).isEqualTo("e1");
            assertThat(edge.getSource()).isEqualTo("source-node");
            assertThat(edge.getTarget()).isEqualTo("target-node");
        }

        @Test
        @DisplayName("should throw when id is null")
        void should_throw_when_id_is_null() {
            assertThatThrownBy(() -> new Edge(null, "source", "target"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("id must not be null");
        }

        @Test
        @DisplayName("should throw when source is null")
        void should_throw_when_source_is_null() {
            assertThatThrownBy(() -> new Edge("e1", null, "target"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("source must not be null");
        }

        @Test
        @DisplayName("should throw when target is null")
        void should_throw_when_target_is_null() {
            assertThatThrownBy(() -> new Edge("e1", "source", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("target must not be null");
        }
    }

    @Nested
    @DisplayName("createId")
    class CreateIdTests {

        @Test
        @DisplayName("should create deterministic id from source and target")
        void should_create_deterministic_id_from_source_and_target() {
            String id1 = Edge.createId("source-node", "target-node");
            String id2 = Edge.createId("source-node", "target-node");

            assertThat(id1).isEqualTo(id2);
            assertThat(id1).isEqualTo("source-node->target-node");
        }

        @Test
        @DisplayName("should create collision-free ids for similar pairs")
        void should_create_collision_free_ids_for_similar_pairs() {
            // These would collide with hash-based approaches
            String id1 = Edge.createId("a", "b");
            String id2 = Edge.createId("ab", "");
            String id3 = Edge.createId("", "ab");

            assertThat(id1).isNotEqualTo(id2);
            assertThat(id1).isNotEqualTo(id3);
            assertThat(id2).isNotEqualTo(id3);
        }

        @Test
        @DisplayName("should create different ids for different source-target pairs")
        void should_create_different_ids_for_different_pairs() {
            String id1 = Edge.createId("source-a", "target-a");
            String id2 = Edge.createId("source-b", "target-b");

            assertThat(id1).isNotEqualTo(id2);
        }

        @Test
        @DisplayName("should throw when source is null")
        void should_throw_when_source_is_null() {
            assertThatThrownBy(() -> Edge.createId(null, "target"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("source must not be null");
        }

        @Test
        @DisplayName("should throw when target is null")
        void should_throw_when_target_is_null() {
            assertThatThrownBy(() -> Edge.createId("source", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("target must not be null");
        }
    }

    @Nested
    @DisplayName("equals and hashCode")
    class EqualsHashCodeTests {

        @Test
        @DisplayName("should be equal when ids are equal")
        void should_be_equal_when_ids_are_equal() {
            Edge edge1 = new Edge("same-id", "source1", "target1");
            Edge edge2 = new Edge("same-id", "source2", "target2");

            assertThat(edge1).isEqualTo(edge2);
            assertThat(edge1.hashCode()).isEqualTo(edge2.hashCode());
        }

        @Test
        @DisplayName("should not be equal when ids differ")
        void should_not_be_equal_when_ids_differ() {
            Edge edge1 = new Edge("id-1", "source", "target");
            Edge edge2 = new Edge("id-2", "source", "target");

            assertThat(edge1).isNotEqualTo(edge2);
        }

        @Test
        @DisplayName("should not be equal to null")
        void should_not_be_equal_to_null() {
            Edge edge = new Edge("e1", "source", "target");
            assertThat(edge).isNotEqualTo(null);
        }

        @Test
        @DisplayName("should not be equal to different type")
        void should_not_be_equal_to_different_type() {
            Edge edge = new Edge("e1", "source", "target");
            assertThat(edge).isNotEqualTo("e1");
        }
    }

    @Nested
    @DisplayName("optional fields")
    class OptionalFieldsTests {

        @Test
        @DisplayName("should have null label and callType by default")
        void should_have_null_optional_fields_by_default() {
            Edge edge = new Edge("e1", "source", "target");

            assertThat(edge.getLabel()).isNull();
            assertThat(edge.getCallType()).isNull();
        }

        @Test
        @DisplayName("should set label")
        void should_set_label() {
            Edge edge = new Edge("e1", "source", "target");
            edge.setLabel("calls");

            assertThat(edge.getLabel()).isEqualTo("calls");
        }

        @Test
        @DisplayName("should set callType")
        void should_set_call_type() {
            Edge edge = new Edge("e1", "source", "target");
            edge.setCallType("INVOKE_VIRTUAL");

            assertThat(edge.getCallType()).isEqualTo("INVOKE_VIRTUAL");
        }
    }

    @Nested
    @DisplayName("builder")
    class BuilderTests {

        @Test
        @DisplayName("should build edge with all fields")
        void should_build_edge_with_all_fields() {
            Edge edge = Edge.builder()
                    .id("custom-id")
                    .source("source-node")
                    .target("target-node")
                    .label("calls")
                    .callType("INVOKE_STATIC")
                    .build();

            assertThat(edge.getId()).isEqualTo("custom-id");
            assertThat(edge.getSource()).isEqualTo("source-node");
            assertThat(edge.getTarget()).isEqualTo("target-node");
            assertThat(edge.getLabel()).isEqualTo("calls");
            assertThat(edge.getCallType()).isEqualTo("INVOKE_STATIC");
        }

        @Test
        @DisplayName("should generate id when not provided")
        void should_generate_id_when_not_provided() {
            Edge edge = Edge.builder()
                    .source("source-node")
                    .target("target-node")
                    .build();

            assertThat(edge.getId()).isNotNull();
            assertThat(edge.getId()).isEqualTo("source-node->target-node");
        }
    }

    @Nested
    @DisplayName("toString")
    class ToStringTests {

        @Test
        @DisplayName("should include id, source and target")
        void should_include_id_source_and_target() {
            Edge edge = new Edge("e1", "source-node", "target-node");

            String toString = edge.toString();

            assertThat(toString).contains("e1");
            assertThat(toString).contains("source-node");
            assertThat(toString).contains("target-node");
        }
    }
}
