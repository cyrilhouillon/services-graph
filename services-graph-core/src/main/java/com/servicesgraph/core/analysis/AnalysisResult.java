package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Container for bytecode analysis results.
 *
 * <p>Holds the complete analysis output including:</p>
 * <ul>
 *   <li>The constructed call graph with all nodes and edges</li>
 *   <li>Analysis statistics (class count, method count, edge count)</li>
 *   <li>Warnings for any issues encountered during analysis</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * BytecodeAnalyzer analyzer = new BytecodeAnalyzer();
 * AnalysisResult result = analyzer.analyze(path);
 *
 * // Get the call graph
 * Graph graph = result.getGraph();
 *
 * // Get statistics
 * int classes = result.getClassCount();
 * int methods = result.getMethodCount();
 * int edges = result.getEdgeCount();
 *
 * // Check for warnings
 * if (result.hasWarnings()) {
 *     result.getWarnings().forEach(System.err::println);
 * }
 * }</pre>
 *
 * @see BytecodeAnalyzer
 * @see Graph
 */
public class AnalysisResult {

    private final Graph graph;
    private final int classCount;
    private final List<String> warnings;

    private final int skippedByScopeCount;
    private final int sourceMappedMethodCount;
    private final int springComponentCount;
    private final int injectedFieldCount;
    private final int resolvedCallCount;

    /**
     * Creates a new AnalysisResult.
     *
     * @param graph      the constructed call graph
     * @param classCount the number of classes analyzed
     * @param warnings   list of warning messages for issues encountered
     */
    public AnalysisResult(Graph graph, int classCount, List<String> warnings) {
        this(graph, classCount, warnings, 0, 0, 0, 0, 0);
    }

    /**
     * Creates a new AnalysisResult with scope filtering info.
     *
     * @param graph               the constructed call graph
     * @param classCount          the number of classes analyzed
     * @param warnings            list of warning messages for issues encountered
     * @param skippedByScopeCount the number of classes skipped by scope filter
     * @deprecated Use {@link Builder} instead. This constructor will be removed in a future version.
     */
    @Deprecated
    public AnalysisResult(Graph graph, int classCount, List<String> warnings, int skippedByScopeCount) {
        this(graph, classCount, warnings, skippedByScopeCount, 0, 0, 0, 0);
    }

    /**
     * Creates a new AnalysisResult with scope filtering and source mapping info.
     *
     * @param graph                    the constructed call graph
     * @param classCount               the number of classes analyzed
     * @param warnings                 list of warning messages for issues encountered
     * @param skippedByScopeCount      the number of classes skipped by scope filter
     * @param sourceMappedMethodCount  the number of methods with source line numbers
     * @deprecated Use {@link Builder} instead. This constructor will be removed in a future version.
     */
    @Deprecated
    public AnalysisResult(Graph graph, int classCount, List<String> warnings,
                          int skippedByScopeCount, int sourceMappedMethodCount) {
        this(graph, classCount, warnings, skippedByScopeCount, sourceMappedMethodCount, 0, 0, 0);
    }

    /**
     * Creates a new AnalysisResult with all statistics.
     *
     * @param graph                    the constructed call graph
     * @param classCount               the number of classes analyzed
     * @param warnings                 list of warning messages for issues encountered
     * @param skippedByScopeCount      the number of classes skipped by scope filter
     * @param sourceMappedMethodCount  the number of methods with source line numbers
     * @param springComponentCount     the number of Spring components detected
     * @param injectedFieldCount       the number of injected fields detected
     * @param resolvedCallCount        the number of calls resolved via Spring DI
     */
    public AnalysisResult(Graph graph, int classCount, List<String> warnings,
                          int skippedByScopeCount, int sourceMappedMethodCount,
                          int springComponentCount, int injectedFieldCount, int resolvedCallCount) {
        this.graph = Objects.requireNonNull(graph, "graph must not be null");
        this.classCount = classCount;
        this.warnings = Collections.unmodifiableList(new ArrayList<>(
                warnings != null ? warnings : Collections.emptyList()
        ));
        this.skippedByScopeCount = skippedByScopeCount;
        this.sourceMappedMethodCount = sourceMappedMethodCount;
        this.springComponentCount = springComponentCount;
        this.injectedFieldCount = injectedFieldCount;
        this.resolvedCallCount = resolvedCallCount;
    }

