package com.servicesgraph.cli;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import picocli.CommandLine;
import picocli.CommandLine.IFactory;

import java.util.Arrays;
import java.util.List;

/**
 * Main entry point for the services-graph CLI application.
 *
 * <p>This application integrates Picocli with Spring Boot to provide
 * CLI commands (analyze, serve) with access to Spring-managed beans.</p>
 *
 * <p>The application conditionally enables the web server based on the command:
 * <ul>
 *   <li>{@code sg analyze} - Runs without web server, exits after completion</li>
 *   <li>{@code sg serve} - Starts web server, keeps running until Ctrl+C</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * java -jar services-graph-cli.jar analyze --project /path/to/project
 * java -jar services-graph-cli.jar serve
 * java -jar services-graph-cli.jar serve --port 3000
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
     * <p>Conditionally enables the web server based on command:
     * <ul>
     *   <li>For {@code serve} command: Web server enabled, application stays running</li>
     *   <li>For other commands: Web server disabled, application exits after completion</li>
     * </ul>
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        // Check if 'serve' command is being executed
        boolean isServeCommand = isServeCommand(args);

        // For serve command, configure port BEFORE Spring context starts
        if (isServeCommand) {
            configureServerPort(args);
        }

        SpringApplicationBuilder builder = new SpringApplicationBuilder(ServicesGraphApplication.class);

        if (!isServeCommand) {
            // Disable web server for non-serve commands (analyze, help, etc.)
            builder.web(WebApplicationType.NONE);
        }
        // For serve command, use default SERVLET web application type

        ConfigurableApplicationContext context = builder.run(args);

        // For non-serve commands, exit after run completes
        if (!isServeCommand) {
            System.exit(SpringApplication.exit(context));
        }
        // For serve command, Spring Boot web server keeps running until Ctrl+C
    }

    /**
     * Checks if the 'serve' command is being executed.
     *
     * @param args command line arguments
     * @return true if serve command is being executed
     */
    static boolean isServeCommand(String[] args) {
        return Arrays.asList(args).contains("serve");
    }

    /**
     * Configures server port from command line arguments.
     *
     * <p>Parses -p/--port option and sets the server.port system property
     * BEFORE Spring context initialization so Spring Boot uses the correct port.</p>
     *
     * @param args command line arguments
     */
    static void configureServerPort(String[] args) {
        List<String> argList = Arrays.asList(args);

        // Look for -p or --port option
        for (int i = 0; i < argList.size(); i++) {
            String arg = argList.get(i);

            // Handle --port=VALUE format
            if (arg.startsWith("--port=")) {
                String portValue = arg.substring("--port=".length());
                System.setProperty("server.port", portValue);
                return;
            }

            // Handle -p=VALUE format
            if (arg.startsWith("-p=")) {
                String portValue = arg.substring("-p=".length());
                System.setProperty("server.port", portValue);
                return;
            }

            // Handle -p VALUE or --port VALUE format
            if ((arg.equals("-p") || arg.equals("--port")) && i + 1 < argList.size()) {
                String portValue = argList.get(i + 1);
                System.setProperty("server.port", portValue);
                return;
            }
        }

        // No port specified, use default (8080 from application.yaml)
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
