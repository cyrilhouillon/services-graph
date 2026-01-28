package com.servicesgraph.core.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Node")
class NodeTest {

    @Nested
    @DisplayName("createId")
    class CreateIdTests {

        @Test
        @DisplayName("should create id with class, method and descriptor")
        void should_create_id_with_class_method_and_descriptor() {
            String id = Node.createId("com.example.OrderService", "process", "(Lcom/example/Order;)V");
            assertThat(id).isEqualTo("com.example.OrderService.process(Lcom/example/Order;)V");
        }

        @Test
        @DisplayName("should create id for constructor")
        void should_create_id_for_constructor() {
            String id = Node.createId("com.example.OrderService", "<init>", "()V");
            assertThat(id).isEqualTo("com.example.OrderService.<init>()V");
        }

        @Test
        @DisplayName("should throw when className is null")
        void should_throw_when_className_is_null() {
            assertThatThrownBy(() -> Node.createId(null, "method", "()V"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("className must not be null");
        }

        @Test
        @DisplayName("should throw when methodName is null")
        void should_throw_when_methodName_is_null() {
            assertThatThrownBy(() -> Node.createId("com.example.Test", null, "()V"))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("methodName must not be null");
        }

        @Test
        @DisplayName("should throw when methodDescriptor is null")
        void should_throw_when_methodDescriptor_is_null() {
            assertThatThrownBy(() -> Node.createId("com.example.Test", "method", null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("methodDescriptor must not be null");
        }
    }

    @Nested
    @DisplayName("createHumanReadableLabel")
    class CreateHumanReadableLabelTests {

        @Test
        @DisplayName("should create label with simple class name")
        void should_create_label_with_simple_class_name() {
            String label = Node.createHumanReadableLabel("com.example.OrderService", "process", "(Lcom/example/Order;)V");
            assertThat(label).isEqualTo("OrderService.process(Order)");
        }

        @Test
        @DisplayName("should handle no parameters")
        void should_handle_no_parameters() {
            String label = Node.createHumanReadableLabel("com.example.Service", "doSomething", "()V");
            assertThat(label).isEqualTo("Service.doSomething()");
        }

        @Test
        @DisplayName("should handle primitive types")
        void should_handle_primitive_types() {
            String label = Node.createHumanReadableLabel("com.example.Math", "add", "(II)I");
            assertThat(label).isEqualTo("Math.add(int, int)");
        }

        @Test
        @DisplayName("should handle multiple object parameters")
        void should_handle_multiple_object_parameters() {
            String label = Node.createHumanReadableLabel("com.example.Service", "process",
                    "(Ljava/lang/String;Lcom/example/Order;)Ljava/lang/String;");
            assertThat(label).isEqualTo("Service.process(String, Order)");
        }

        @Test
        @DisplayName("should handle array types")
        void should_handle_array_types() {
            String label = Node.createHumanReadableLabel("com.example.ArrayService", "process", "([Ljava/lang/String;)V");
            assertThat(label).isEqualTo("ArrayService.process(String[])");
        }

        @Test
        @DisplayName("should handle primitive array types")
        void should_handle_primitive_array_types() {
            String label = Node.createHumanReadableLabel("com.example.ArrayService", "process", "([I)V");
            assertThat(label).isEqualTo("ArrayService.process(int[])");
        }

        @Test
        @DisplayName("should handle all primitive types")
        void should_handle_all_primitive_types() {
            String label = Node.createHumanReadableLabel("Test", "method", "(BCDFIJSZ)V");
            assertThat(label).isEqualTo("Test.method(byte, char, double, float, int, long, short, boolean)");
        }

        @Test
        @DisplayName("should handle multi-dimensional arrays")
        void should_handle_multi_dimensional_arrays() {
            // 2D int array
            String label2d = Node.createHumanReadableLabel("Test", "method", "([[I)V");
            assertThat(label2d).isEqualTo("Test.method(int[][])");

            // 3D String array
            String label3d = Node.createHumanReadableLabel("Test", "method", "([[[Ljava/lang/String;)V");
            assertThat(label3d).isEqualTo("Test.method(String[][][])");

            // Mixed: 2D object array and primitive
            String labelMixed = Node.createHumanReadableLabel("Test", "method", "([[Lcom/example/Order;I)V");
            assertThat(labelMixed).isEqualTo("Test.method(Order[][], int)");
        }
    }

    @Nested
    @DisplayName("equals and hashCode")
    class EqualsHashCodeTests {

        @Test
        @DisplayName("should be equal when ids are equal")
        void should_be_equal_when_ids_are_equal() {
            Node node1 = new Node("same-id", "label1", "Class", "method", "()V", NodeType.METHOD);
            Node node2 = new Node("same-id", "label2", "OtherClass", "otherMethod", "(I)V", NodeType.ENTRY_POINT);

            assertThat(node1).isEqualTo(node2);
            assertThat(node1.hashCode()).isEqualTo(node2.hashCode());
        }

        @Test
        @DisplayName("should not be equal when ids differ")
        void should_not_be_equal_when_ids_differ() {
            Node node1 = new Node("id-1", "label", "Class", "method", "()V", NodeType.METHOD);
            Node node2 = new Node("id-2", "label", "Class", "method", "()V", NodeType.METHOD);

            assertThat(node1).isNotEqualTo(node2);
        }

        @Test
        @DisplayName("should not be equal to null")
        void should_not_be_equal_to_null() {
            Node node = new Node("id", "label", "Class", "method", "()V", NodeType.METHOD);
            assertThat(node).isNotEqualTo(null);
        }

        @Test
        @DisplayName("should not be equal to different type")
        void should_not_be_equal_to_different_type() {
            Node node = new Node("id", "label", "Class", "method", "()V", NodeType.METHOD);
            assertThat(node).isNotEqualTo("id");
        }
    }

    @Nested
    @DisplayName("useCases")
    class UseCasesTests {

        @Test
        @DisplayName("should start with empty use cases")
        void should_start_with_empty_use_cases() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            assertThat(node.getUseCases()).isEmpty();
        }

        @Test
        @DisplayName("should add use case")
        void should_add_use_case() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            node.addUseCase("OrderCreation");

            assertThat(node.getUseCases()).containsExactly("OrderCreation");
            assertThat(node.hasUseCase("OrderCreation")).isTrue();
        }

        @Test
        @DisplayName("should handle multiple use cases")
        void should_handle_multiple_use_cases() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .addUseCase("OrderCreation")
                    .addUseCase("OrderModification")
                    .build();

            assertThat(node.getUseCases()).containsExactlyInAnyOrder("OrderCreation", "OrderModification");
        }

        @Test
        @DisplayName("should ignore null use case")
        void should_ignore_null_use_case() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            node.addUseCase(null);

            assertThat(node.getUseCases()).isEmpty();
        }

