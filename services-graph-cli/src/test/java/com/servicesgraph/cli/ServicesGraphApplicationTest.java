package com.servicesgraph.cli;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ServicesGraphApplication}.
 */
class ServicesGraphApplicationTest {

    @BeforeEach
    void setUp() {
        // Clear system properties before each test
        System.clearProperty("server.port");
    }

    @AfterEach
    void tearDown() {
        // Clean up system properties after each test
        System.clearProperty("server.port");
    }

    // ==================== isServeCommand tests ====================

    @Test
    void should_detect_serve_command_when_serve_in_args() {
        // Given
        String[] args = {"serve"};

        // When
        boolean result = ServicesGraphApplication.isServeCommand(args);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void should_detect_serve_command_when_serve_with_options() {
        // Given
        String[] args = {"serve", "--port", "3000"};

        // When
        boolean result = ServicesGraphApplication.isServeCommand(args);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void should_not_detect_serve_command_when_analyze_in_args() {
        // Given
        String[] args = {"analyze", "--project", "/path"};

        // When
        boolean result = ServicesGraphApplication.isServeCommand(args);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    void should_not_detect_serve_command_when_help_in_args() {
        // Given
        String[] args = {"--help"};

        // When
        boolean result = ServicesGraphApplication.isServeCommand(args);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    void should_not_detect_serve_command_when_empty_args() {
        // Given
        String[] args = {};

        // When
        boolean result = ServicesGraphApplication.isServeCommand(args);

        // Then
        assertThat(result).isFalse();
    }

    @ParameterizedTest
    @MethodSource("provideServeCommandArgs")
    void should_correctly_detect_serve_command(String[] args, boolean expected) {
        assertThat(ServicesGraphApplication.isServeCommand(args)).isEqualTo(expected);
    }

    static Stream<Arguments> provideServeCommandArgs() {
        return Stream.of(
            Arguments.of(new String[]{"serve"}, true),
            Arguments.of(new String[]{"serve", "-p", "8080"}, true),
            Arguments.of(new String[]{"serve", "--port=3000"}, true),
            Arguments.of(new String[]{"serve", "--graph-file", "test.json"}, true),
            Arguments.of(new String[]{"analyze"}, false),
            Arguments.of(new String[]{"analyze", "--project", "."}, false),
            Arguments.of(new String[]{"--help"}, false),
            Arguments.of(new String[]{"--version"}, false),
            Arguments.of(new String[]{}, false)
        );
    }

    // ==================== configureServerPort tests ====================

    @Test
    void should_set_port_when_long_option_with_equals() {
        // Given
        String[] args = {"serve", "--port=3000"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isEqualTo("3000");
    }

    @Test
    void should_set_port_when_long_option_with_space() {
        // Given
        String[] args = {"serve", "--port", "4000"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isEqualTo("4000");
    }

    @Test
    void should_set_port_when_short_option_with_equals() {
        // Given
        String[] args = {"serve", "-p=5000"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isEqualTo("5000");
    }

    @Test
    void should_set_port_when_short_option_with_space() {
        // Given
        String[] args = {"serve", "-p", "6000"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isEqualTo("6000");
    }

    @Test
    void should_not_set_port_when_no_port_option() {
        // Given
        String[] args = {"serve"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isNull();
    }

    @Test
    void should_not_set_port_when_port_option_without_value() {
        // Given - --port at end without value
        String[] args = {"serve", "--port"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then - should not crash, just not set anything
        assertThat(System.getProperty("server.port")).isNull();
    }

    @Test
    void should_handle_port_with_other_options() {
        // Given
        String[] args = {"serve", "--graph-file", "test.json", "-p", "7000"};

        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isEqualTo("7000");
    }

    @ParameterizedTest
    @MethodSource("providePortConfigArgs")
    void should_correctly_configure_port(String[] args, String expectedPort) {
        // When
        ServicesGraphApplication.configureServerPort(args);

        // Then
        assertThat(System.getProperty("server.port")).isEqualTo(expectedPort);
    }

    static Stream<Arguments> providePortConfigArgs() {
        return Stream.of(
            Arguments.of(new String[]{"serve", "--port=3000"}, "3000"),
            Arguments.of(new String[]{"serve", "--port", "4000"}, "4000"),
            Arguments.of(new String[]{"serve", "-p=5000"}, "5000"),
            Arguments.of(new String[]{"serve", "-p", "6000"}, "6000"),
            Arguments.of(new String[]{"serve"}, null),
            Arguments.of(new String[]{"serve", "--graph-file", "x.json"}, null),
            Arguments.of(new String[]{"serve", "-p", "8080", "--graph-file", "x.json"}, "8080")
        );
    }
}
