package com.servicesgraph.cli.api;

import com.servicesgraph.cli.api.dto.UseCaseDto;
import com.servicesgraph.core.model.Graph;

import java.util.List;

/**
 * Service interface for loading and accessing graph data.
 *
 * <p>This service manages the in-memory graph cache and provides access
 * to graph data and use cases for the REST API.</p>
 */
public interface GraphService {

    /**
     * Returns the loaded graph.
     *
     * @return the loaded graph
     * @throws GraphNotFoundException if no graph file exists
     */
    Graph getGraph();

    /**
     * Returns all use cases extracted from the graph.
     *
     * <p>Use cases are sorted alphabetically by ID.</p>
     *
     * @return list of use case DTOs sorted by ID
     * @throws GraphNotFoundException if no graph file exists
     */
    List<UseCaseDto> getUseCases();
}
