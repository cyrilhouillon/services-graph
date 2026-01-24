package com.servicesgraph.cli;

import com.servicesgraph.cli.commands.AnalyzeCommand;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;

/**
 * Top-level CLI command for services-graph.
 *
 * <p>This class serves as the entry point for the CLI, defining the main command
 * name and registering all subcommands.</p>
 *
 * <h2>Available Commands</h2>
 * <ul>
 *   <li>{@code sg analyze} - Analyze bytecode and generate dependency graph</li>
 *   <li>{@code sg serve} - Start web server for graph visualization (future)</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * sg --help
 * sg analyze --help
 * sg analyze --project /path/to/project
 * }</pre>
 */
@Component
@Command(
    name = "sg",
    subcommands = {
        AnalyzeCommand.class
    },
    mixinStandardHelpOptions = true,
    version = "services-graph 1.0.0-SNAPSHOT",
    description = "Static call graph analyzer for Java projects"
)
public class ServiceGraphCli {
    // Top-level command - no implementation needed
    // Subcommands handle actual work
}
