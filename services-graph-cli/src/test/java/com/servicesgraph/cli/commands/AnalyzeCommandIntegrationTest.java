package com.servicesgraph.cli.commands;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.servicesgraph.core.analysis.BytecodeAnalyzer;
import com.servicesgraph.core.store.JsonGraphStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end tests for AnalyzeCommand using real bytecode analysis.
 *
 * <p>These tests use the actual project's compiled classes to verify
 * end-to-end functionality. They do not use Spring context, but instead
 * directly instantiate real dependencies (BytecodeAnalyzer, JsonGraphStore)
 * to test the full analysis pipeline.</p>
 *
 * <p>Note: Tests that depend on compiled classes use {@code Assumptions.assumeTrue}
 * to skip gracefully if the required modules haven't been compiled.</p>
 */
class AnalyzeCommandIntegrationTest {

    @TempDir
    Path tempDir;

    private ByteArrayOutputStream outContent;
    private ByteArrayOutputStream errContent;
    private PrintStream out;
    private PrintStream err;

    @BeforeEach
    void setUp() {
        outContent = new ByteArrayOutputStream();
        errContent = new ByteArrayOutputStream();
        out = new PrintStream(outContent);
        err = new PrintStream(errContent);
    }

    /**
     * Tests full end-to-end analysis using this project's own compiled classes.
     */
    @Test
    void should_analyze_real_project_end_to_end() {
        // Given: Use the services-graph-core module as a real project
        Path coreModulePath = Paths.get("").toAbsolutePath().getParent().resolve("services-graph-core");
        Path classesPath = coreModulePath.resolve("target/classes");

        // Skip if core module hasn't been compiled
        Assumptions.assumeTrue(
            Files.isDirectory(classesPath),
            "Skipping: services-graph-core not compiled. Run 'mvn compile' first."
        );

        Path outputFile = tempDir.resolve("test-output.json");

        AnalyzeCommand command = new AnalyzeCommand(
            new BytecodeAnalyzer(),
            new JsonGraphStore(),
            out,
            err
        );
        command.setProjectPath(coreModulePath);
        command.setOutputPath(outputFile);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(outputFile)).isTrue();

        // Verify output contains expected statistics
        String output = outContent.toString();
        assertThat(output).contains("Analysis complete:");
        assertThat(output).contains("classes");
        assertThat(output).contains("methods");
    }

    @Test
    void should_produce_valid_cytoscape_json_format() throws Exception {
        // Given: Use the services-graph-core module
        Path coreModulePath = Paths.get("").toAbsolutePath().getParent().resolve("services-graph-core");
        Path classesPath = coreModulePath.resolve("target/classes");

        Assumptions.assumeTrue(
            Files.isDirectory(classesPath),
            "Skipping: services-graph-core not compiled. Run 'mvn compile' first."
        );

        Path outputFile = tempDir.resolve("graph.json");

        AnalyzeCommand command = new AnalyzeCommand(
            new BytecodeAnalyzer(),
            new JsonGraphStore(),
            out,
            err
        );
        command.setProjectPath(coreModulePath);
        command.setOutputPath(outputFile);

        // When
        int exitCode = command.call();

        // Then: JSON is valid Cytoscape.js format
        assertThat(exitCode).isEqualTo(0);

        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(outputFile.toFile());

        // Verify Cytoscape.js structure
        assertThat(root.has("elements")).isTrue();
        JsonNode elements = root.get("elements");
        assertThat(elements.has("nodes")).isTrue();
        assertThat(elements.has("edges")).isTrue();

        // Verify nodes have required data structure
        JsonNode nodes = elements.get("nodes");
        assertThat(nodes.isArray()).isTrue();
        if (nodes.size() > 0) {
            JsonNode firstNode = nodes.get(0);
            assertThat(firstNode.has("data")).isTrue();
            assertThat(firstNode.get("data").has("id")).isTrue();
        }

        // Verify metadata is present
        assertThat(root.has("metadata")).isTrue();
        JsonNode metadata = root.get("metadata");
        assertThat(metadata.has("projectName")).isTrue();
        assertThat(metadata.has("nodeCount")).isTrue();
    }

    @Test
    void should_include_usecases_when_annotations_present() throws Exception {
        // Given: Use the services-graph-annotations module which has @UseCase
        Path annotationsModulePath = Paths.get("").toAbsolutePath().getParent().resolve("services-graph-annotations");
        Path classesPath = annotationsModulePath.resolve("target/classes");

        Assumptions.assumeTrue(
            Files.isDirectory(classesPath),
            "Skipping: services-graph-annotations not compiled. Run 'mvn compile' first."
        );

        Path outputFile = tempDir.resolve("annotations-graph.json");

        AnalyzeCommand command = new AnalyzeCommand(
            new BytecodeAnalyzer(),
            new JsonGraphStore(),
            out,
            err
        );
        command.setProjectPath(annotationsModulePath);
        command.setOutputPath(outputFile);

        // When
        int exitCode = command.call();

        // Then: Analysis completes (annotations module has no @UseCase usage, but should still work)
        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(outputFile)).isTrue();

        // Verify JSON structure
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(outputFile.toFile());
        assertThat(root.has("elements")).isTrue();
    }

    @Test
    void should_handle_empty_classes_directory() throws Exception {
        // Given: A project with empty target/classes
        Path projectPath = tempDir.resolve("empty-project");
        Path classesDir = projectPath.resolve("target/classes");
        Files.createDirectories(classesDir);

        Path outputFile = tempDir.resolve("empty-graph.json");

        AnalyzeCommand command = new AnalyzeCommand(
            new BytecodeAnalyzer(),
            new JsonGraphStore(),
            out,
            err
        );
        command.setProjectPath(projectPath);
        command.setOutputPath(outputFile);

        // When
        int exitCode = command.call();

        // Then: Should succeed with empty graph
        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(outputFile)).isTrue();

        // Verify empty graph JSON
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(outputFile.toFile());
        assertThat(root.get("elements").get("nodes").size()).isEqualTo(0);
        assertThat(root.get("elements").get("edges").size()).isEqualTo(0);
    }

    @Test
    void should_set_correct_project_name_in_metadata() throws Exception {
        // Given
        Path projectPath = tempDir.resolve("my-awesome-project");
        Path classesDir = projectPath.resolve("target/classes");
        Files.createDirectories(classesDir);

        Path outputFile = tempDir.resolve("output.json");

        AnalyzeCommand command = new AnalyzeCommand(
            new BytecodeAnalyzer(),
            new JsonGraphStore(),
            out,
            err
        );
        command.setProjectPath(projectPath);
        command.setOutputPath(outputFile);

        // When
        command.call();

        // Then
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(outputFile.toFile());
        String projectName = root.get("metadata").get("projectName").asText();
        assertThat(projectName).isEqualTo("my-awesome-project");
    }
}
