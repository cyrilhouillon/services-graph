package com.servicesgraph.core.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents the complete call graph of an analyzed codebase.
 *
 * <p>The Graph is the central data structure of services-graph, containing all
 * nodes (methods), edges (call relationships), and use case associations.</p>
 *
 * <h2>Graph Structure</h2>
 * <ul>
 *   <li><strong>nodes</strong>: Map of node ID to Node, representing methods</li>
 *   <li><strong>edges</strong>: List of edges representing call relationships</li>
 *   <li><strong>useCases</strong>: Map of use case ID to UseCase metadata</li>
 *   <li><strong>metadata</strong>: Graph-level metadata (project name, analysis timestamp)</li>
 * </ul>
 *
 * <h2>JSON Serialization (Cytoscape.js Format)</h2>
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
 * @see Node
 * @see Edge
 * @see UseCase
 * @see GraphMetadata
 */
@JsonPropertyOrder({"elements", "useCases", "metadata"})
public class Graph {

    private final Map<String, Node> nodes;
    private final List<Edge> edges;
    private final Map<String, UseCase> useCases;
    private GraphMetadata metadata;

    // Indexes for efficient lookups
    @JsonIgnore
    private final Map<String, List<Edge>> outgoingEdgesIndex;
    @JsonIgnore
    private final Map<String, List<Edge>> incomingEdgesIndex;
    @JsonIgnore
    private final Map<String, Set<String>> useCaseToNodeIdsIndex;

    /**
     * Creates a new empty Graph.
     */
    public Graph() {
        this.nodes = new LinkedHashMap<>();
        this.edges = new ArrayList<>();
        this.useCases = new LinkedHashMap<>();
        this.outgoingEdgesIndex = new HashMap<>();
        this.incomingEdgesIndex = new HashMap<>();
        this.useCaseToNodeIdsIndex = new HashMap<>();
        this.metadata = new GraphMetadata();
    }

    // ========== Node Operations ==========

    /**
     * Adds a node to the graph.
     *
     * @param node the node to add
     * @throws IllegalArgumentException if a node with the same ID already exists
     */
    public void addNode(Node node) {
        Objects.requireNonNull(node, "node must not be null");
        if (nodes.containsKey(node.getId())) {
            throw new IllegalArgumentException("Node with ID '" + node.getId() + "' already exists");
        }
        nodes.put(node.getId(), node);

        // Update use case index for O(1) lookups
        for (String useCaseId : node.getUseCases()) {
            useCaseToNodeIdsIndex.computeIfAbsent(useCaseId, k -> new HashSet<>()).add(node.getId());
        }
    }

    /**
     * Associates a node with a use case.
     *
     * <p>This method should be used instead of directly calling node.addUseCase()
     * when the node is already in the graph, to maintain index consistency.</p>
     *
     * @param nodeId    the node ID
     * @param useCaseId the use case ID to associate
     * @throws IllegalArgumentException if the node doesn't exist
     */
    public void associateNodeWithUseCase(String nodeId, String useCaseId) {
        Node node = nodes.get(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("Node with ID '" + nodeId + "' does not exist");
        }
        node.addUseCase(useCaseId);
        useCaseToNodeIdsIndex.computeIfAbsent(useCaseId, k -> new HashSet<>()).add(nodeId);
    }

    /**
     * Gets a node by its ID.
     *
     * @param id the node ID
     * @return an Optional containing the node, or empty if not found
     */
    public Optional<Node> getNode(String id) {
        return Optional.ofNullable(nodes.get(id));
    }

    /**
     * Checks if a node with the given ID exists.
     *
     * @param id the node ID
     * @return true if the node exists
     */
    public boolean containsNode(String id) {
        return nodes.containsKey(id);
    }

    /**
     * Returns all nodes in the graph.
     *
     * @return an unmodifiable collection of nodes
     */
    @JsonIgnore
    public Collection<Node> getNodes() {
        return Collections.unmodifiableCollection(nodes.values());
    }

    /**
     * Returns the number of nodes in the graph.
     *
     * @return the node count
     */
    @JsonIgnore
    public int getNodeCount() {
        return nodes.size();
    }

    // ========== Edge Operations ==========

    /**
     * Adds an edge to the graph.
     *
     * @param edge the edge to add
     * @throws IllegalArgumentException if the source or target node doesn't exist
     */
    public void addEdge(Edge edge) {
        Objects.requireNonNull(edge, "edge must not be null");

        if (!nodes.containsKey(edge.getSource())) {
            throw new IllegalArgumentException("Source node '" + edge.getSource() + "' does not exist");
        }
        if (!nodes.containsKey(edge.getTarget())) {
            throw new IllegalArgumentException("Target node '" + edge.getTarget() + "' does not exist");
        }

        edges.add(edge);

        // Update indexes
        outgoingEdgesIndex.computeIfAbsent(edge.getSource(), k -> new ArrayList<>()).add(edge);
        incomingEdgesIndex.computeIfAbsent(edge.getTarget(), k -> new ArrayList<>()).add(edge);
    }

