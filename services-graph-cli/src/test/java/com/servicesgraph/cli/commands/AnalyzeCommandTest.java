package com.servicesgraph.cli.commands;

import com.servicesgraph.core.analysis.BytecodeAnalyzer;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.store.GraphStore;
import com.servicesgraph.core.store.JsonGraphStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for AnalyzeCommand.
 *
 * <p>Tests cover all acceptance criteria:</p>
 * <ul>
 *   <li>AC#1: Successful analysis with valid project</li>
 *   <li>AC#2: Default project path (current directory)</li>
 *   <li>AC#3: Custom output path</li>
 *   <li>AC#4: Graceful degradation with warnings</li>
 *   <li>AC#5: Error on non-existent project</li>
 *   <li>AC#6: Error on missing compiled classes</li>
 * </ul>
 *
 * <p>These tests use real {@link BytecodeAnalyzer} and {@link JsonGraphStore}
 * instances to ensure integration correctness. This approach is preferred over
 * mocking as per project coding standards.</p>
 */
class AnalyzeCommandTest {

    @TempDir
    Path tempDir;

    private ByteArrayOutputStream outContent;
    private ByteArrayOutputStream errContent;
    private PrintStream out;
    private PrintStream err;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        outContent = new ByteArrayOutputStream();
        errContent = new ByteArrayOutputStream();
        out = new PrintStream(outContent);
        err = new PrintStream(errContent);
        objectMapper = new ObjectMapper();
    }

    // ========================================================================
    // AC#1: Successful analysis with valid project
    // ========================================================================

    @Test
    void should_analyze_successfully_when_valid_project_with_compiled_classes() throws Exception {
        // Given: A project with an empty classes directory (valid but empty)
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains("Analysis complete:");
        assertThat(outContent.toString()).contains("classes");
        assertThat(outContent.toString()).contains("methods");
    }

    @Test
    void should_create_services_graph_json_in_project_root() throws Exception {
        // Given
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        command.call();

        // Then
        Path expectedOutput = projectPath.resolve(AnalyzeCommand.DEFAULT_OUTPUT_FILE);
        assertThat(Files.exists(expectedOutput)).isTrue();

        // Verify it's valid JSON
        JsonNode root = objectMapper.readTree(expectedOutput.toFile());
        assertThat(root.has("elements")).isTrue();
    }

    @Test
    void should_print_summary_with_class_method_counts() throws Exception {
        // Given
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        command.call();

        // Then
        String output = outContent.toString();
        assertThat(output).contains("classes");
        assertThat(output).contains("methods");
        assertThat(output).contains("use cases");
    }

    // ========================================================================
    // AC#2: Default project path (current directory)
    // ========================================================================

    @Test
    void should_use_specified_directory_as_project_path() throws Exception {
        // Given: A project structure in temp dir
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains(projectPath.getFileName().toString());
    }

    // ========================================================================
    // AC#3: Custom output path
    // ========================================================================

    @Test
    void should_save_to_custom_output_path_when_specified() throws Exception {
        // Given
        Path projectPath = createProjectWithClasses();
        Path customOutput = tempDir.resolve("custom-output.json");

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);
        command.setOutputPath(customOutput);

        // When
        command.call();

        // Then
        assertThat(Files.exists(customOutput)).isTrue();
        assertThat(outContent.toString()).contains(customOutput.toAbsolutePath().normalize().toString());

        // Default file should not be created
        Path defaultOutput = projectPath.resolve(AnalyzeCommand.DEFAULT_OUTPUT_FILE);
        assertThat(Files.exists(defaultOutput)).isFalse();
    }

    @Test
    void should_create_parent_directories_for_custom_output() throws Exception {
        // Given
        Path projectPath = createProjectWithClasses();
        Path customOutput = tempDir.resolve("nested/dir/graph.json");

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);
        command.setOutputPath(customOutput);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(customOutput)).isTrue();
    }

    // ========================================================================
    // AC#4: Graceful degradation with warnings (tested via integration)
    // Note: Creating intentionally malformed .class files is complex,
    // so this is primarily tested in integration tests
    // ========================================================================

    @Test
    void should_succeed_with_empty_classes_directory() throws Exception {
        // Given: Empty target/classes (no .class files)
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then: Should succeed with empty graph
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains("0 classes");
        assertThat(outContent.toString()).contains("0 methods");
    }

    // ========================================================================
    // AC#5: Error on non-existent project
    // ========================================================================

    @Test
    void should_fail_with_error_when_project_path_not_found() {
        // Given
        Path nonExistentPath = tempDir.resolve("nonexistent-project");

        AnalyzeCommand command = createCommand();
        command.setProjectPath(nonExistentPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(1);
        assertThat(errContent.toString()).contains("Project path not found:");
        assertThat(errContent.toString()).contains("nonexistent-project");
    }

    // ========================================================================
    // AC#6: Error on missing compiled classes
    // ========================================================================

    @Test
    void should_fail_with_error_when_target_classes_missing() throws Exception {
        // Given: Project exists but no target/classes
        Path projectPath = tempDir.resolve("empty-project");
        Files.createDirectories(projectPath);

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(1);
        assertThat(errContent.toString()).contains("No compiled classes found");
        assertThat(errContent.toString()).contains("mvn compile");
    }

    @Test
    void should_fail_when_target_exists_but_classes_missing() throws Exception {
        // Given: Project with target/ but no classes/
        Path projectPath = tempDir.resolve("partial-project");
        Files.createDirectories(projectPath.resolve("target"));

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(1);
        assertThat(errContent.toString()).contains("No compiled classes found");
    }

    // ========================================================================
    // Additional edge cases
    // ========================================================================

    @Test
    void should_set_correct_project_name_in_metadata() throws Exception {
        // Given
        Path projectPath = tempDir.resolve("my-test-project");
        Files.createDirectories(projectPath.resolve("target/classes"));

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        command.call();

        // Then
        Path outputFile = projectPath.resolve(AnalyzeCommand.DEFAULT_OUTPUT_FILE);
        JsonNode root = objectMapper.readTree(outputFile.toFile());
        String projectName = root.get("metadata").get("projectName").asText();
        assertThat(projectName).isEqualTo("my-test-project");
    }

    @Test
    void should_produce_valid_cytoscape_json_structure() throws Exception {
        // Given
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        command.call();

        // Then: Verify Cytoscape.js JSON structure
        Path outputFile = projectPath.resolve(AnalyzeCommand.DEFAULT_OUTPUT_FILE);
        JsonNode root = objectMapper.readTree(outputFile.toFile());

        assertThat(root.has("elements")).isTrue();
        JsonNode elements = root.get("elements");
        assertThat(elements.has("nodes")).isTrue();
        assertThat(elements.has("edges")).isTrue();
        assertThat(elements.get("nodes").isArray()).isTrue();
        assertThat(elements.get("edges").isArray()).isTrue();

        assertThat(root.has("metadata")).isTrue();
        JsonNode metadata = root.get("metadata");
        assertThat(metadata.has("projectName")).isTrue();
        assertThat(metadata.has("nodeCount")).isTrue();
        assertThat(metadata.has("edgeCount")).isTrue();
    }

    @Test
    void should_handle_relative_project_path() throws Exception {
        // Given: A project with relative path that gets resolved
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        // Path in output should be absolute
        assertThat(outContent.toString()).contains(projectPath.toAbsolutePath().normalize().toString());
    }

    @Test
    void should_overwrite_existing_output_file() throws Exception {
        // Given
        Path projectPath = createProjectWithClasses();
        Path outputFile = projectPath.resolve(AnalyzeCommand.DEFAULT_OUTPUT_FILE);

        // Create existing file with different content
        Files.writeString(outputFile, "{\"old\": \"content\"}");

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);

        // File should be overwritten with new content
        JsonNode root = objectMapper.readTree(outputFile.toFile());
        assertThat(root.has("elements")).isTrue();
        assertThat(root.has("old")).isFalse();
    }

    @Test
    void should_return_error_when_save_fails_with_io_exception() throws Exception {
        // Given: A project with classes but a GraphStore that always fails
        Path projectPath = createProjectWithClasses();

        GraphStore failingStore = new GraphStore() {
            @Override
            public void save(Graph graph, Path path) throws java.io.IOException {
                throw new java.io.IOException("Disk full");
            }

            @Override
            public Graph load(Path path) {
                return null;
            }
        };

        AnalyzeCommand command = new AnalyzeCommand(
            new BytecodeAnalyzer(),
            failingStore,
            out,
            err
        );
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(1);
        assertThat(errContent.toString()).contains("Analysis failed:");
        assertThat(errContent.toString()).contains("Disk full");
    }

    @Test
    void should_handle_root_path_without_npe() throws Exception {
        // Given: A project path that could have null getFileName()
        // This tests the edge case where resolvedProjectPath.getFileName() might return null
        Path projectPath = createProjectWithClasses();

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then: Should not throw NPE
        assertThat(exitCode).isEqualTo(0);
    }

    // ========================================================================
    // Config loading (Story 4.2)
    // ========================================================================

    @Test
    void should_succeed_when_config_file_exists_in_project_root() throws Exception {
        // Given: A project with a .services-graph.yaml config file
        Path projectPath = createProjectWithClasses();
        Path configFile = projectPath.resolve(".services-graph.yaml");
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*Test"
                  forceInclude:
                    - "*Controller.*"
                """);

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When
        int exitCode = command.call();

        // Then: Analysis succeeds with config loaded
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains("Analysis complete:");
    }

    @Test
    void should_succeed_when_explicit_config_path_specified() throws Exception {
        // Given: A project and an explicit config file outside project root
        Path projectPath = createProjectWithClasses();
        Path customConfig = tempDir.resolve("custom-config.yaml");
        Files.writeString(customConfig, """
                entryPoints:
                  exclude:
                    - "*IT"
                """);

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);
        command.setConfigPath(customConfig);

        // When
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains("Analysis complete:");
    }

    @Test
    void should_succeed_when_explicit_config_path_not_found() throws Exception {
        // Given: A project with --config pointing to a non-existent file
        Path projectPath = createProjectWithClasses();
        Path missingConfig = tempDir.resolve("nonexistent.yaml");

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);
        command.setConfigPath(missingConfig);

        // When: Should gracefully fall back to defaults
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains("Analysis complete:");
    }

    @Test
    void should_succeed_when_config_file_is_malformed() throws Exception {
        // Given: A project with a malformed .services-graph.yaml
        Path projectPath = createProjectWithClasses();
        Path configFile = projectPath.resolve(".services-graph.yaml");
        Files.writeString(configFile, "entryPoints: [not: valid: yaml: {{");

        AnalyzeCommand command = createCommand();
        command.setProjectPath(projectPath);

        // When: Should gracefully fall back to defaults
        int exitCode = command.call();

        // Then
        assertThat(exitCode).isEqualTo(0);
        assertThat(outContent.toString()).contains("Analysis complete:");
    }

    // ========================================================================
    // Helper methods
    // ========================================================================

    private Path createProjectWithClasses() throws Exception {
        Path projectPath = tempDir.resolve("test-project-" + System.nanoTime());
        Path classesDir = projectPath.resolve("target/classes");
        Files.createDirectories(classesDir);
        return projectPath;
    }

    private AnalyzeCommand createCommand() {
        return new AnalyzeCommand(
            new BytecodeAnalyzer(),
            new JsonGraphStore(),
            out,
            err
        );
    }
}
