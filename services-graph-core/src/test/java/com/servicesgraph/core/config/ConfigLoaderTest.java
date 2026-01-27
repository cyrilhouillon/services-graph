package com.servicesgraph.core.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ConfigLoader")
class ConfigLoaderTest {

    private final ConfigLoader loader = new ConfigLoader();

    @Test
    @DisplayName("should return defaults when no config file")
    void should_return_defaults_when_no_config_file(@TempDir Path tempDir) {
        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config).isNotNull();
        assertThat(config.getEntryPoints().hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should load config when valid yaml")
    void should_load_config_when_valid_yaml(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*Test"
                    - "*Config"
                  forceInclude:
                    - "*Controller.*"
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getEntryPoints().getExclude())
                .containsExactly("*Test", "*Config");
        assertThat(config.getEntryPoints().getForceInclude())
                .containsExactly("*Controller.*");
    }

    @Test
    @DisplayName("should return defaults when malformed yaml")
    void should_return_defaults_when_malformed_yaml(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, "entryPoints: [this is not: valid: yaml: {{");

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config).isNotNull();
        assertThat(config.getEntryPoints().hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should load exclude patterns when specified")
    void should_load_exclude_patterns_when_specified(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*IT"
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getEntryPoints().getExclude()).containsExactly("*IT");
        assertThat(config.getEntryPoints().getForceInclude()).isEmpty();
    }

    @Test
    @DisplayName("should load forceInclude patterns when specified")
    void should_load_forceInclude_patterns_when_specified(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                entryPoints:
                  forceInclude:
                    - "*Resource.*"
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getEntryPoints().getForceInclude()).containsExactly("*Resource.*");
        assertThat(config.getEntryPoints().getExclude()).isEmpty();
    }

    @Test
    @DisplayName("should ignore unknown yaml fields")
    void should_ignore_unknown_yaml_fields(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*Test"
                futureFeature:
                  enabled: true
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getEntryPoints().getExclude()).containsExactly("*Test");
    }

    @Test
    @DisplayName("should load config file from explicit path")
    void should_load_config_file_from_explicit_path(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve("custom-config.yaml");
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*Custom"
                """);

        AnalysisConfig config = loader.loadConfigFile(configFile);

        assertThat(config.getEntryPoints().getExclude()).containsExactly("*Custom");
    }

    @Test
    @DisplayName("should return defaults when explicit file not found")
    void should_return_defaults_when_explicit_file_not_found(@TempDir Path tempDir) {
        Path nonExistent = tempDir.resolve("nonexistent.yaml");

        AnalysisConfig config = loader.loadConfigFile(nonExistent);

        assertThat(config).isNotNull();
        assertThat(config.getEntryPoints().hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should return defaults when empty yaml file")
    void should_return_defaults_when_empty_yaml_file(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, "");

        AnalysisConfig config = loader.loadConfig(tempDir);

        // Empty YAML file parses to null, ConfigLoader should handle gracefully
        assertThat(config).isNotNull();
    }

    // --- Output Point Config Tests ---

    @Test
    @DisplayName("should load output point config when valid yaml")
    void should_load_output_point_config_when_valid_yaml(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                outputPoints:
                  exclude:
                    - "org.slf4j.**"
                    - "org.apache.logging.**"
                  forceInclude:
                    - "org.springframework.jdbc.**"
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getOutputPoints().getExclude())
                .containsExactly("org.slf4j.**", "org.apache.logging.**");
        assertThat(config.getOutputPoints().getForceInclude())
                .containsExactly("org.springframework.jdbc.**");
    }

    @Test
    @DisplayName("should return empty output point config when missing")
    void should_return_empty_output_point_config_when_missing(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*Test"
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getOutputPoints()).isNotNull();
        assertThat(config.getOutputPoints().hasPatterns()).isFalse();
        assertThat(config.getOutputPoints().getExclude()).isEmpty();
        assertThat(config.getOutputPoints().getForceInclude()).isEmpty();
    }

    @Test
    @DisplayName("should load both entry and output point config")
    void should_load_both_entry_and_output_point_config(@TempDir Path tempDir) throws IOException {
        Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
        Files.writeString(configFile, """
                entryPoints:
                  exclude:
                    - "*Test"
                  forceInclude:
                    - "*Controller.*"
                outputPoints:
                  exclude:
                    - "org.slf4j.**"
                  forceInclude:
                    - "com.rabbitmq.**"
                """);

        AnalysisConfig config = loader.loadConfig(tempDir);

        assertThat(config.getEntryPoints().getExclude()).containsExactly("*Test");
        assertThat(config.getEntryPoints().getForceInclude()).containsExactly("*Controller.*");
        assertThat(config.getOutputPoints().getExclude()).containsExactly("org.slf4j.**");
        assertThat(config.getOutputPoints().getForceInclude()).containsExactly("com.rabbitmq.**");
    }

    // --- Analysis Scope Config Tests ---

    @Nested
    @DisplayName("Analysis scope configuration")
    class AnalysisScopeConfiguration {

        @Test
        @DisplayName("should deserialize analysis.include and analysis.exclude")
        void should_deserialize_analysis_scope_when_config_has_analysis_section(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
            Files.writeString(configFile, """
                    analysis:
                      include:
                        - "com.example.**"
                        - "com.mycompany.**"
                      exclude:
                        - "com.example.generated.**"
                    """);

            AnalysisConfig config = loader.loadConfig(tempDir);

            assertThat(config.getAnalysis().getInclude())
                    .containsExactly("com.example.**", "com.mycompany.**");
            assertThat(config.getAnalysis().getExclude())
                    .containsExactly("com.example.generated.**");
            assertThat(config.getAnalysis().hasPatterns()).isTrue();
        }

        @Test
        @DisplayName("should deserialize analysis.include only")
        void should_deserialize_include_only_when_no_exclude(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
            Files.writeString(configFile, """
                    analysis:
                      include:
                        - "com.example.**"
                    """);

            AnalysisConfig config = loader.loadConfig(tempDir);

            assertThat(config.getAnalysis().getInclude()).containsExactly("com.example.**");
            assertThat(config.getAnalysis().getExclude()).isEmpty();
            assertThat(config.getAnalysis().hasPatterns()).isTrue();
        }

        @Test
        @DisplayName("should deserialize analysis.exclude only")
        void should_deserialize_exclude_only_when_no_include(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
            Files.writeString(configFile, """
                    analysis:
                      exclude:
                        - "com.example.generated.**"
                    """);

            AnalysisConfig config = loader.loadConfig(tempDir);

            assertThat(config.getAnalysis().getInclude()).isEmpty();
            assertThat(config.getAnalysis().getExclude()).containsExactly("com.example.generated.**");
            assertThat(config.getAnalysis().hasPatterns()).isTrue();
        }

        @Test
        @DisplayName("should return empty AnalysisScopeConfig when no analysis section")
        void should_return_empty_scope_when_no_analysis_section(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
            Files.writeString(configFile, """
                    entryPoints:
                      exclude:
                        - "*Test"
                    """);

            AnalysisConfig config = loader.loadConfig(tempDir);

            assertThat(config.getAnalysis()).isNotNull();
            assertThat(config.getAnalysis().hasPatterns()).isFalse();
            assertThat(config.getAnalysis().getInclude()).isEmpty();
            assertThat(config.getAnalysis().getExclude()).isEmpty();
        }

        @Test
        @DisplayName("should load analysis scope alongside entry and output points")
        void should_load_analysis_scope_alongside_entry_and_output_points(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve(ConfigLoader.CONFIG_FILE_NAME);
            Files.writeString(configFile, """
                    entryPoints:
                      exclude:
                        - "*Test"
                    outputPoints:
                      exclude:
                        - "org.slf4j.**"
                    analysis:
                      include:
                        - "com.example.**"
                      exclude:
                        - "com.example.generated.**"
                    """);

            AnalysisConfig config = loader.loadConfig(tempDir);

            assertThat(config.getEntryPoints().getExclude()).containsExactly("*Test");
            assertThat(config.getOutputPoints().getExclude()).containsExactly("org.slf4j.**");
            assertThat(config.getAnalysis().getInclude()).containsExactly("com.example.**");
            assertThat(config.getAnalysis().getExclude()).containsExactly("com.example.generated.**");
        }
    }
}