    /**
     * Returns the call graph containing all nodes and edges.
     *
     * @return the call graph
     */
    public Graph getGraph() {
        return graph;
    }

    /**
     * Returns the number of classes that were successfully analyzed.
     *
     * @return the class count
     */
    public int getClassCount() {
        return classCount;
    }

    /**
     * Returns the number of methods found across all analyzed classes.
     *
     * <p>This is equivalent to the node count in the graph.</p>
     *
     * @return the method count
     */
    public int getMethodCount() {
        return graph.getNodeCount();
    }

    /**
     * Returns the number of method call edges in the graph.
     *
     * @return the edge count
     */
    public int getEdgeCount() {
        return graph.getEdgeCount();
    }

    /**
     * Returns the number of use cases discovered during analysis.
     *
     * @return the use case count
     */
    public int getUseCaseCount() {
        return graph.getUseCaseCount();
    }

    /**
     * Returns the number of entry points detected in the graph.
     *
     * <p>Entry points are methods with no incoming calls (no callers) within
     * the analyzed codebase.</p>
     *
     * @return the entry point count
     */
    public int getEntryPointCount() {
        return graph.getMetadata().getEntryPointCount();
    }

    /**
     * Returns the number of output points detected in the graph.
     *
     * <p>Output points are methods from external libraries (no implementation
     * in the analyzed project).</p>
     *
     * @return the output point count
     */
    public int getOutputPointCount() {
        return graph.getMetadata().getOutputPointCount();
    }

    /**
     * Returns the number of classes skipped by scope filter configuration.
     *
     * @return the skipped-by-scope count
     */
    public int getSkippedByScopeCount() {
        return skippedByScopeCount;
    }

    /**
     * Returns the number of methods with source line number mapping.
     *
     * @return the source-mapped method count
     */
    public int getSourceMappedMethodCount() {
        return sourceMappedMethodCount;
    }

    /**
     * Returns the number of Spring component classes detected.
     *
     * @return the Spring component count
     */
    public int getSpringComponentCount() {
        return springComponentCount;
    }

    /**
     * Returns the number of injected fields detected.
     *
     * @return the injected field count
     */
    public int getInjectedFieldCount() {
        return injectedFieldCount;
    }

    /**
     * Returns the number of calls resolved via Spring DI.
     *
     * @return the resolved call count
     */
    public int getResolvedCallCount() {
        return resolvedCallCount;
    }

    /**
     * Returns the list of warning messages.
     *
     * <p>Warnings are generated for non-fatal issues like malformed class files
     * that were skipped during analysis.</p>
     *
     * @return unmodifiable list of warning messages
     */
    public List<String> getWarnings() {
        return warnings;
    }

    /**
     * Returns the number of warnings generated during analysis.
     *
     * @return the warning count
     */
    public int getWarningCount() {
        return warnings.size();
    }

    /**
     * Checks if any warnings were generated during analysis.
     *
     * @return true if there are warnings
     */
    public boolean hasWarnings() {
        return !warnings.isEmpty();
    }

    /**
     * Returns a summary string with key statistics.
     *
     * @return summary string
     */
    public String getSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append(classCount).append(" classes, ");
        sb.append(getMethodCount()).append(" methods, ");
        sb.append(getEdgeCount()).append(" edges, ");
        sb.append(getUseCaseCount()).append(" use cases, ");
        sb.append(getEntryPointCount()).append(" entry points");

        int excluded = graph.getMetadata().getExcludedEntryPointCount();
        int forceIncluded = graph.getMetadata().getForceIncludedEntryPointCount();
        if (excluded > 0 || forceIncluded > 0) {
            sb.append(" (");
            if (excluded > 0) {
                sb.append(excluded).append(" excluded");
            }
            if (excluded > 0 && forceIncluded > 0) {
                sb.append(", ");
            }
            if (forceIncluded > 0) {
                sb.append(forceIncluded).append(" force-included");
            }
            sb.append(")");
        }

        sb.append(", ").append(getOutputPointCount()).append(" output points");

