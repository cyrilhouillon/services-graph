package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ClassAnalyzer}.
 *
 * <p>Tests verify that the ClassAnalyzer correctly parses bytecode using ASM
 * and extracts method nodes and call edges.</p>
 */
class ClassAnalyzerTest {

    private ClassAnalyzer classAnalyzer;

    @BeforeEach
    void setUp() {
        classAnalyzer = new ClassAnalyzer();
    }

    @Nested
    @DisplayName("Method Node Extraction")
    class MethodNodeExtraction {

        @Test
        void should_extract_class_name_when_analyzing_class() throws IOException {
            // Given - load a real class bytecode (use test class, not JDK class)
            byte[] bytecode = loadClassBytecode(SimpleTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            assertThat(result.getClassName()).isEqualTo(
                    "com.servicesgraph.core.analysis.ClassAnalyzerTest$SimpleTestClass"
            );
        }

        @Test
        void should_create_node_for_each_method_when_analyzing_class() throws IOException {
            // Given - analyze a simple class with known methods
            byte[] bytecode = loadClassBytecode(SimpleTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - should have nodes for constructor and methods
            List<Node> nodes = result.getNodes();
            assertThat(nodes).isNotEmpty();

            // Verify constructor exists
            assertThat(nodes).anyMatch(n -> n.getMethodName().equals("<init>"));

            // Verify our test method exists
            assertThat(nodes).anyMatch(n -> n.getMethodName().equals("testMethod"));
        }

        @Test
        void should_set_method_type_to_method_by_default() throws IOException {
            // Given
            byte[] bytecode = loadClassBytecode(SimpleTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            List<Node> nodes = result.getNodes();
            assertThat(nodes).allMatch(n -> n.getType() == NodeType.METHOD);
        }

        @Test
        void should_create_correct_node_id_format_when_analyzing_method() throws IOException {
            // Given
            byte[] bytecode = loadClassBytecode(SimpleTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - Node ID should follow format: className.methodName(descriptor)
            List<Node> nodes = result.getNodes();
            Node testMethodNode = nodes.stream()
                    .filter(n -> n.getMethodName().equals("testMethod"))
                    .findFirst()
                    .orElseThrow();

            String expectedId = Node.createId(
                    "com.servicesgraph.core.analysis.ClassAnalyzerTest$SimpleTestClass",
                    "testMethod",
                    "()V"
            );
            assertThat(testMethodNode.getId()).isEqualTo(expectedId);
        }

        @Test
        void should_include_method_descriptor_when_analyzing_method() throws IOException {
            // Given
            byte[] bytecode = loadClassBytecode(SimpleTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            Node testMethodNode = result.getNodes().stream()
                    .filter(n -> n.getMethodName().equals("testMethod"))
                    .findFirst()
                    .orElseThrow();

            assertThat(testMethodNode.getMethodDescriptor()).isEqualTo("()V");
        }

        @Test
        void should_differentiate_overloaded_methods_by_descriptor() throws IOException {
            // Given - class with overloaded methods
            byte[] bytecode = loadClassBytecode(OverloadedMethodsClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - should have both overloaded methods as separate nodes
            List<Node> processMethods = result.getNodes().stream()
                    .filter(n -> n.getMethodName().equals("process"))
                    .toList();

            assertThat(processMethods).hasSize(2);
            assertThat(processMethods)
                    .extracting(Node::getMethodDescriptor)
                    .containsExactlyInAnyOrder("(Ljava/lang/String;)V", "(I)V");
        }
    }

    @Nested
    @DisplayName("Method Call Extraction")
    class MethodCallExtraction {

        @Test
        void should_extract_invoke_virtual_calls_when_analyzing_method() throws IOException {
            // Given - class that calls instance methods
            byte[] bytecode = loadClassBytecode(CallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            List<Edge> edges = result.getEdges();
            assertThat(edges).anyMatch(e ->
                e.getTarget().contains("println") &&
                "INVOKEVIRTUAL".equals(e.getCallType())
            );
        }

        @Test
        void should_extract_invoke_static_calls_when_analyzing_method() throws IOException {
            // Given - class that calls static methods
            byte[] bytecode = loadClassBytecode(StaticCallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            List<Edge> edges = result.getEdges();
            assertThat(edges).anyMatch(e ->
                e.getTarget().contains("valueOf") &&
                "INVOKESTATIC".equals(e.getCallType())
            );
        }

        @Test
        void should_extract_invoke_special_for_constructor_calls() throws IOException {
            // Given - class that creates new objects
            byte[] bytecode = loadClassBytecode(ConstructorCallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            List<Edge> edges = result.getEdges();
            assertThat(edges).anyMatch(e ->
                e.getTarget().contains("<init>") &&
                "INVOKESPECIAL".equals(e.getCallType())
            );
        }

        @Test
        void should_extract_invoke_interface_calls_when_analyzing_method() throws IOException {
            // Given - class that calls interface methods
            byte[] bytecode = loadClassBytecode(InterfaceCallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then
            List<Edge> edges = result.getEdges();
            assertThat(edges).anyMatch(e ->
                e.getTarget().contains("size") &&
                "INVOKEINTERFACE".equals(e.getCallType())
            );
        }

        @Test
        void should_set_correct_source_node_id_for_edge() throws IOException {
            // Given
            byte[] bytecode = loadClassBytecode(CallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - all edges should have source from this class
            List<Edge> edges = result.getEdges();
            assertThat(edges).allMatch(e ->
                e.getSource().startsWith("com.servicesgraph.core.analysis.ClassAnalyzerTest$CallerClass")
            );
        }

        @Test
        void should_convert_internal_class_names_to_canonical_format() throws IOException {
            // Given - bytecode uses internal format (com/example/Foo)
            byte[] bytecode = loadClassBytecode(CallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - class name should be in canonical format (com.example.Foo)
            assertThat(result.getClassName()).doesNotContain("/");
            assertThat(result.getNodes()).allMatch(n -> !n.getClassName().contains("/"));
        }

        @Test
        void should_extract_invoke_dynamic_for_lambda_expressions() throws IOException {
            // Given - class that uses lambda expressions
            byte[] bytecode = loadClassBytecode(LambdaCallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - should have INVOKEDYNAMIC edge for the lambda target method
            List<Edge> edges = result.getEdges();
            assertThat(edges).anyMatch(e ->
                "INVOKEDYNAMIC".equals(e.getCallType())
            );
        }

        @Test
        void should_extract_invoke_dynamic_for_method_references() throws IOException {
            // Given - class that uses method references
            byte[] bytecode = loadClassBytecode(MethodReferenceCallerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - should have INVOKEDYNAMIC edge for the method reference
            List<Edge> edges = result.getEdges();
            assertThat(edges).anyMatch(e ->
                "INVOKEDYNAMIC".equals(e.getCallType()) &&
                e.getTarget().contains("toUpperCase")
            );
        }
    }

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        void should_handle_abstract_methods_without_body() throws IOException {
            // Given - abstract class
            byte[] bytecode = loadClassBytecode(AbstractTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - abstract method should be a node but have no outgoing edges
            assertThat(result.getNodes()).anyMatch(n -> n.getMethodName().equals("abstractMethod"));
        }

        @Test
        void should_handle_static_initializer_clinit() throws IOException {
            // Given - class with static initializer
            byte[] bytecode = loadClassBytecode(StaticInitializerClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - should include <clinit> method
            assertThat(result.getNodes()).anyMatch(n -> n.getMethodName().equals("<clinit>"));
        }

        @Test
        void should_handle_constructor_init() throws IOException {
            // Given
            byte[] bytecode = loadClassBytecode(SimpleTestClass.class);

            // When
            ClassAnalyzer.Result result = classAnalyzer.analyze(bytecode);

            // Then - should include <init> method
            assertThat(result.getNodes()).anyMatch(n -> n.getMethodName().equals("<init>"));
        }
    }

    // ==================== Helper Methods ====================

    private byte[] loadClassBytecode(Class<?> clazz) throws IOException {
        String resourcePath = clazz.getName().replace('.', '/') + ".class";
        try (InputStream is = clazz.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Could not find class resource: " + resourcePath);
            }
            return is.readAllBytes();
        }
    }

    // ==================== Test Classes ====================

    /**
     * Simple test class with a basic method.
     */
    static class SimpleTestClass {
        public void testMethod() {
            // Empty method
        }
    }

    /**
     * Test class with overloaded methods.
     */
    static class OverloadedMethodsClass {
        public void process(String value) {
            // Overload 1
        }

        public void process(int value) {
            // Overload 2
        }
    }

    /**
     * Test class that makes instance method calls.
     */
    static class CallerClass {
        public void callMethod() {
            System.out.println("Hello");
        }
    }

    /**
     * Test class that makes static method calls.
     */
    static class StaticCallerClass {
        public void callStatic() {
            String result = String.valueOf(42);
        }
    }

    /**
     * Test class that creates new objects (constructor calls).
     */
    static class ConstructorCallerClass {
        public void createObject() {
            StringBuilder sb = new StringBuilder();
        }
    }

    /**
     * Test class that calls interface methods.
     */
    static class InterfaceCallerClass {
        public void callInterface() {
            java.util.List<String> list = new java.util.ArrayList<>();
            int size = list.size();
        }
    }

    /**
     * Abstract test class.
     */
    static abstract class AbstractTestClass {
        public abstract void abstractMethod();

        public void concreteMethod() {
            // Has body
        }
    }

    /**
     * Test class with static initializer.
     */
    static class StaticInitializerClass {
        private static final String VALUE;

        static {
            VALUE = "initialized";
        }

        public void method() {
            // Regular method
        }
    }

    /**
     * Test class that uses lambda expressions.
     */
    static class LambdaCallerClass {
        public void processWithLambda() {
            java.util.List<String> list = java.util.Arrays.asList("a", "b", "c");
            list.forEach(s -> processItem(s));
        }

        private void processItem(String item) {
            // Target method called via lambda
        }
    }

    /**
     * Test class that uses method references.
     */
    static class MethodReferenceCallerClass {
        public void processWithMethodReference() {
            java.util.List<String> list = java.util.Arrays.asList("a", "b", "c");
            list.stream().map(String::toUpperCase).toList();
        }
    }
}