    /**
     * Removes an edge from the graph by its ID.
     *
     * <p>Removes the edge from the main list and updates both the outgoing
     * and incoming edge indexes. If no edge with the given ID exists,
     * this method does nothing.</p>
     *
     * @param edgeId the ID of the edge to remove
     * @return true if an edge was removed, false if no edge with that ID exists
     */
    public boolean removeEdge(String edgeId) {
        Edge toRemove = null;
        for (Edge edge : edges) {
            if (edge.getId().equals(edgeId)) {
                toRemove = edge;
                break;
            }
        }
        if (toRemove == null) {
            return false;
        }
        edges.remove(toRemove);

        // Update indexes
        List<Edge> outgoing = outgoingEdgesIndex.get(toRemove.getSource());
        if (outgoing != null) {
            outgoing.remove(toRemove);
        }
        List<Edge> incoming = incomingEdgesIndex.get(toRemove.getTarget());
        if (incoming != null) {
            incoming.remove(toRemove);
        }
        return true;
    }

    /**
     * Removes multiple edges from the graph in a single pass.
     *
     * <p>More efficient than calling {@link #removeEdge(String)} repeatedly,
     * as this performs a single O(n) scan of the edge list instead of O(n*k)
     * where k is the number of edges to remove.</p>
     *
     * @param edgeIds the set of edge IDs to remove
     * @return the number of edges actually removed
     */
    public int removeEdges(Set<String> edgeIds) {
        if (edgeIds == null || edgeIds.isEmpty()) {
            return 0;
        }
        int removed = 0;
        Iterator<Edge> it = edges.iterator();
        while (it.hasNext()) {
            Edge edge = it.next();
            if (edgeIds.contains(edge.getId())) {
                it.remove();
                // Update indexes
                List<Edge> outgoing = outgoingEdgesIndex.get(edge.getSource());
                if (outgoing != null) {
                    outgoing.remove(edge);
                }
                List<Edge> incoming = incomingEdgesIndex.get(edge.getTarget());
                if (incoming != null) {
                    incoming.remove(edge);
                }
                removed++;
            }
        }
        return removed;
    }

    /**
     * Returns all edges in the graph.
     *
     * @return an unmodifiable list of edges
     */
    @JsonIgnore
    public List<Edge> getEdges() {
        return Collections.unmodifiableList(edges);
    }

    /**
     * Returns all outgoing edges from a node (calls made by this node).
     *
     * @param nodeId the source node ID
     * @return list of outgoing edges
     */
    public List<Edge> getOutgoingEdges(String nodeId) {
        List<Edge> result = outgoingEdgesIndex.get(nodeId);
        return result != null ? Collections.unmodifiableList(result) : Collections.emptyList();
    }

    /**
     * Returns all incoming edges to a node (calls to this node).
     *
     * @param nodeId the target node ID
     * @return list of incoming edges
     */
    public List<Edge> getIncomingEdges(String nodeId) {
        List<Edge> result = incomingEdgesIndex.get(nodeId);
        return result != null ? Collections.unmodifiableList(result) : Collections.emptyList();
    }

    /**
     * Returns the number of edges in the graph.
     *
     * @return the edge count
     */
    @JsonIgnore
    public int getEdgeCount() {
        return edges.size();
    }

    // ========== UseCase Operations ==========

    /**
     * Adds or updates a use case.
     *
     * @param useCase the use case to add
     */
    public void addUseCase(UseCase useCase) {
        Objects.requireNonNull(useCase, "useCase must not be null");
        useCases.put(useCase.getId(), useCase);
    }

    /**
     * Gets a use case by its ID.
     *
     * @param id the use case ID
     * @return an Optional containing the use case, or empty if not found
     */
    public Optional<UseCase> getUseCase(String id) {
        return Optional.ofNullable(useCases.get(id));
    }

    /**
     * Returns all use cases in the graph.
     *
     * @return an unmodifiable collection of use cases
     */
    @JsonIgnore
    public Collection<UseCase> getUseCases() {
        return Collections.unmodifiableCollection(useCases.values());
    }

    /**
     * Returns use cases for JSON serialization.
     *
     * @return list of use cases for JSON output
     */
    @JsonProperty("useCases")
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public List<UseCase> getUseCasesForJson() {
        return new ArrayList<>(useCases.values());
    }

