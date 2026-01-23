package com.servicesgraph.core.model;

/**
 * Represents the type of a node in the call graph.
 *
 * <p>Each node in the graph represents a method, but methods can serve different
 * roles in the application architecture:</p>
 *
 * <ul>
 *   <li>{@link #METHOD} - A regular method in the codebase</li>
 *   <li>{@link #ENTRY_POINT} - A method that serves as an entry point (e.g., REST controller, message listener)</li>
 *   <li>{@link #OUTPUT_POINT} - A method that calls external systems (e.g., database, HTTP client)</li>
 * </ul>
 *
 * @see Node
 */
public enum NodeType {

    /**
     * A regular method in the codebase.
     * This is the default type for nodes.
     */
    METHOD,

    /**
     * An entry point method - a method that can be called from outside the application.
     * Examples include REST controllers, SOAP endpoints, message listeners, scheduled tasks.
     */
    ENTRY_POINT,

    /**
     * An output point method - a method that calls external systems.
     * Examples include database calls, HTTP clients, message producers, file system operations.
     */
    OUTPUT_POINT
}
