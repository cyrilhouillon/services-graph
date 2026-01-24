package com.servicesgraph.cli.commands;

import com.servicesgraph.cli.ServerStartupListener;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for the serve command.
 *
 * <p>These tests verify that the web server starts correctly and serves
 * both the API endpoints and static files.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ServeCommandIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void should_serve_static_index_html_when_root_accessed() {
        // When
        ResponseEntity<String> response = restTemplate.getForEntity(
            "http://localhost:" + port + "/",
            String.class
        );

        // Then - Vue app served from static resources
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("<div id=\"app\">");
        assertThat(response.getBody()).containsIgnoringCase("<!doctype html>");
    }

    @Test
    void should_return_404_for_graph_endpoint_when_no_graph_loaded() {
        // When - Graph file doesn't exist in test context, expect 404
        ResponseEntity<String> response = restTemplate.getForEntity(
            "http://localhost:" + port + "/api/graph",
            String.class
        );

        // Then - 404 because no graph loaded (expected behavior per AC #3)
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // Spring Boot returns standard error format with status 404
        assertThat(response.getBody()).contains("404");
    }

    @Test
    void should_return_404_for_usecases_endpoint_when_no_graph_loaded() {
        // When - Graph file doesn't exist in test context, expect 404
        ResponseEntity<String> response = restTemplate.getForEntity(
            "http://localhost:" + port + "/api/usecases",
            String.class
        );

        // Then - 404 because no graph loaded (expected behavior per AC #3)
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        // Spring Boot returns standard error format with status 404
        assertThat(response.getBody()).contains("404");
    }

    @Test
    void should_serve_swagger_ui_when_accessed() {
        // When
        ResponseEntity<String> response = restTemplate.getForEntity(
            "http://localhost:" + port + "/swagger-ui/index.html",
            String.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void should_serve_openapi_docs_when_accessed() {
        // When
        ResponseEntity<String> response = restTemplate.getForEntity(
            "http://localhost:" + port + "/api-docs",
            String.class
        );

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("openapi");
    }

    @Test
    void should_have_server_startup_listener_registered() {
        // Verify that ServerStartupListener is registered in context
        // This ensures the "Server running at..." message will be displayed
        assertThat(applicationContext.getBean(ServerStartupListener.class)).isNotNull();
    }

    @Test
    void should_have_serve_command_registered() {
        // Verify that ServeCommand is available in Spring context
        ServeCommand serveCommand = applicationContext.getBean(ServeCommand.class);
        assertThat(serveCommand).isNotNull();
    }

    @Test
    void should_use_port_assigned_by_spring_boot() {
        // The port should be a valid port number (RANDOM_PORT assigns a free port)
        assertThat(port).isGreaterThan(0);
        assertThat(port).isLessThanOrEqualTo(65535);

        // Verify server is actually listening on this port
        ResponseEntity<String> response = restTemplate.getForEntity(
            "http://localhost:" + port + "/api-docs",
            String.class
        );
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
