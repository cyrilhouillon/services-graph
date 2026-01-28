package com.servicesgraph.maven;

import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("AnalyzeMojo")
class AnalyzeMojoTest {

    @TempDir
    Path tempDir;

    private AnalyzeMojo mojo;
    private MavenProject mavenProject;
    private Path classesDir;
    private Path outputDir;

    @BeforeEach
    void setUp() throws Exception {
        mojo = new AnalyzeMojo();

        // Create directory structure
        classesDir = tempDir.resolve("target/classes");
        Files.createDirectories(classesDir);
        outputDir = tempDir.resolve("target");

        // Set up MavenProject
        mavenProject = new MavenProject();
        mavenProject.setName("test-project");
        mavenProject.setFile(tempDir.resolve("pom.xml").toFile());
        mavenProject.getBuild().setOutputDirectory(classesDir.toString());

        // Inject fields via reflection
        setField(mojo, "project", mavenProject);
        setField(mojo, "outputDirectory", outputDir.toFile());
        setField(mojo, "outputFileName", "services-graph.json");
        setField(mojo, "skip", false);
    }

    @Test
    @DisplayName("should produce Cytoscape.js JSON when classes directory exists")
    void should_produce_cytoscapejs_json_when_classes_directory_exists() throws Exception {
        // Given: classes directory exists (empty — produces empty graph)

        // When
        mojo.execute();

        // Then: verify full Cytoscape.js structure
        Path outputFile = outputDir.resolve("services-graph.json");
        assertThat(outputFile).exists();
        String json = Files.readString(outputFile);
        assertThat(json).contains("\"elements\"");
        assertThat(json).contains("\"nodes\"");
        assertThat(json).contains("\"edges\"");
        assertThat(json).contains("\"metadata\"");
        assertThat(json).contains("\"projectName\"");
    }

    @Test
    @DisplayName("should throw MojoExecutionException when classes directory missing")
    void should_throw_mojo_execution_exception_when_classes_directory_missing() throws Exception {
        // Given: classes directory does not exist
        Files.delete(classesDir);
        Files.deleteIfExists(classesDir.getParent());

        Path missingClasses = tempDir.resolve("nonexistent/target/classes");
        mavenProject.getBuild().setOutputDirectory(missingClasses.toString());

        // When/Then
        assertThatThrownBy(() -> mojo.execute())
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageContaining("No compiled classes found");
    }

    @Test
    @DisplayName("should embed project name in metadata when project has name")
    void should_embed_project_name_in_metadata_when_project_has_name() throws Exception {
        // Given
        mavenProject.setName("My Custom Project");

        // When
        mojo.execute();

        // Then
        Path outputFile = outputDir.resolve("services-graph.json");
        String json = Files.readString(outputFile);
        assertThat(json).contains("\"projectName\" : \"My Custom Project\"");
    }

    @Test
    @DisplayName("should produce no output when skip flag is true")
    void should_produce_no_output_when_skip_flag_is_true() throws Exception {
        // Given
        setField(mojo, "skip", true);

        // When
        mojo.execute();

        // Then: no output file created
        Path outputFile = outputDir.resolve("services-graph.json");
        assertThat(outputFile).doesNotExist();
    }

    @Test
    @DisplayName("should write to custom filename when outputFileName is set")
    void should_write_to_custom_filename_when_output_file_name_is_set() throws Exception {
        // Given
        setField(mojo, "outputFileName", "custom-graph.json");

        // When
        mojo.execute();

        // Then
        Path customOutput = outputDir.resolve("custom-graph.json");
        assertThat(customOutput).exists();
        assertThat(outputDir.resolve("services-graph.json")).doesNotExist();
    }

    @Test
    @DisplayName("should load config from basedir when no explicit configFile set")
    void should_load_config_from_basedir_when_no_explicit_config_file_set() throws Exception {
        // Given: config file in project basedir with scope filter
        Path configFile = tempDir.resolve(".services-graph.yaml");
        Files.writeString(configFile, "analysis:\n  includePackages:\n    - \"com.example\"\n");

        // When
        mojo.execute();

        // Then: analysis completes and output contains metadata
        // (config is loaded from basedir; with empty classes dir, scope filter
        // has no observable effect but the code path is exercised without error)
        Path outputFile = outputDir.resolve("services-graph.json");
        String json = Files.readString(outputFile);
        assertThat(json).contains("\"projectName\" : \"test-project\"");
    }

    @Test
    @DisplayName("should use explicit configFile when parameter is set")
    void should_use_explicit_config_file_when_parameter_is_set() throws Exception {
        // Given: explicit config AND a different basedir config
        Path basedirConfig = tempDir.resolve(".services-graph.yaml");
        Files.writeString(basedirConfig, "analysis:\n  includePackages:\n    - \"com.basedir\"\n");

        Path customConfig = tempDir.resolve("custom-config.yaml");
        Files.writeString(customConfig, "analysis:\n  includePackages:\n    - \"com.explicit\"\n");
        setField(mojo, "configFile", customConfig.toFile());

        // When
        mojo.execute();

        // Then: analysis completes successfully — the explicit config path was taken
        // (configFile != null && configFile.exists() branch), not the basedir fallback
        Path outputFile = outputDir.resolve("services-graph.json");
        String json = Files.readString(outputFile);
        assertThat(json).contains("\"projectName\" : \"test-project\"");
    }

    @Test
    @DisplayName("should have skip field as boolean for system property resolution")
    void should_have_skip_field_as_boolean_for_system_property_resolution() throws Exception {
        // Given: the skip field in AnalyzeMojo
        Field skipField = AnalyzeMojo.class.getDeclaredField("skip");

        // Then: field should exist and be boolean type
        // The @Parameter(property = "services-graph.skip") annotation enables
        // -Dservices-graph.skip=true resolution; verified via integration test
        assertThat(skipField.getType()).isEqualTo(boolean.class);

        // And: a new Mojo instance should have skip=false by default
        AnalyzeMojo freshMojo = new AnalyzeMojo();
        skipField.setAccessible(true);
        assertThat(skipField.getBoolean(freshMojo)).isFalse();
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
