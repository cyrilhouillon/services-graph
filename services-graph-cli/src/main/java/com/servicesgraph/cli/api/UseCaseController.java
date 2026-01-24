package com.servicesgraph.cli.api;

import com.servicesgraph.cli.api.dto.UseCaseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for use case data access.
 *
 * <p>Provides the {@code GET /api/usecases} endpoint that returns all
 * annotated use cases with their entry points and node counts.</p>
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Use Cases", description = "Use case endpoints")
public class UseCaseController {

    private final GraphService graphService;

    /**
     * Creates a new UseCaseController.
     *
     * @param graphService the graph service for data access
     */
    public UseCaseController(GraphService graphService) {
        this.graphService = graphService;
    }

    /**
     * Returns all annotated use cases.
     *
     * <p>Use cases are sorted alphabetically by ID.</p>
     *
     * @return list of use cases with id, entry point, and node count
     * @throws GraphNotFoundException if no graph has been loaded
     */
    @GetMapping(value = "/usecases", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Get all use cases",
            description = "Returns all annotated use cases sorted alphabetically by ID"
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Use cases returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = UseCaseDto.class))
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "No graph loaded - run 'sg analyze' first",
                    content = @Content
            )
    })
    public List<UseCaseDto> getUseCases() {
        return graphService.getUseCases();
    }
}
