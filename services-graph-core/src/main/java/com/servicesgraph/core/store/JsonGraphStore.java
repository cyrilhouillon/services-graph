package com.servicesgraph.core.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.GraphMetadata;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.UseCase;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * JSON implementation of {@link GraphStore} using Cytoscape.js format.
 *
 * <p>This implementation serializes graphs to JSON using the Cytoscape.js
 * format for direct compatibility with the web frontend. The format wraps
 * nodes and edges in a "data" property within an "elements" container.</p>
 *
 * <h2>JSON Format</h2>
 * <pre>{@code
 * {
 *   "elements": {
 *     "nodes": [{"data": {...}}, ...],
 *     "edges": [{"data": {...}}, ...]
 *   },
 *   "metadata": {
 *     "projectName": "my-project",
 *     "analyzedAt": "2026-01-23T14:30:00Z",
 *     "nodeCount": 42,
 *     "edgeCount": 67,
 *     "useCaseCount": 5
 *   }
 * }
 * }</pre>
 *
 * <h2>Thread Safety</h2>
 * <p>This class is thread-safe for read operations (serialization).
 * The underlying ObjectMapper is configured at construction time and not
 * modified afterward. However, ObjectMapper is NOT thread-safe for writes
 * to shared output streams - each save/load operation works with independent
 * file handles.</p>
 *
 * @see GraphStore
 * @see Graph
 */
public class JsonGraphStore implements GraphStore {

    private final ObjectMapper objectMapper;

    /**
     * Creates a new JsonGraphStore with default ObjectMapper configuration.
     */
    public JsonGraphStore() {
        this.objectMapper = createObjectMapper();
    }

    /**
     * Creates and configures the ObjectMapper for JSON serialization.
     *
     * <p>Configuration includes:</p>
     * <ul>
     *   <li>JavaTimeModule for Instant serialization</li>
     *   <li>ISO 8601 date format (not timestamps)</li>
     * </ul>
     *
     * @return configured ObjectMapper
     */
    private static ObjectMapper createObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    @Override
    public void save(Graph graph, Path path) throws IOException {
        Objects.requireNonNull(graph, "graph must not be null");
        Objects.requireNonNull(path, "path must not be null");

        // Create parent directories if needed
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        // Update metadata counts before saving
        graph.updateMetadataCounts();

        // Write with pretty printing
        objectMapper.writerWithDefaultPrettyPrinter()
                .writeValue(path.toFile(), graph);
    }

    @Override
    public Graph load(Path path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");

        if (!Files.exists(path)) {
            throw new IOException("Graph file not found: " + path);
        }

        try {
            // Read JSON and convert from DTO structure
            GraphDto dto = objectMapper.readValue(path.toFile(), GraphDto.class);
            return convertToGraph(dto);
        } catch (IOException e) {
            throw new IOException("Failed to parse graph file: " + path + " - " + e.getMessage(), e);
        }
    }

    /**
     * Converts the DTO structure to a proper Graph object.
     *
     * <p>This method handles the Cytoscape.js format where nodes and edges
     * are wrapped in a "data" property. It also rebuilds use cases from
     * node annotations and rebuilds all indexes.</p>
     *
     * @param dto the deserialized DTO
     * @return a fully functional Graph object
     */
    private Graph convertToGraph(GraphDto dto) {
        Graph graph = new Graph();

        // Set metadata
        if (dto.metadata != null) {
            graph.setMetadata(dto.metadata);
        }

        // Add nodes (unwrap from data wrapper)
        if (dto.elements != null && dto.elements.nodes != null) {
            for (GraphDto.NodeWrapper wrapper : dto.elements.nodes) {
                if (wrapper != null && wrapper.data != null) {
                    graph.addNodeInternal(wrapper.data);
                }
            }
        }

        // Add edges (unwrap from data wrapper)
        if (dto.elements != null && dto.elements.edges != null) {
            for (GraphDto.EdgeWrapper wrapper : dto.elements.edges) {
                if (wrapper != null && wrapper.data != null) {
                    graph.addEdgeInternal(wrapper.data);
                }
            }
        }

        // Load use cases: prefer from JSON, fallback to rebuilding from nodes
        if (dto.useCases != null && !dto.useCases.isEmpty()) {
            // Use cases from JSON preserve entryPointId and name
            for (UseCase useCase : dto.useCases) {
                if (useCase != null) {
                    graph.addUseCase(useCase);
                }
            }
        } else {
            // Fallback: rebuild use cases from node annotations (legacy format)
            rebuildUseCases(graph);
        }

        // Rebuild indexes for efficient lookups
        graph.rebuildIndexes();

        return graph;
    }

    /**
     * Rebuilds UseCase objects from node annotations.
     *
     * <p>Use cases are not stored separately in the JSON; they are derived
     * from the useCases property of each node. This method recreates the
     * UseCase objects and populates their nodeIds sets.</p>
     *
     * @param graph the graph to populate with use cases
     */
    private void rebuildUseCases(Graph graph) {
        for (Node node : graph.getNodes()) {
            for (String useCaseName : node.getUseCases()) {
                UseCase useCase = graph.getUseCase(useCaseName)
                        .orElseGet(() -> {
                            UseCase uc = new UseCase(useCaseName);
                            graph.addUseCase(uc);
                            return uc;
                        });
                useCase.addNodeId(node.getId());
            }
        }
    }

    // ========== Internal DTO Classes for Deserialization ==========

    /**
     * DTO matching the Cytoscape.js JSON structure for deserialization.
     */
    private static class GraphDto {
        public Elements elements;
        public List<UseCase> useCases;
        public GraphMetadata metadata;

        /**
         * Container for nodes and edges arrays.
         */
        public static class Elements {
            public List<NodeWrapper> nodes;
            public List<EdgeWrapper> edges;
        }

        /**
         * Wrapper for node data in Cytoscape.js format: {"data": {...}}
         */
        public static class NodeWrapper {
            public Node data;
        }

        /**
         * Wrapper for edge data in Cytoscape.js format: {"data": {...}}
         */
        public static class EdgeWrapper {
            public Edge data;
        }
    }
}