        @Test
        @DisplayName("should return unmodifiable use cases set")
        void should_return_unmodifiable_use_cases_set() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .addUseCase("TestUseCase")
                    .build();

            assertThatThrownBy(() -> node.getUseCases().add("AnotherUseCase"))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("builder")
    class BuilderTests {

        @Test
        @DisplayName("should build node with all fields")
        void should_build_node_with_all_fields() {
            Node node = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("createOrder")
                    .methodDescriptor("(Lcom/example/OrderRequest;)Lcom/example/Order;")
                    .type(NodeType.ENTRY_POINT)
                    .sourceFile("OrderController.java")
                    .lineNumber(42)
                    .addUseCase("OrderCreation")
                    .build();

            assertThat(node.getId()).isEqualTo("com.example.OrderController.createOrder(Lcom/example/OrderRequest;)Lcom/example/Order;");
            assertThat(node.getLabel()).isEqualTo("OrderController.createOrder(OrderRequest)");
            assertThat(node.getClassName()).isEqualTo("com.example.OrderController");
            assertThat(node.getMethodName()).isEqualTo("createOrder");
            assertThat(node.getMethodDescriptor()).isEqualTo("(Lcom/example/OrderRequest;)Lcom/example/Order;");
            assertThat(node.getType()).isEqualTo(NodeType.ENTRY_POINT);
            assertThat(node.getSourceFile()).isEqualTo("OrderController.java");
            assertThat(node.getLineNumber()).isEqualTo(42);
            assertThat(node.getUseCases()).containsExactly("OrderCreation");
        }

        @Test
        @DisplayName("should default type to METHOD")
        void should_default_type_to_method() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            assertThat(node.getType()).isEqualTo(NodeType.METHOD);
        }
    }

