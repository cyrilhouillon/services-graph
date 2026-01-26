package com.servicesgraph.core.config;

import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AnalysisConfig")
class AnalysisConfigTest {

    private final YAMLMapper yamlMapper = new YAMLMapper();

    @Test
    @DisplayName("should have empty patterns when default")
    void should_have_empty_patterns_when_default() {
        AnalysisConfig config = AnalysisConfig.defaults();

        assertThat(config.getEntryPoints()).isNotNull();
        assertThat(config.getEntryPoints().getExclude()).isEmpty();
        assertThat(config.getEntryPoints().getForceInclude()).isEmpty();
        assertThat(config.getEntryPoints().hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should deserialize from yaml when valid")
    void should_deserialize_from_yaml_when_valid() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/valid-config.yaml")) {
            AnalysisConfig config = yamlMapper.readValue(is, AnalysisConfig.class);

            assertThat(config.getEntryPoints().getExclude())
                    .containsExactly("*Test", "*Config");
            assertThat(config.getEntryPoints().getForceInclude())
                    .containsExactly("*Controller.*", "*Resource.*");
        }
    }

    @Test
    @DisplayName("should report has patterns when exclude present")
    void should_report_has_patterns_when_exclude_present() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/config-exclude-only.yaml")) {
            AnalysisConfig config = yamlMapper.readValue(is, AnalysisConfig.class);

            assertThat(config.getEntryPoints().hasPatterns()).isTrue();
        }
    }

    @Test
    @DisplayName("should report has patterns when forceInclude present")
    void should_report_has_patterns_when_forceInclude_present() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/config-forceinclude-only.yaml")) {
            AnalysisConfig config = yamlMapper.readValue(is, AnalysisConfig.class);

            assertThat(config.getEntryPoints().hasPatterns()).isTrue();
        }
    }

    @Test
    @DisplayName("should report no patterns when empty")
    void should_report_no_patterns_when_empty() {
        AnalysisConfig config = new AnalysisConfig();

        assertThat(config.getEntryPoints().hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should ignore unknown yaml fields")
    void should_ignore_unknown_yaml_fields() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/config-unknown-fields.yaml")) {
            AnalysisConfig config = yamlMapper.readValue(is, AnalysisConfig.class);

            assertThat(config.getEntryPoints().getExclude()).containsExactly("*Test");
            assertThat(config.getEntryPoints().getForceInclude()).containsExactly("*Controller.*");
        }
    }

    @Test
    @DisplayName("should handle null exclude list via setter")
    void should_handle_null_exclude_list_via_setter() {
        AnalysisConfig.EntryPointConfig config = new AnalysisConfig.EntryPointConfig();
        config.setExclude(null);

        assertThat(config.getExclude()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("should handle null forceInclude list via setter")
    void should_handle_null_forceInclude_list_via_setter() {
        AnalysisConfig.EntryPointConfig config = new AnalysisConfig.EntryPointConfig();
        config.setForceInclude(null);

        assertThat(config.getForceInclude()).isNotNull().isEmpty();
    }

    // --- OutputPointConfig tests ---

    @Test
    @DisplayName("should have empty output point patterns when default")
    void should_have_empty_output_point_patterns_when_default() {
        AnalysisConfig config = AnalysisConfig.defaults();

        assertThat(config.getOutputPoints()).isNotNull();
        assertThat(config.getOutputPoints().getExclude()).isEmpty();
        assertThat(config.getOutputPoints().getForceInclude()).isEmpty();
        assertThat(config.getOutputPoints().hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should deserialize output point config from yaml")
    void should_deserialize_output_point_config_from_yaml() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/config-with-output-points.yaml")) {
            AnalysisConfig config = yamlMapper.readValue(is, AnalysisConfig.class);

            assertThat(config.getOutputPoints().getExclude())
                    .containsExactly("org.slf4j.**", "org.apache.logging.**");
            assertThat(config.getOutputPoints().getForceInclude())
                    .containsExactly("org.springframework.jdbc.**");
        }
    }

    @Test
    @DisplayName("should report output point has patterns when exclude present")
    void should_report_output_point_has_patterns_when_exclude_present() {
        AnalysisConfig.OutputPointConfig config = new AnalysisConfig.OutputPointConfig();
        config.setExclude(List.of("org.slf4j.**"));

        assertThat(config.hasPatterns()).isTrue();
    }

    @Test
    @DisplayName("should report output point has patterns when forceInclude present")
    void should_report_output_point_has_patterns_when_forceInclude_present() {
        AnalysisConfig.OutputPointConfig config = new AnalysisConfig.OutputPointConfig();
        config.setForceInclude(List.of("org.springframework.jdbc.**"));

        assertThat(config.hasPatterns()).isTrue();
    }

    @Test
    @DisplayName("should report output point no patterns when empty")
    void should_report_output_point_no_patterns_when_empty() {
        AnalysisConfig.OutputPointConfig config = new AnalysisConfig.OutputPointConfig();

        assertThat(config.hasPatterns()).isFalse();
    }

    @Test
    @DisplayName("should handle null output point exclude list via setter")
    void should_handle_null_output_point_exclude_list_via_setter() {
        AnalysisConfig.OutputPointConfig config = new AnalysisConfig.OutputPointConfig();
        config.setExclude(null);

        assertThat(config.getExclude()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("should handle null output point forceInclude list via setter")
    void should_handle_null_output_point_forceInclude_list_via_setter() {
        AnalysisConfig.OutputPointConfig config = new AnalysisConfig.OutputPointConfig();
        config.setForceInclude(null);

        assertThat(config.getForceInclude()).isNotNull().isEmpty();
    }

    @Test
    @DisplayName("should preserve entry point config when output point config present")
    void should_preserve_entry_point_config_when_output_point_config_present() throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/fixtures/config-with-output-points.yaml")) {
            AnalysisConfig config = yamlMapper.readValue(is, AnalysisConfig.class);

            assertThat(config.getEntryPoints().getExclude())
                    .containsExactly("*Test", "*Config");
            assertThat(config.getOutputPoints().getExclude())
                    .containsExactly("org.slf4j.**", "org.apache.logging.**");
        }
    }
}
