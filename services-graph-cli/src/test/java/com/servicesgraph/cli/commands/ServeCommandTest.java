package com.servicesgraph.cli.commands;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link ServeCommand}.
 */
class ServeCommandTest {

    private ByteArrayOutputStream outputStream;
    private ByteArrayOutputStream errorStream;
    private PrintStream out;
    private PrintStream err;
    private ServeCommand command;

    @BeforeEach
    void setUp() {
        outputStream = new ByteArrayOutputStream();
        errorStream = new ByteArrayOutputStream();
        out = new PrintStream(outputStream);
        err = new PrintStream(errorStream);
        command = new ServeCommand(out, err);

        // Clear any leftover system properties from previous tests
        System.clearProperty("services-graph.graph-file");
        System.clearProperty("server.port");
    }

    @AfterEach
    void tearDown() {
        // Clean up system properties to avoid test pollution
        System.clearProperty("services-graph.graph-file");
        System.clearProperty("server.port");
    }

    @Test
    void should_print_starting_message_when_serve_called() {
        // Given
        command.setPort(8080);

        // When
        Integer result = command.call();

        // Then
        String output = outputStream.toString();
        assertThat(output).contains("Starting services-graph server...");
        // Note: "Server running at..." is now printed by ServerStartupListener
        // when server is actually ready, not by ServeCommand
        assertThat(result).isEqualTo(0);
    }

    @Test
    void should_return_success_when_custom_port_provided() {
        // Given
        command.setPort(3000);

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(0);
        // Port configuration is handled by ServicesGraphApplication.configureServerPort()
    }

    @Test
    void should_return_success_when_default_port_used() {
        // Given - default port via constructor

        // When
        Integer result = command.call();

        // Then
        String output = outputStream.toString();
        assertThat(output).contains("Starting services-graph server...");
        assertThat(result).isEqualTo(0);
    }

    @Test
    void should_set_graph_file_property_when_option_provided() {
        // Given
        command.setGraphFile("custom-graph.json");

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(0);
        assertThat(System.getProperty("services-graph.graph-file")).isEqualTo("custom-graph.json");
    }

    @Test
    void should_not_set_graph_file_property_when_no_option_provided() {
        // Given - no graph file option

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(0);
        // Property should not be set if option not provided
        assertThat(System.getProperty("services-graph.graph-file")).isNull();
    }

    @Test
    void should_return_error_when_port_below_minimum() {
        // Given
        command.setPort(0);

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(1);
        String error = errorStream.toString();
        assertThat(error).contains("Error: Port must be between 1 and 65535");
        assertThat(error).contains("got: 0");
    }

    @Test
    void should_return_error_when_port_negative() {
        // Given
        command.setPort(-1);

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(1);
        String error = errorStream.toString();
        assertThat(error).contains("Error: Port must be between 1 and 65535");
    }

    @Test
    void should_return_error_when_port_above_maximum() {
        // Given
        command.setPort(65536);

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(1);
        String error = errorStream.toString();
        assertThat(error).contains("Error: Port must be between 1 and 65535");
        assertThat(error).contains("got: 65536");
    }

    @Test
    void should_accept_minimum_valid_port() {
        // Given
        command.setPort(1);

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(0);
    }

    @Test
    void should_accept_maximum_valid_port() {
        // Given
        command.setPort(65535);

        // When
        Integer result = command.call();

        // Then
        assertThat(result).isEqualTo(0);
    }
}
