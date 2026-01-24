package com.servicesgraph.cli.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Data transfer object for use case information.
 *
 * <p>Represents a use case with its associated entry point and node count,
 * used by the {@code /api/usecases} endpoint.</p>
 *
 * @param id         the use case identifier
 * @param entryPoint the fully qualified name of the entry point method
 * @param nodeCount  the number of nodes associated with this use case
 */
@Schema(description = "Use case information with entry point and node count")
public record UseCaseDto(
        @Schema(description = "Use case identifier", example = "OrderCreation")
        String id,

        @Schema(description = "Fully qualified entry point method", example = "com.example.OrderController.create")
        String entryPoint,

        @Schema(description = "Number of nodes in this use case", example = "42")
        int nodeCount
) {}
