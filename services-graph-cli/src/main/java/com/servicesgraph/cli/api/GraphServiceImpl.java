package com.servicesgraph.cli.api;

import com.servicesgraph.cli.api.dto.UseCaseDto;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.UseCase;
import com.servicesgraph.core.store.GraphStore;
import com.servicesgraph.core.store.JsonGraphStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/**
 * Default implementation of GraphService.
 *
 * <p>Per ADR-015, the graph is loaded once and cached in memory for
 * instant responses.</p>
 */
@Service
public class GraphServiceImpl implements GraphService {

    private static final Logger log = LoggerFactory.getLogger(GraphServiceImpl.class);

    private final GraphStore graphStore;
    private volatile Graph cachedGraph;
    private final Object cacheLock = new Object();

    @Value("${services-graph.graph-file:services-graph.json}")
    private String graphFilePath;

    /**
     * Creates a new GraphServiceImpl with default JsonGraphStore.
     */
    public GraphServiceImpl() {
        this.graphStore = new JsonGraphStore();
    }

    /**
     * Creates a new GraphServiceImpl with custom GraphStore.
     *
     * @param graphStore the graph store to use for loading graphs
     */
    public GraphServiceImpl(GraphStore graphStore) {
        this.graphStore = graphStore;
    }

    @Override
    public Graph getGraph() {
        Graph graph = cachedGraph;
        if (graph == null) {
            synchronized (cacheLock) {
                graph = cachedGraph;
                if (graph == null) {
                    loadGraph();
                    graph = cachedGraph;
                }
            }
        }
        return graph;
    }

    @Override
    public List<UseCaseDto> getUseCases() {
        Graph graph = getGraph();
        return graph.getUseCases().stream()
                .map(this::toUseCaseDto)
                .sorted(Comparator.comparing(UseCaseDto::id))
                .toList();
    }

    /**
     * Loads the graph from the configured file path.
     *
     * @throws GraphNotFoundException if the file does not exist
     */
    private void loadGraph() {
        Path path = Path.of(graphFilePath);
        log.info("Loading graph from: {}", path.toAbsolutePath());

        if (!Files.exists(path)) {
            log.warn("Graph file not found: {}", path.toAbsolutePath());
            throw new GraphNotFoundException("No graph loaded. Run 'sg analyze' first.");
        }

        try {
            cachedGraph = graphStore.load(path);
            log.info("Graph loaded successfully: {} nodes, {} edges, {} use cases",
                    cachedGraph.getNodeCount(),
                    cachedGraph.getEdgeCount(),
                    cachedGraph.getUseCaseCount());
        } catch (IOException e) {
            log.error("Failed to load graph file: {}", e.getMessage(), e);
            throw new InvalidGraphFileException("Invalid graph file format: " + e.getMessage(), e);
        }
    }

    /**
     * Converts a UseCase model to UseCaseDto.
     *
     * @param useCase the use case model
     * @return the DTO representation
     */
    private UseCaseDto toUseCaseDto(UseCase useCase) {
        return new UseCaseDto(
                useCase.getId(),
                useCase.getEntryPointId(),
                useCase.getNodeCount()
        );
    }

    /**
     * Clears the cached graph, forcing a reload on next access.
     *
     * <p>This method is primarily for testing purposes.</p>
     */
    public void clearCache() {
        synchronized (cacheLock) {
            cachedGraph = null;
        }
    }

    /**
     * Sets the graph file path.
     *
     * <p>This method is primarily for testing purposes.</p>
     *
     * @param graphFilePath the path to the graph file
     */
    public void setGraphFilePath(String graphFilePath) {
        this.graphFilePath = graphFilePath;
    }
}
