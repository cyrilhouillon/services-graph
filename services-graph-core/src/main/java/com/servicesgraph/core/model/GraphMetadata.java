package com.servicesgraph.core.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.time.Instant;
import java.util.Objects;

/**
 * Metadata about a call graph analysis.
 *
 * <p>Contains information about the analyzed project and the analysis results,
 * including timestamps and counts.</p>
 *
 * <h2>JSON Serialization</h2>
 * <pre>{@code
 * {
 *   "projectName": "my-project",
 *   "analyzedAt": "2026-01-23T14:30:00Z",
 *   "nodeCount": 42,
 *   "edgeCount": 67,
 *   "useCaseCount": 5,
 *   "entryPointCount": 8,
 *   "excludedEntryPointCount": 2,
 *   "forceIncludedEntryPointCount": 1,
 *   "outputPointCount": 12,
 *   "excludedOutputPointCount": 3,
 *   "forceIncludedOutputPointCount": 0,
 *   "skippedByScopeCount": 15,
 *   "sourceMappedMethodCount": 38
 * }
 * }</pre>
 *
 * <p>Fields {@code excludedEntryPointCount}, {@code forceIncludedEntryPointCount},
 * {@code excludedOutputPointCount}, {@code forceIncludedOutputPointCount},
 * and {@code skippedByScopeCount}
 * are only included when non-zero (configured detection/scope rules).</p>
 *
 * @see Graph
 */
