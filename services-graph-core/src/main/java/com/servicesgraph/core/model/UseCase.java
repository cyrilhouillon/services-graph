package com.servicesgraph.core.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Represents a use case that groups related methods in the call graph.
 *
 * <p>A use case is a functional unit of the application (e.g., "OrderCreation",
 * "UserAuthentication") that groups together the methods involved in that
 * functionality.</p>
 *
 * <h2>Use Case Structure</h2>
 * <ul>
 *   <li><strong>id</strong>: Unique identifier for the use case</li>
 *   <li><strong>name</strong>: Human-readable name (may differ from id)</li>
 *   <li><strong>entryPointId</strong>: The primary entry point node for this use case</li>
 *   <li><strong>nodeIds</strong>: Set of all node IDs belonging to this use case</li>
 * </ul>
 *
 * <h2>JSON Serialization</h2>
 * <pre>{@code
 * {
 *   "id": "OrderCreation",
 *   "name": "Order Creation",
 *   "entryPointId": "com.example.OrderController.createOrder(Lcom/example/OrderRequest;)V",
 *   "nodeCount": 15
 * }
 * }</pre>
 *
 * @see Node
 * @see Graph
 */
@JsonPropertyOrder({"id", "name", "entryPointId", "nodeIds", "nodeCount"})
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class UseCase {

    private final String id;
    private String name;
    private String entryPointId;
    private final Set<String> nodeIds;

    /**
     * Creates a new UseCase with the specified ID.
     *
     * @param id the unique identifier for this use case
     */
    public UseCase(String id) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = id; // Default name to id
        this.nodeIds = new HashSet<>();
    }

    /**
     * Creates a new UseCase with the specified ID and name.
     *
     * @param id   the unique identifier for this use case
     * @param name the human-readable name
     */
    public UseCase(String id, String name) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = name != null ? name : id;
        this.nodeIds = new HashSet<>();
    }

    /**
     * Jackson deserialization constructor.
     *
     * @param id           the unique identifier
     * @param name         the human-readable name
     * @param entryPointId the entry point node ID (optional)
     * @param nodeIds      the set of node IDs (optional, ignored - rebuilt from nodes)
     */
    @JsonCreator
    public UseCase(
            @JsonProperty("id") String id,
            @JsonProperty("name") String name,
            @JsonProperty("entryPointId") String entryPointId,
            @JsonProperty("nodeIds") Set<String> nodeIds) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = name != null ? name : id;
        this.entryPointId = entryPointId;
        // nodeIds are rebuilt from nodes during load, but accept if provided
        this.nodeIds = nodeIds != null ? new HashSet<>(nodeIds) : new HashSet<>();
    }

    // Getters and Setters

    @JsonProperty("id")
    public String getId() {
        return id;
    }

    @JsonProperty("name")
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : id;
    }

    @JsonProperty("entryPointId")
    public String getEntryPointId() {
        return entryPointId;
    }

    public void setEntryPointId(String entryPointId) {
        this.entryPointId = entryPointId;
    }

    /**
     * Returns an unmodifiable view of the node IDs belonging to this use case.
     *
     * @return set of node IDs
     */
    @JsonProperty("nodeIds")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public Set<String> getNodeIds() {
        return Collections.unmodifiableSet(nodeIds);
    }

    /**
     * Adds a node ID to this use case.
     *
     * @param nodeId the node ID to add
     */
    public void addNodeId(String nodeId) {
        if (nodeId != null) {
            nodeIds.add(nodeId);
        }
    }

    /**
     * Removes a node ID from this use case.
     *
     * @param nodeId the node ID to remove
     * @return true if the node was removed
     */
    public boolean removeNodeId(String nodeId) {
        return nodeIds.remove(nodeId);
    }

    /**
     * Checks if this use case contains the specified node.
     *
     * @param nodeId the node ID to check
     * @return true if the node belongs to this use case
     */
    public boolean containsNode(String nodeId) {
        return nodeIds.contains(nodeId);
    }

    /**
     * Returns the number of nodes in this use case.
     *
     * @return the node count
     */
    @JsonProperty("nodeCount")
    public int getNodeCount() {
        return nodeIds.size();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UseCase useCase = (UseCase) o;
        return Objects.equals(id, useCase.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "UseCase{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", nodeCount=" + nodeIds.size() +
                '}';
    }
}