        int excludedOutput = graph.getMetadata().getExcludedOutputPointCount();
        int forceIncludedOutput = graph.getMetadata().getForceIncludedOutputPointCount();
        if (excludedOutput > 0 || forceIncludedOutput > 0) {
            sb.append(" (");
            if (excludedOutput > 0) {
                sb.append(excludedOutput).append(" excluded");
            }
            if (excludedOutput > 0 && forceIncludedOutput > 0) {
                sb.append(", ");
            }
            if (forceIncludedOutput > 0) {
                sb.append(forceIncludedOutput).append(" force-included");
            }
            sb.append(")");
        }

        if (skippedByScopeCount > 0) {
            sb.append(", scope: ").append(classCount).append(" analyzed, ")
              .append(skippedByScopeCount).append(" skipped");
        }

        sb.append(", source mapping: ").append(sourceMappedMethodCount)
          .append(" of ").append(getMethodCount()).append(" methods with line numbers");

        if (springComponentCount > 0) {
            sb.append(", Spring DI: ").append(springComponentCount).append(" components, ")
              .append(injectedFieldCount).append(" injected fields, ")
              .append(resolvedCallCount).append(" resolved calls");
        }

        if (hasWarnings()) {
            sb.append(", ").append(getWarningCount()).append(" warning(s)");
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return "AnalysisResult{" + getSummary() + '}';
    }

    /**
     * Builder for constructing AnalysisResult instances.
     */
    public static class Builder {

        private Graph graph = new Graph();
        private int classCount = 0;
        private int skippedByScopeCount = 0;
        private int sourceMappedMethodCount = 0;
        private int springComponentCount = 0;
        private int injectedFieldCount = 0;
        private int resolvedCallCount = 0;
        private final List<String> warnings = new ArrayList<>();

        /**
         * Sets the graph.
         *
         * @param graph the call graph
         * @return this builder
         */
        public Builder graph(Graph graph) {
            this.graph = graph;
            return this;
        }

        /**
         * Sets the class count.
         *
         * @param classCount number of analyzed classes
         * @return this builder
         */
        public Builder classCount(int classCount) {
            this.classCount = classCount;
            return this;
        }

        /**
         * Increments the class count by one.
         *
         * @return this builder
         */
        public Builder incrementClassCount() {
            this.classCount++;
            return this;
        }

        /**
         * Increments the skipped-by-scope count by one.
         *
         * @return this builder
         */
        public Builder incrementSkippedByScopeCount() {
            this.skippedByScopeCount++;
            return this;
        }

        /**
         * Increments the source-mapped method count by one.
         *
         * @return this builder
         */
        public Builder incrementSourceMappedMethodCount() {
            this.sourceMappedMethodCount++;
            return this;
        }

        /**
         * Sets the Spring component count.
         *
         * @param springComponentCount number of Spring components
         * @return this builder
         */
        public Builder springComponentCount(int springComponentCount) {
            this.springComponentCount = springComponentCount;
            return this;
        }

        /**
         * Sets the injected field count.
         *
         * @param injectedFieldCount number of injected fields
         * @return this builder
         */
        public Builder injectedFieldCount(int injectedFieldCount) {
            this.injectedFieldCount = injectedFieldCount;
            return this;
        }

        /**
         * Sets the resolved call count.
         *
         * @param resolvedCallCount number of calls resolved via Spring DI
         * @return this builder
         */
        public Builder resolvedCallCount(int resolvedCallCount) {
            this.resolvedCallCount = resolvedCallCount;
            return this;
        }

        /**
         * Adds a warning message.
         *
         * @param warning the warning message
         * @return this builder
         */
        public Builder addWarning(String warning) {
            this.warnings.add(warning);
            return this;
        }

        /**
         * Builds the AnalysisResult.
         *
         * @return the constructed AnalysisResult
         */
        public AnalysisResult build() {
            graph.updateMetadataCounts();
            graph.getMetadata().setSkippedByScopeCount(skippedByScopeCount);
            graph.getMetadata().setSourceMappedMethodCount(sourceMappedMethodCount);
            graph.getMetadata().setSpringComponentCount(springComponentCount);
            graph.getMetadata().setInjectedFieldCount(injectedFieldCount);
            graph.getMetadata().setResolvedCallCount(resolvedCallCount);
            return new AnalysisResult(graph, classCount, warnings, skippedByScopeCount,
                    sourceMappedMethodCount, springComponentCount, injectedFieldCount, resolvedCallCount);
        }
    }

    /**
     * Creates a new builder.
     *
     * @return a new Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }
}