@JsonPropertyOrder({"projectName", "analyzedAt", "nodeCount", "edgeCount", "useCaseCount", "entryPointCount",
        "excludedEntryPointCount", "forceIncludedEntryPointCount", "outputPointCount",
        "excludedOutputPointCount", "forceIncludedOutputPointCount", "skippedByScopeCount",
        "sourceMappedMethodCount", "springComponentCount", "injectedFieldCount", "resolvedCallCount"})
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GraphMetadata {

    private String projectName;
    private Instant analyzedAt;
    private int nodeCount;
    private int edgeCount;
    private int useCaseCount;
    private int entryPointCount;
    private int excludedEntryPointCount;
    private int forceIncludedEntryPointCount;
    private int outputPointCount;
    private int excludedOutputPointCount;
    private int forceIncludedOutputPointCount;
    private int skippedByScopeCount;
    private int sourceMappedMethodCount;
    private int springComponentCount;
    private int injectedFieldCount;
    private int resolvedCallCount;

    /**
     * Creates a new GraphMetadata with default values.
     */
    public GraphMetadata() {
        this.analyzedAt = Instant.now();
    }

    /**
     * Creates a new GraphMetadata with the specified project name.
     *
     * @param projectName the project name
     */
    public GraphMetadata(String projectName) {
        this.projectName = projectName;
        this.analyzedAt = Instant.now();
    }

    /**
     * Creates GraphMetadata from a Graph, computing counts automatically.
     *
     * @param projectName the project name
     * @param graph       the graph to compute counts from
     * @return the metadata instance
     */
    public static GraphMetadata fromGraph(String projectName, Graph graph) {
        GraphMetadata metadata = new GraphMetadata(projectName);
        metadata.setNodeCount(graph.getNodeCount());
        metadata.setEdgeCount(graph.getEdgeCount());
        metadata.setUseCaseCount(graph.getUseCaseCount());
        return metadata;
    }

    // Getters and Setters

    @JsonProperty("projectName")
    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    @JsonProperty("analyzedAt")
    public Instant getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(Instant analyzedAt) {
        this.analyzedAt = analyzedAt;
    }

    @JsonProperty("nodeCount")
    public int getNodeCount() {
        return nodeCount;
    }

    public void setNodeCount(int nodeCount) {
        this.nodeCount = nodeCount;
    }

    @JsonProperty("edgeCount")
    public int getEdgeCount() {
        return edgeCount;
    }

    public void setEdgeCount(int edgeCount) {
        this.edgeCount = edgeCount;
    }

    @JsonProperty("useCaseCount")
    public int getUseCaseCount() {
        return useCaseCount;
    }

    public void setUseCaseCount(int useCaseCount) {
        this.useCaseCount = useCaseCount;
    }

    /**
     * Returns the number of entry points in the graph.
     *
     * @return the entry point count
     */
    @JsonProperty("entryPointCount")
    public int getEntryPointCount() {
        return entryPointCount;
    }

    /**
     * Sets the entry point count.
     *
     * @param entryPointCount the entry point count
     */
    public void setEntryPointCount(int entryPointCount) {
        this.entryPointCount = entryPointCount;
    }

    /**
     * Returns the number of entry points excluded by configuration patterns.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("excludedEntryPointCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getExcludedEntryPointCount() {
        return excludedEntryPointCount;
    }

    public void setExcludedEntryPointCount(int excludedEntryPointCount) {
        this.excludedEntryPointCount = excludedEntryPointCount;
    }

    /**
     * Returns the number of entry points force-included by configuration patterns.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("forceIncludedEntryPointCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getForceIncludedEntryPointCount() {
        return forceIncludedEntryPointCount;
    }

    public void setForceIncludedEntryPointCount(int forceIncludedEntryPointCount) {
        this.forceIncludedEntryPointCount = forceIncludedEntryPointCount;
    }

    /**
     * Returns the number of output points in the graph.
     * Output points are methods from external libraries (no implementation in the project).
     *
     * @return the output point count
     */
    @JsonProperty("outputPointCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getOutputPointCount() {
        return outputPointCount;
    }

    /**
     * Sets the output point count.
     *
     * @param outputPointCount the output point count
     */
    public void setOutputPointCount(int outputPointCount) {
        this.outputPointCount = outputPointCount;
    }

    /**
     * Returns the number of output points excluded by configuration patterns.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("excludedOutputPointCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getExcludedOutputPointCount() {
        return excludedOutputPointCount;
    }

    public void setExcludedOutputPointCount(int excludedOutputPointCount) {
        this.excludedOutputPointCount = excludedOutputPointCount;
    }

    /**
     * Returns the number of output points force-included by configuration patterns.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("forceIncludedOutputPointCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getForceIncludedOutputPointCount() {
        return forceIncludedOutputPointCount;
    }

    public void setForceIncludedOutputPointCount(int forceIncludedOutputPointCount) {
        this.forceIncludedOutputPointCount = forceIncludedOutputPointCount;
    }

    /**
     * Returns the number of classes skipped by analysis scope filter.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("skippedByScopeCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getSkippedByScopeCount() {
        return skippedByScopeCount;
    }

    public void setSkippedByScopeCount(int skippedByScopeCount) {
        this.skippedByScopeCount = skippedByScopeCount;
    }

    /**
     * Returns the number of methods with source line number mapping.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("sourceMappedMethodCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getSourceMappedMethodCount() {
        return sourceMappedMethodCount;
    }

    public void setSourceMappedMethodCount(int sourceMappedMethodCount) {
        this.sourceMappedMethodCount = sourceMappedMethodCount;
    }

    /**
     * Returns the number of Spring component classes detected.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("springComponentCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getSpringComponentCount() {
        return springComponentCount;
    }

    public void setSpringComponentCount(int springComponentCount) {
        this.springComponentCount = springComponentCount;
    }

    /**
     * Returns the number of injected fields detected.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("injectedFieldCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getInjectedFieldCount() {
        return injectedFieldCount;
    }

    public void setInjectedFieldCount(int injectedFieldCount) {
        this.injectedFieldCount = injectedFieldCount;
    }

    /**
     * Returns the number of calls resolved via Spring DI.
     * Only included in JSON when non-zero.
     */
    @JsonProperty("resolvedCallCount")
    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    public int getResolvedCallCount() {
        return resolvedCallCount;
    }

    public void setResolvedCallCount(int resolvedCallCount) {
        this.resolvedCallCount = resolvedCallCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GraphMetadata that = (GraphMetadata) o;
        return nodeCount == that.nodeCount &&
                edgeCount == that.edgeCount &&
                useCaseCount == that.useCaseCount &&
                entryPointCount == that.entryPointCount &&
                excludedEntryPointCount == that.excludedEntryPointCount &&
                forceIncludedEntryPointCount == that.forceIncludedEntryPointCount &&
                outputPointCount == that.outputPointCount &&
                excludedOutputPointCount == that.excludedOutputPointCount &&
                forceIncludedOutputPointCount == that.forceIncludedOutputPointCount &&
                skippedByScopeCount == that.skippedByScopeCount &&
                sourceMappedMethodCount == that.sourceMappedMethodCount &&
                springComponentCount == that.springComponentCount &&
                injectedFieldCount == that.injectedFieldCount &&
                resolvedCallCount == that.resolvedCallCount &&
                Objects.equals(projectName, that.projectName) &&
                Objects.equals(analyzedAt, that.analyzedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(projectName, analyzedAt, nodeCount, edgeCount, useCaseCount,
                entryPointCount, excludedEntryPointCount, forceIncludedEntryPointCount,
                outputPointCount, excludedOutputPointCount, forceIncludedOutputPointCount,
                skippedByScopeCount, sourceMappedMethodCount,
                springComponentCount, injectedFieldCount, resolvedCallCount);
    }

    @Override
    public String toString() {
        return "GraphMetadata{" +
                "projectName='" + projectName + '\'' +
                ", analyzedAt=" + analyzedAt +
                ", nodeCount=" + nodeCount +
                ", edgeCount=" + edgeCount +
                ", useCaseCount=" + useCaseCount +
                ", entryPointCount=" + entryPointCount +
                ", excludedEntryPointCount=" + excludedEntryPointCount +
                ", forceIncludedEntryPointCount=" + forceIncludedEntryPointCount +
                ", outputPointCount=" + outputPointCount +
                ", excludedOutputPointCount=" + excludedOutputPointCount +
                ", forceIncludedOutputPointCount=" + forceIncludedOutputPointCount +
                ", skippedByScopeCount=" + skippedByScopeCount +
                ", sourceMappedMethodCount=" + sourceMappedMethodCount +
                ", springComponentCount=" + springComponentCount +
                ", injectedFieldCount=" + injectedFieldCount +
                ", resolvedCallCount=" + resolvedCallCount +
                '}';
    }
}
