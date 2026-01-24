package com.servicesgraph.cli.api;

import com.servicesgraph.core.model.Graph;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for graph data access.
 *
 * <p>Provides the {@code GET /api/graph} endpoint that returns the full
 * dependency graph in Cytoscape.js format for visualization.</p>
 *
 * <p>Per ADR-016, the response is the native Cytoscape.js format with
 * no additional wrappers.</p>
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Graph", description = "Graph data endpoints")
public class GraphController {

    private final GraphService graphService;

    /**
     * Creates a new GraphController.
     *
     * @param graphService the graph service for data access
     */
    public GraphController(GraphService graphService) {
        this.graphService = graphService;
    }

    /**
     * Returns the full dependency graph in Cytoscape.js format.
     *
     * @return the graph with nodes, edges, and metadata
     * @throws GraphNotFoundException if no graph has been loaded
     */
    @GetMapping(value = "/graph", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get dependency graph",
            description = "Returns the full dependency graph in Cytoscape.js format for visualization"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Graph returned successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Graph.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No graph loaded - run 'sg analyze' first",
                    content = @Content
            )
    })
    public Graph getGraph() {
        return graphService.getGraph();
    }
}
