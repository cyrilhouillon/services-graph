package com.servicesgraph.core.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Root configuration model for {@code .services-graph.yaml}.
 *
 * <p>This class maps the project-level analysis configuration file.
 * Unknown YAML fields are silently ignored to allow forward-compatible
 * configuration files.</p>
 *
 * <h2>YAML Format</h2>
 * <pre>{@code
 * entryPoints:
 *   exclude:
 *     - "*Test"
 *     - "*Config"
 *   forceInclude:
 *     - "*Controller.*"
 *
 * outputPoints:
 *   exclude:
 *     - "org.slf4j.**"
 *   forceInclude:
 *     - "org.springframework.jdbc.**"
 *
 * analysis:
 *   include:
 *     - "com.example.**"
 *   exclude:
 *     - "com.example.generated.**"
 * }</pre>
 *
 * <p>This class is not thread-safe. Instances should not be shared across threads
 * without external synchronization.</p>
 *
 * @see ConfigLoader
 * @see EntryPointConfig
 * @see OutputPointConfig
 * @see AnalysisScopeConfig
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalysisConfig {

    private EntryPointConfig entryPoints = new EntryPointConfig();
    private OutputPointConfig outputPoints = new OutputPointConfig();
    private AnalysisScopeConfig analysis = new AnalysisScopeConfig();

    public EntryPointConfig getEntryPoints() {
        return entryPoints;
    }

    public void setEntryPoints(EntryPointConfig entryPoints) {
        this.entryPoints = entryPoints;
    }

    public OutputPointConfig getOutputPoints() {
        return outputPoints;
    }

    public void setOutputPoints(OutputPointConfig outputPoints) {
        this.outputPoints = outputPoints;
    }

    public AnalysisScopeConfig getAnalysis() {
        return analysis;
    }

    public void setAnalysis(AnalysisScopeConfig analysis) {
        this.analysis = analysis != null ? analysis : new AnalysisScopeConfig();
    }

    /**
     * Creates a default configuration with empty patterns.
     *
     * @return a new default AnalysisConfig
     */
    public static AnalysisConfig defaults() {
        return new AnalysisConfig();
    }

    /**
     * Entry point detection configuration.
     *
     * <p>Supports glob-style patterns applied to node IDs and labels:</p>
     * <ul>
     *   <li>{@code *} matches any characters within a single segment (no dots)</li>
     *   <li>{@code **} matches any characters including dots (cross-package)</li>
     * </ul>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class EntryPointConfig {

        private List<String> exclude = new ArrayList<>();
        private List<String> forceInclude = new ArrayList<>();

        public List<String> getExclude() {
            return exclude;
        }

        public void setExclude(List<String> exclude) {
            this.exclude = exclude != null ? exclude : new ArrayList<>();
        }

        public List<String> getForceInclude() {
            return forceInclude;
        }

        public void setForceInclude(List<String> forceInclude) {
            this.forceInclude = forceInclude != null ? forceInclude : new ArrayList<>();
        }

        /**
         * Returns true if any exclude or forceInclude patterns are configured.
         */
        public boolean hasPatterns() {
            return !exclude.isEmpty() || !forceInclude.isEmpty();
        }
    }

    /**
     * Output point detection configuration.
     *
     * <p>Supports glob-style patterns applied to node IDs and labels:</p>
     * <ul>
     *   <li>{@code *} matches any characters within a single segment (no dots)</li>
     *   <li>{@code **} matches any characters including dots (cross-package)</li>
     * </ul>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OutputPointConfig {

        private List<String> exclude = new ArrayList<>();
        private List<String> forceInclude = new ArrayList<>();

        public List<String> getExclude() {
            return exclude;
        }

        public void setExclude(List<String> exclude) {
            this.exclude = exclude != null ? exclude : new ArrayList<>();
        }

        public List<String> getForceInclude() {
            return forceInclude;
        }

        public void setForceInclude(List<String> forceInclude) {
            this.forceInclude = forceInclude != null ? forceInclude : new ArrayList<>();
        }

        /**
         * Returns true if any exclude or forceInclude patterns are configured.
         */
        public boolean hasPatterns() {
            return !exclude.isEmpty() || !forceInclude.isEmpty();
        }
    }

    /**
     * Analysis scope configuration for filtering which classes are analyzed.
     *
     * <p>Supports glob-style patterns applied to fully-qualified class names:</p>
     * <ul>
     *   <li>{@code *} matches any characters within a single segment (no dots)</li>
     *   <li>{@code **} matches any characters including dots (cross-package)</li>
     * </ul>
     *
     * <p>If {@code include} patterns are specified, only classes matching at least one
     * pattern are analyzed. If {@code exclude} patterns are specified, matching classes
     * are skipped even if they match an include pattern (exclude wins).</p>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AnalysisScopeConfig {

        private List<String> include = new ArrayList<>();
        private List<String> exclude = new ArrayList<>();

        public List<String> getInclude() {
            return include;
        }

        public void setInclude(List<String> include) {
            this.include = include != null ? include : new ArrayList<>();
        }

        public List<String> getExclude() {
            return exclude;
        }

        public void setExclude(List<String> exclude) {
            this.exclude = exclude != null ? exclude : new ArrayList<>();
        }

        /**
         * Returns true if any include or exclude patterns are configured.
         */
        public boolean hasPatterns() {
            return !include.isEmpty() || !exclude.isEmpty();
        }
    }
}
