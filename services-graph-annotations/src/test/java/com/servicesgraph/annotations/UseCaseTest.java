package com.servicesgraph.annotations;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link UseCase} and {@link UseCases} annotations.
 */
class UseCaseTest {

    // Test helper methods - annotated for reflection-based testing
    @UseCase("TestUseCase")
    public void singleAnnotatedMethod() {}

    @UseCase("UseCase1")
    @UseCase("UseCase2")
    public void multipleAnnotatedMethod() {}

    @UseCase("")
    public void emptyValueMethod() {}

    @Test
    @DisplayName("should retain annotation at runtime")
    void should_retain_annotation_at_runtime() throws Exception {
        Method method = getClass().getMethod("singleAnnotatedMethod");
        UseCase annotation = method.getAnnotation(UseCase.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("TestUseCase");
    }

    @Test
    @DisplayName("should support multiple annotations via @Repeatable")
    void should_support_multiple_annotations() throws Exception {
        Method method = getClass().getMethod("multipleAnnotatedMethod");
        UseCase[] annotations = method.getAnnotationsByType(UseCase.class);

        assertThat(annotations).hasSize(2);
        assertThat(annotations[0].value()).isEqualTo("UseCase1");
        assertThat(annotations[1].value()).isEqualTo("UseCase2");
    }

    @UseCase("ClassLevel")
    static class AnnotatedClass {
        public void someMethod() {}
    }

    @Test
    @DisplayName("should work on class level")
    void should_work_on_class_level() {
        UseCase annotation = AnnotatedClass.class.getAnnotation(UseCase.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("ClassLevel");
    }

    @Test
    @DisplayName("should have UseCases container annotation when using multiple @UseCase")
    void should_have_usecases_container_annotation() throws Exception {
        Method method = getClass().getMethod("multipleAnnotatedMethod");
        UseCases container = method.getAnnotation(UseCases.class);

        assertThat(container).isNotNull();
        assertThat(container.value()).hasSize(2);
    }

    @Test
    @DisplayName("should handle empty use case value")
    void should_handle_empty_use_case_value() throws Exception {
        Method method = getClass().getMethod("emptyValueMethod");
        UseCase annotation = method.getAnnotation(UseCase.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEmpty();
    }

    @Test
    @DisplayName("should be visible in bytecode (RuntimeVisibleAnnotations)")
    void should_be_visible_in_bytecode() throws IOException {
        // Read the compiled class file as raw bytes
        String classResourcePath = "/" + UseCase.class.getName().replace('.', '/') + ".class";
        try (InputStream classStream = getClass().getResourceAsStream(classResourcePath)) {
            assertThat(classStream)
                .as("UseCase.class should be loadable as resource")
                .isNotNull();

            byte[] classBytes = classStream.readAllBytes();
            String classContent = new String(classBytes);

            // Verify RuntimeVisibleAnnotations marker and RUNTIME retention are in bytecode
            // The string "RUNTIME" appears in the constant pool for RetentionPolicy.RUNTIME
            assertThat(classContent)
                .as("Bytecode should contain RUNTIME retention indicator")
                .contains("RUNTIME");

            // Verify the annotation targets METHOD and TYPE are present
            assertThat(classContent)
                .as("Bytecode should contain METHOD target")
                .contains("METHOD");
            assertThat(classContent)
                .as("Bytecode should contain TYPE target")
                .contains("TYPE");
        }
    }
}
