package com.servicesgraph.cli.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception thrown when no graph has been loaded.
 *
 * <p>This exception is thrown when the API is accessed but no graph file
 * has been analyzed yet. The user should run {@code sg analyze} first.</p>
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class GraphNotFoundException extends RuntimeException {

    /**
     * Creates a new GraphNotFoundException with the specified message.
     *
     * @param message the error message
     */
    public GraphNotFoundException(String message) {
        super(message);
    }
}
