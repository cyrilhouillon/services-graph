package com.servicesgraph.maven;

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

import java.io.File;

/**
 * Maven goal to analyze project dependencies and generate the services graph.
 *
 * <p>This Mojo integrates services-graph analysis into the Maven build lifecycle,
 * allowing automatic graph generation during builds.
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

    /**
     * The output directory for the generated graph file.
     */
    @Parameter(defaultValue = "${project.build.directory}", property = "outputDir", required = true)
    private File outputDirectory;

    /**
     * The base package to analyze.
     */
    @Parameter(property = "basePackage")
    private String basePackage;

    @Override
    public void execute() throws MojoExecutionException {
        getLog().info("Services Graph analysis - placeholder implementation");
        // TODO: Implement actual analysis in later stories
    }
}
