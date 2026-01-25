package com.servicesgraph.core.config;

import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads analysis configuration from a {@code .services-graph.yaml} file.
 *
 * <p>Looks for the configuration file in a given directory.
 * If the file is missing or malformed, returns sensible defaults
 * (empty patterns) so analysis proceeds normally.</p>
 *
 * <p>This class is thread-safe. The underlying {@link YAMLMapper} is thread-safe
 * for read operations.</p>
 *
 * @see AnalysisConfig
 */
public class ConfigLoader {

    private static final Logger log = LoggerFactory.getLogger(ConfigLoader.class);

    /** Configuration file name expected at the project root. */
    public static final String CONFIG_FILE_NAME = ".services-graph.yaml";

    private final YAMLMapper yamlMapper = new YAMLMapper();

    /**
     * Loads configuration from the given directory.
     *
     * @param projectRoot the directory that may contain {@code .services-graph.yaml}
     * @return the parsed configuration, or defaults if the file is absent/malformed
     */
    public AnalysisConfig loadConfig(Path projectRoot) {
        Path configPath = projectRoot.resolve(CONFIG_FILE_NAME);

        if (!Files.exists(configPath)) {
            log.info("No {} found, using defaults", CONFIG_FILE_NAME);
            return AnalysisConfig.defaults();
        }

        return parseConfigFile(configPath);
    }

    /**
     * Loads configuration from a specific file path.
     *
     * @param configFile the path to the configuration file
     * @return the parsed configuration, or defaults if the file is absent/malformed
     */
    public AnalysisConfig loadConfigFile(Path configFile) {
        if (!Files.exists(configFile)) {
            log.info("Config file not found: {}, using defaults", configFile);
            return AnalysisConfig.defaults();
        }

        return parseConfigFile(configFile);
    }

    private AnalysisConfig parseConfigFile(Path configFile) {
        try {
            log.info("Loading configuration from {}", configFile);
            AnalysisConfig config = yamlMapper.readValue(configFile.toFile(), AnalysisConfig.class);
            return config != null ? config : AnalysisConfig.defaults();
        } catch (IOException e) {
            log.warn("Failed to parse {}: {}. Using defaults.", configFile, e.getMessage());
            return AnalysisConfig.defaults();
        }
    }
}
