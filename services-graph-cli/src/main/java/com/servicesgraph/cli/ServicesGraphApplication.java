package com.servicesgraph.cli;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import picocli.CommandLine;
import picocli.CommandLine.IFactory;

/**
 * Main entry point for the services-graph CLI application.
 *
 * <p>This application integrates Picocli with Spring Boot to provide
 * CLI commands (analyze, serve) with access to Spring-managed beans.</p>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * java -jar services-graph-cli.jar analyze --project /path/to/project
 * java -jar services-graph-cli.jar serve
 * }</pre>
 *
 * @see ServiceGraphCli
 */
@SpringBootApplication
public class ServicesGraphApplication implements CommandLineRunner, ExitCodeGenerator {

    private final IFactory factory;
    private final ServiceGraphCli cli;
    private int exitCode;

    /**
     * Creates the application with Picocli factory and CLI command.
     *
     * @param factory Picocli factory for creating command instances (Spring-aware)
     * @param cli the top-level CLI command
     */
    public ServicesGraphApplication(IFactory factory, ServiceGraphCli cli) {
        this.factory = factory;
        this.cli = cli;
    }

    /**
     * Application entry point.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(ServicesGraphApplication.class, args)));
    }

    /**
     * Executes the CLI command with the provided arguments.
     *
     * @param args command line arguments passed to the application
     */
    @Override
    public void run(String... args) {
        exitCode = new CommandLine(cli, factory).execute(args);
    }

    /**
     * Returns the exit code from the CLI execution.
     *
     * @return 0 for success, non-zero for errors
     */
    @Override
    public int getExitCode() {
        return exitCode;
    }
}