    /**
     * Returns all nodes belonging to a specific use case.
     *
     * <p>This operation is O(k) where k is the number of nodes in the use case,
     * thanks to the internal index.</p>
     *
     * @param useCaseId the use case ID
     * @return set of nodes belonging to the use case
     */
    public Set<Node> getNodesByUseCase(String useCaseId) {
        Set<String> nodeIds = useCaseToNodeIdsIndex.get(useCaseId);
        if (nodeIds == null || nodeIds.isEmpty()) {
            return Collections.emptySet();
        }
        return nodeIds.stream()
                .map(nodes::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    /**
     * Returns the number of use cases in the graph.
     *
     * @return the use case count
     */
    @JsonIgnore
    public int getUseCaseCount() {
        return useCases.size();
    }

    // ========== Metadata ==========

    @JsonProperty("metadata")
    public GraphMetadata getMetadata() {
        return metadata;
    }

    public void setMetadata(GraphMetadata metadata) {
        this.metadata = metadata != null ? metadata : new GraphMetadata();
    }

    /**
     * Updates metadata counts from current graph state.
     */
    public void updateMetadataCounts() {
        metadata.setNodeCount(nodes.size());
        metadata.setEdgeCount(edges.size());
        metadata.setUseCaseCount(useCases.size());
    }

    // ========== JSON Serialization (Cytoscape.js Format) ==========

    /**
     * Returns the elements object for Cytoscape.js serialization.
     *
     * @return the elements containing wrapped nodes and edges
     */
    @JsonProperty("elements")
    public Elements getElements() {
        List<NodeWrapper> wrappedNodes = nodes.values().stream()
                .map(NodeWrapper::new)
                .collect(Collectors.toList());
        List<EdgeWrapper> wrappedEdges = edges.stream()
                .map(EdgeWrapper::new)
                .collect(Collectors.toList());
        return new Elements(wrappedNodes, wrappedEdges);
    }

    /**
     * Wrapper record for Cytoscape.js elements structure.
     */
    public record Elements(
            @JsonProperty("nodes") List<NodeWrapper> nodes,
            @JsonProperty("edges") List<EdgeWrapper> edges
    ) {}

    /**
     * Wrapper record for Cytoscape.js node format: {"data": {...}}
     */
    public record NodeWrapper(@JsonProperty("data") Node data) {}

    /**
     * Wrapper record for Cytoscape.js edge format: {"data": {...}}
     */
    public record EdgeWrapper(@JsonProperty("data") Edge data) {}

    // ========== Index Rebuilding (for deserialization) ==========

    /**
     * Rebuilds all internal indexes from the current nodes and edges.
     *
     * <p>This method should be called after deserializing a graph from JSON,
     * as the indexes are transient and not serialized. It rebuilds:</p>
     * <ul>
     *   <li>outgoingEdgesIndex - for efficient getOutgoingEdges()</li>
     *   <li>incomingEdgesIndex - for efficient getIncomingEdges()</li>
     *   <li>useCaseToNodeIdsIndex - for efficient getNodesByUseCase()</li>
     * </ul>
     *
     * <p>Note: This method does NOT validate edge source/target node existence,
     * as deserialized data is assumed to be consistent.</p>
     */
    public void rebuildIndexes() {
        outgoingEdgesIndex.clear();
        incomingEdgesIndex.clear();
        useCaseToNodeIdsIndex.clear();

        for (Edge edge : edges) {
            outgoingEdgesIndex.computeIfAbsent(edge.getSource(), k -> new ArrayList<>()).add(edge);
            incomingEdgesIndex.computeIfAbsent(edge.getTarget(), k -> new ArrayList<>()).add(edge);
        }

        for (Node node : nodes.values()) {
            for (String useCaseName : node.getUseCases()) {
                useCaseToNodeIdsIndex.computeIfAbsent(useCaseName, k -> new HashSet<>()).add(node.getId());
            }
        }
    }

    /**
     * Adds a node without validation, for use during deserialization.
     *
     * <p>Unlike {@link #addNode(Node)}, this method does not throw if a node
     * with the same ID already exists (last one wins) and does not update indexes.
     * Call {@link #rebuildIndexes()} after all nodes and edges are added.</p>
     *
     * @param node the node to add
     */
    public void addNodeInternal(Node node) {
        if (node != null) {
            nodes.put(node.getId(), node);
        }
    }

    /**
     * Adds an edge without validation, for use during deserialization.
     *
     * <p>Unlike {@link #addEdge(Edge)}, this method does not validate that
     * source/target nodes exist and does not update indexes.
     * Call {@link #rebuildIndexes()} after all nodes and edges are added.</p>
     *
     * @param edge the edge to add
     */
    public void addEdgeInternal(Edge edge) {
        if (edge != null) {
            edges.add(edge);
        }
    }

    @Override
    public String toString() {
        return "Graph{" +
                "nodes=" + nodes.size() +
                ", edges=" + edges.size() +
                ", useCases=" + useCases.size() +
                '}';
    }
}
