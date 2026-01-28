package com.servicesgraph.maven;

import com.servicesgraph.core.analysis.AnalysisResult;
import com.servicesgraph.core.analysis.BytecodeAnalyzer;
import com.servicesgraph.core.config.AnalysisConfig;
import com.servicesgraph.core.config.ConfigLoader;
import com.servicesgraph.core.store.JsonGraphStore;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Maven goal to analyze project bytecode and generate the services graph.
 *
 * <p>This Mojo integrates services-graph analysis into the Maven build lifecycle,
 * allowing automatic graph generation during builds.
 *
 * <p>Thread safety: Maven instantiates a new Mojo per execution, so this class
 * is not designed for concurrent use.
 *
 * <p>Usage:
 * <pre>{@code
 * <plugin>
 *     <groupId>com.servicesgraph</groupId>
 *     <artifactId>services-graph-maven-plugin</artifactId>
 *     <version>${project.version}</version>
 *     <executions>
 *         <execution>
 *             <goals>
 *                 <goal>analyze</goal>
 *             </goals>
 *         </execution>
 *     </executions>
 * </plugin>
 * }</pre>
 */
@Mojo(name = "analyze", defaultPhase = LifecyclePhase.PROCESS_CLASSES)
public class AnalyzeMojo extends AbstractMojo {

    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    @Parameter(defaultValue = "${project.build.directory}", property = "outputDir", required = true)
    private File outputDirectory;

    @Parameter(defaultValue = "services-graph.json", property = "services-graph.outputFileName")
    private String outputFileName;

    @Parameter(property = "services-graph.configFile")
    private File configFile;

    @Parameter(property = "services-graph.skip", defaultValue = "false")
    private boolean skip;

    @Override
    public void execute() throws MojoExecutionException {
        if (skip) {
            getLog().info("Skipping services-graph analysis");
            return;
        }

        Path classesPath = new File(project.getBuild().getOutputDirectory()).toPath();
        if (!Files.isDirectory(classesPath)) {
            throw new MojoExecutionException(
                    "No compiled classes found at " + classesPath
                            + ". Run 'mvn compile' first.");
        }

        try {
            // Load configuration
            ConfigLoader configLoader = new ConfigLoader();
            AnalysisConfig config;
            if (configFile != null && configFile.exists()) {
                config = configLoader.loadConfigFile(configFile.toPath());
            } else {
                config = configLoader.loadConfig(project.getBasedir().toPath());
            }

            // Run analysis
            BytecodeAnalyzer analyzer = new BytecodeAnalyzer();
            analyzer.setAnalysisConfig(config);
            AnalysisResult result = analyzer.analyzeDirectory(classesPath);

            // Set project metadata
            result.getGraph().getMetadata().setProjectName(project.getName());

            // Save output
            Path resolvedOutputPath = outputDirectory.toPath().resolve(outputFileName);
            JsonGraphStore graphStore = new JsonGraphStore();
            graphStore.save(result.getGraph(), resolvedOutputPath);

            // Log summary
            getLog().info("Analysis complete: " + result.getSummary());
            getLog().info("Output: " + resolvedOutputPath);

            if (result.hasWarnings()) {
                result.getWarnings().forEach(w -> getLog().warn(w));
            }

        } catch (IOException e) {
            throw new MojoExecutionException("Analysis failed: " + e.getMessage(), e);
        }
    }
}