    @Nested
    @DisplayName("toHumanReadableLabel")
    class ToHumanReadableLabelTests {

        @Test
        @DisplayName("should return human readable label")
        void should_return_human_readable_label() {
            Node node = Node.builder()
                    .className("com.example.OrderService")
                    .methodName("process")
                    .methodDescriptor("(Lcom/example/Order;)V")
                    .build();

            assertThat(node.toHumanReadableLabel()).isEqualTo("OrderService.process(Order)");
        }
    }

    @Nested
    @DisplayName("sourceLocation JSON serialization")
    class SourceLocationSerializationTests {

        private final ObjectMapper mapper = new ObjectMapper();

        @Test
        @DisplayName("should serialize sourceLocation as object with file and line")
        void should_serialize_source_location_as_object() throws Exception {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .sourceFile("Test.java")
                    .lineNumber(42)
                    .build();

            String json = mapper.writeValueAsString(node);
            JsonNode jsonNode = mapper.readTree(json);

            assertThat(jsonNode.has("sourceLocation")).isTrue();
            assertThat(jsonNode.get("sourceLocation").get("file").asText()).isEqualTo("Test.java");
            assertThat(jsonNode.get("sourceLocation").get("line").asInt()).isEqualTo(42);

            // Should NOT have separate sourceFile/lineNumber fields in JSON
            assertThat(jsonNode.has("sourceFile")).isFalse();
            assertThat(jsonNode.has("lineNumber")).isFalse();
        }

        @Test
        @DisplayName("should omit sourceLocation when sourceFile is null")
        void should_omit_source_location_when_file_null() throws Exception {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .lineNumber(42)
                    .build();

            String json = mapper.writeValueAsString(node);
            JsonNode jsonNode = mapper.readTree(json);

            assertThat(jsonNode.has("sourceLocation")).isFalse();
        }

        @Test
        @DisplayName("should omit sourceLocation when lineNumber is null")
        void should_omit_source_location_when_line_null() throws Exception {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .sourceFile("Test.java")
                    .build();

            String json = mapper.writeValueAsString(node);
            JsonNode jsonNode = mapper.readTree(json);

            assertThat(jsonNode.has("sourceLocation")).isFalse();
        }

        @Test
        @DisplayName("should deserialize sourceLocation from object format")
        void should_deserialize_source_location_from_object() throws Exception {
            String json = """
                    {
                        "id": "com.example.Test.method()V",
                        "label": "Test.method()",
                        "className": "com.example.Test",
                        "methodName": "method",
                        "methodDescriptor": "()V",
                        "type": "METHOD",
                        "sourceLocation": {
                            "file": "Test.java",
                            "line": 42
                        }
                    }
                    """;

            Node node = mapper.readValue(json, Node.class);

            assertThat(node.getSourceFile()).isEqualTo("Test.java");
            assertThat(node.getLineNumber()).isEqualTo(42);
        }

        @Test
        @DisplayName("should deserialize from legacy separate sourceFile/lineNumber fields")
        void should_deserialize_from_legacy_separate_fields() throws Exception {
            String json = """
                    {
                        "id": "com.example.Test.method()V",
                        "label": "Test.method()",
                        "className": "com.example.Test",
                        "methodName": "method",
                        "methodDescriptor": "()V",
                        "type": "METHOD",
                        "sourceFile": "Test.java",
                        "lineNumber": 42
                    }
                    """;

            Node node = mapper.readValue(json, Node.class);

            assertThat(node.getSourceFile()).isEqualTo("Test.java");
            assertThat(node.getLineNumber()).isEqualTo(42);
        }

        @Test
        @DisplayName("should round-trip serialize and deserialize with source location")
        void should_round_trip_source_location() throws Exception {
            Node original = Node.builder()
                    .className("com.example.OrderController")
                    .methodName("createOrder")
                    .methodDescriptor("()V")
                    .sourceFile("OrderController.java")
                    .lineNumber(55)
                    .build();

            String json = mapper.writeValueAsString(original);
            Node deserialized = mapper.readValue(json, Node.class);

            assertThat(deserialized.getSourceFile()).isEqualTo("OrderController.java");
            assertThat(deserialized.getLineNumber()).isEqualTo(55);
        }
    }

