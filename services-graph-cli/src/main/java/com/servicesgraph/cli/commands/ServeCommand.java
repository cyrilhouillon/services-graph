package com.servicesgraph.cli.commands;

import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.PrintStream;
import java.util.concurrent.Callable;

/**
 * CLI command for starting the web server to visualize dependency graphs.
 *
 * <p>This command starts a Spring Boot web server that serves:
 * <ul>
 *   <li>REST API endpoints for graph data (/api/graph, /api/usecases)</li>
 *   <li>Vue frontend for graph visualization</li>
 *   <li>Swagger UI for API documentation</li>
 * </ul>
 *
 * <h2>Usage Examples</h2>
 * <pre>{@code
 * # Start server on default port 8080
 * sg serve
 *
 * # Start server on custom port
 * sg serve --port 3000
 *
 * # Use specific graph file
 * sg serve --graph-file my-graph.json
 * }</pre>
 *
 * @see com.servicesgraph.cli.api.GraphController
 * @see com.servicesgraph.cli.api.UseCaseController
 */
@Component
@Command(
    name = "serve",
    description = "Start web server for graph visualization",
    mixinStandardHelpOptions = true
)
public class ServeCommand implements Callable<Integer> {

    /** Default server port. */
    public static final int DEFAULT_PORT = 8080;

    /** Minimum valid port number. */
    public static final int MIN_PORT = 1;

    /** Maximum valid port number. */
    public static final int MAX_PORT = 65535;

    @Option(
        names = {"-p", "--port"},
        description = "Server port (default: ${DEFAULT-VALUE}, valid range: 1-65535)",
        defaultValue = "8080"
    )
    private int port = DEFAULT_PORT;

    @Option(
        names = {"-g", "--graph-file"},
        description = "Graph file path (default: services-graph.json)"
    )
    private String graphFile;

    private final PrintStream out;
    private final PrintStream err;

    /**
     * Creates a new ServeCommand with default output streams.
     */
    public ServeCommand() {
        this(System.out, System.err);
    }

    /**
     * Creates a new ServeCommand with custom output streams.
     *
     * <p>This constructor allows dependency injection for testing.</p>
     *
     * @param out the output stream for messages
     */
    public ServeCommand(PrintStream out) {
        this(out, System.err);
    }

    /**
     * Creates a new ServeCommand with custom output streams.
     *
     * <p>This constructor allows dependency injection for testing.</p>
     *
     * @param out the output stream for normal messages
     * @param err the output stream for error messages
     */
    public ServeCommand(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    /**
     * Sets the server port (for testing).
     *
     * @param port the server port
     */
    public void setPort(int port) {
        this.port = port;
    }

    /**
     * Sets the graph file path (for testing).
     *
     * @param graphFile the graph file path
     */
    public void setGraphFile(String graphFile) {
        this.graphFile = graphFile;
    }

    /**
     * Gets the configured port.
     *
     * @return the server port
     */
    public int getPort() {
        return port;
    }

    /**
     * Gets the configured graph file path.
     *
     * @return the graph file path, or null if not set
     */
    public String getGraphFile() {
        return graphFile;
    }

    @Override
    public Integer call() {
        // Validate port range
        if (port < MIN_PORT || port > MAX_PORT) {
            err.println("Error: Port must be between " + MIN_PORT + " and " + MAX_PORT + ", got: " + port);
            return 1;
        }

        // Set system properties for Spring Boot configuration
        // Note: These are set for documentation/logging purposes.
        // The actual port configuration is done in ServicesGraphApplication.main()
        // before Spring context initialization.
        if (graphFile != null) {
            System.setProperty("services-graph.graph-file", graphFile);
        }

        // Print initial message only - actual "Server running" message is printed
        // by ServerStartupListener when the server is actually ready
        out.println("Starting services-graph server...");

        // Return 0 - the actual server lifecycle is managed by Spring Boot
        // The web server keeps running until Ctrl+C
        return 0;
    }
}
