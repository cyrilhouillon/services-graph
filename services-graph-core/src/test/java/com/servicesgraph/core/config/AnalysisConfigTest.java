package com.servicesgraph.core.config;

import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;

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
}
