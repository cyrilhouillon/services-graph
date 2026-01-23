package com.servicesgraph.core.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("UseCase")
class UseCaseTest {

    @Nested
    @DisplayName("constructor")
    class ConstructorTests {

        @Test
        @DisplayName("should create use case with id only")
        void should_create_use_case_with_id_only() {
            UseCase useCase = new UseCase("OrderCreation");

            assertThat(useCase.getId()).isEqualTo("OrderCreation");
            assertThat(useCase.getName()).isEqualTo("OrderCreation"); // defaults to id
            assertThat(useCase.getEntryPointId()).isNull();
            assertThat(useCase.getNodeIds()).isEmpty();
        }

        @Test
        @DisplayName("should create use case with id and name")
        void should_create_use_case_with_id_and_name() {
            UseCase useCase = new UseCase("OrderCreation", "Order Creation");

            assertThat(useCase.getId()).isEqualTo("OrderCreation");
            assertThat(useCase.getName()).isEqualTo("Order Creation");
        }

        @Test
        @DisplayName("should default name to id when name is null")
        void should_default_name_to_id_when_name_is_null() {
            UseCase useCase = new UseCase("OrderCreation", null);

            assertThat(useCase.getName()).isEqualTo("OrderCreation");
        }

        @Test
        @DisplayName("should throw when id is null")
        void should_throw_when_id_is_null() {
            assertThatThrownBy(() -> new UseCase(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("id must not be null");
        }

        @Test
        @DisplayName("should throw when id is null with name constructor")
        void should_throw_when_id_is_null_with_name_constructor() {
            assertThatThrownBy(() -> new UseCase(null, "Some Name"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("id must not be null");
        }
    }

    @Nested
    @DisplayName("nodeIds operations")
    class NodeIdsTests {

        @Test
        @DisplayName("should add node id")
        void should_add_node_id() {
            UseCase useCase = new UseCase("UC1");

            useCase.addNodeId("node-1");

            assertThat(useCase.getNodeIds()).containsExactly("node-1");
            assertThat(useCase.getNodeCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should add multiple node ids")
        void should_add_multiple_node_ids() {
            UseCase useCase = new UseCase("UC1");

            useCase.addNodeId("node-1");
            useCase.addNodeId("node-2");
            useCase.addNodeId("node-3");

            assertThat(useCase.getNodeIds()).containsExactlyInAnyOrder("node-1", "node-2", "node-3");
            assertThat(useCase.getNodeCount()).isEqualTo(3);
        }

        @Test
        @DisplayName("should ignore null node id")
        void should_ignore_null_node_id() {
            UseCase useCase = new UseCase("UC1");

            useCase.addNodeId(null);

            assertThat(useCase.getNodeIds()).isEmpty();
        }

        @Test
        @DisplayName("should not add duplicate node ids")
        void should_not_add_duplicate_node_ids() {
            UseCase useCase = new UseCase("UC1");

            useCase.addNodeId("node-1");
            useCase.addNodeId("node-1");

            assertThat(useCase.getNodeIds()).containsExactly("node-1");
            assertThat(useCase.getNodeCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("should remove node id")
        void should_remove_node_id() {
            UseCase useCase = new UseCase("UC1");
            useCase.addNodeId("node-1");
            useCase.addNodeId("node-2");

            boolean removed = useCase.removeNodeId("node-1");

            assertThat(removed).isTrue();
            assertThat(useCase.getNodeIds()).containsExactly("node-2");
        }

        @Test
        @DisplayName("should return false when removing non-existent node id")
        void should_return_false_when_removing_non_existent() {
            UseCase useCase = new UseCase("UC1");

            boolean removed = useCase.removeNodeId("non-existent");

            assertThat(removed).isFalse();
        }

        @Test
        @DisplayName("should check if contains node")
        void should_check_if_contains_node() {
            UseCase useCase = new UseCase("UC1");
            useCase.addNodeId("node-1");

            assertThat(useCase.containsNode("node-1")).isTrue();
            assertThat(useCase.containsNode("node-2")).isFalse();
        }

        @Test
        @DisplayName("should return unmodifiable node ids set")
        void should_return_unmodifiable_node_ids_set() {
            UseCase useCase = new UseCase("UC1");
            useCase.addNodeId("node-1");

            assertThatThrownBy(() -> useCase.getNodeIds().add("node-2"))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("setters")
    class SetterTests {

        @Test
        @DisplayName("should set name")
        void should_set_name() {
            UseCase useCase = new UseCase("UC1");

            useCase.setName("New Name");

            assertThat(useCase.getName()).isEqualTo("New Name");
        }

        @Test
        @DisplayName("should default name to id when setting null")
        void should_default_name_to_id_when_setting_null() {
            UseCase useCase = new UseCase("UC1", "Original Name");

            useCase.setName(null);

            assertThat(useCase.getName()).isEqualTo("UC1");
        }

        @Test
        @DisplayName("should set entry point id")
        void should_set_entry_point_id() {
            UseCase useCase = new UseCase("UC1");

            useCase.setEntryPointId("com.example.Controller.handle()V");

            assertThat(useCase.getEntryPointId()).isEqualTo("com.example.Controller.handle()V");
        }
    }

    @Nested
    @DisplayName("equals and hashCode")
    class EqualsHashCodeTests {

        @Test
        @DisplayName("should be equal when ids are equal")
        void should_be_equal_when_ids_are_equal() {
            UseCase useCase1 = new UseCase("UC1", "Name 1");
            UseCase useCase2 = new UseCase("UC1", "Name 2");

            assertThat(useCase1).isEqualTo(useCase2);
            assertThat(useCase1.hashCode()).isEqualTo(useCase2.hashCode());
        }

        @Test
        @DisplayName("should not be equal when ids differ")
        void should_not_be_equal_when_ids_differ() {
            UseCase useCase1 = new UseCase("UC1");
            UseCase useCase2 = new UseCase("UC2");

            assertThat(useCase1).isNotEqualTo(useCase2);
        }

        @Test
        @DisplayName("should not be equal to null")
        void should_not_be_equal_to_null() {
            UseCase useCase = new UseCase("UC1");
            assertThat(useCase).isNotEqualTo(null);
        }

        @Test
        @DisplayName("should not be equal to different type")
        void should_not_be_equal_to_different_type() {
            UseCase useCase = new UseCase("UC1");
            assertThat(useCase).isNotEqualTo("UC1");
        }
    }

    @Nested
    @DisplayName("toString")
    class ToStringTests {

        @Test
        @DisplayName("should include id, name and node count")
        void should_include_id_name_and_node_count() {
            UseCase useCase = new UseCase("OrderCreation", "Order Creation");
            useCase.addNodeId("node-1");
            useCase.addNodeId("node-2");

            String toString = useCase.toString();

            assertThat(toString).contains("OrderCreation");
            assertThat(toString).contains("Order Creation");
            assertThat(toString).contains("2"); // nodeCount
        }
    }
}
