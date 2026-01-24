package com.servicesgraph.core.store;

import com.servicesgraph.core.model.Graph;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Abstraction for graph persistence operations.
 *
 * <p>Implementations handle serialization/deserialization of the dependency
 * graph to various formats. The primary implementation is {@link JsonGraphStore}
 * which uses the Cytoscape.js JSON format.</p>
 *
 * <h2>Usage Example</h2>
 * <pre>{@code
 * GraphStore store = new JsonGraphStore();
 *
 * // Save a graph
 * store.save(graph, Path.of("services-graph.json"));
 *
 * // Load a graph
 * Graph loaded = store.load(Path.of("services-graph.json"));
 * }</pre>
 *
 * <h2>Contract</h2>
 * <ul>
 *   <li>Save operations create parent directories if they don't exist</li>
 *   <li>Load operations rebuild all internal indexes after deserialization</li>
 *   <li>Both operations throw IOException for file system errors</li>
 *   <li>Both operations throw NullPointerException if arguments are null</li>
 * </ul>
 *
 * @see JsonGraphStore
 * @see Graph
 */
public interface GraphStore {

    /**
     * Saves the graph to the specified path.
     *
     * <p>Creates parent directories if they don't exist. If a file already
     * exists at the path, it will be overwritten.</p>
     *
     * @param graph the graph to save
     * @param path  the file path to save to
     * @throws IOException          if saving fails due to I/O errors
     * @throws NullPointerException if graph or path is null
     */
    void save(Graph graph, Path path) throws IOException;

    /**
     * Loads a graph from the specified path.
     *
     * <p>The loaded graph will have all internal indexes rebuilt for
     * efficient querying.</p>
     *
     * @param path the file path to load from
     * @return the loaded graph with all indexes rebuilt
     * @throws IOException          if loading fails, file doesn't exist, or content is invalid
     * @throws NullPointerException if path is null
     */
    Graph load(Path path) throws IOException;
}