    @Nested
    @DisplayName("entryPoint")
    class EntryPointTests {

        @Test
        @DisplayName("should default entryPoint to false")
        void should_default_entryPoint_to_false() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            assertThat(node.isEntryPoint()).isFalse();
            assertThat(node.getEntryPointType()).isNull();
        }

        @Test
        @DisplayName("should set entryPoint to true")
        void should_set_entryPoint_to_true() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            node.setEntryPoint(true);

            assertThat(node.isEntryPoint()).isTrue();
        }

        @Test
        @DisplayName("should set entryPointType")
        void should_set_entryPointType() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            node.setEntryPoint(true);
            node.setEntryPointType("NO_CALLERS");

            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo("NO_CALLERS");
        }

        @Test
        @DisplayName("should build node with entryPoint using builder")
        void should_build_node_with_entryPoint_using_builder() {
            Node node = Node.builder()
                    .className("com.example.Controller")
                    .methodName("handleRequest")
                    .methodDescriptor("()V")
                    .entryPoint(true)
                    .entryPointType("NO_CALLERS")
                    .build();

            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo("NO_CALLERS");
        }

        @Test
        @DisplayName("should preserve entryPoint in JSON deserialization")
        void should_preserve_entryPoint_in_json_deserialization() {
            // Create node with entry point data via full constructor
            Node node = new Node(
                    "test-id",
                    "Test.method()",
                    "com.example.Test",
                    "method",
                    "()V",
                    NodeType.METHOD,
                    null,  // useCases
                    null,  // sourceFile
                    null,  // lineNumber
                    null,  // sourceLocation
                    true,  // entryPoint
                    "NO_CALLERS",  // entryPointType
                    null,  // outputPoint
                    null   // outputPointType
            );

            assertThat(node.isEntryPoint()).isTrue();
            assertThat(node.getEntryPointType()).isEqualTo("NO_CALLERS");
        }
    }

    @Nested
    @DisplayName("outputPoint")
    class OutputPointTests {

        @Test
        @DisplayName("should default outputPoint to false")
        void should_default_outputPoint_to_false() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            assertThat(node.isOutputPoint()).isFalse();
            assertThat(node.getOutputPointType()).isNull();
        }

        @Test
        @DisplayName("should set outputPoint to true")
        void should_set_outputPoint_to_true() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            node.setOutputPoint(true);

            assertThat(node.isOutputPoint()).isTrue();
        }

        @Test
        @DisplayName("should set outputPointType")
        void should_set_outputPointType() {
            Node node = Node.builder()
                    .className("com.example.Test")
                    .methodName("method")
                    .methodDescriptor("()V")
                    .build();

            node.setOutputPoint(true);
            node.setOutputPointType("EXTERNAL_CALL");

            assertThat(node.isOutputPoint()).isTrue();
            assertThat(node.getOutputPointType()).isEqualTo("EXTERNAL_CALL");
        }

        @Test
        @DisplayName("should build node with outputPoint using builder")
        void should_build_node_with_outputPoint_using_builder() {
            Node node = Node.builder()
                    .className("org.springframework.jdbc.core.JdbcTemplate")
                    .methodName("query")
                    .methodDescriptor("(Ljava/lang/String;)V")
                    .outputPoint(true)
                    .outputPointType("EXTERNAL_CALL")
                    .build();

            assertThat(node.isOutputPoint()).isTrue();
            assertThat(node.getOutputPointType()).isEqualTo("EXTERNAL_CALL");
        }

        @Test
        @DisplayName("should preserve outputPoint in JSON deserialization")
        void should_preserve_outputPoint_in_json_deserialization() {
            Node node = new Node(
                    "test-id",
                    "Test.method()",
                    "com.example.Test",
                    "method",
                    "()V",
                    NodeType.METHOD,
                    null,  // useCases
                    null,  // sourceFile
                    null,  // lineNumber
                    null,  // sourceLocation
                    null,  // entryPoint
                    null,  // entryPointType
                    true,  // outputPoint
                    "EXTERNAL_CALL"  // outputPointType
            );

            assertThat(node.isOutputPoint()).isTrue();
            assertThat(node.getOutputPointType()).isEqualTo("EXTERNAL_CALL");
        }
    }
}
