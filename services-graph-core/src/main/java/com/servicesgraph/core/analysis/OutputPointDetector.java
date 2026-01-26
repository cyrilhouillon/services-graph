package com.servicesgraph.core.analysis;

import com.servicesgraph.core.config.AnalysisConfig.OutputPointConfig;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Detects output point candidates in a call graph.
 *
 * <p>Output points are methods from external libraries that have no implementation
 * in the analyzed project. They represent external dependencies and side effects
 * (database calls, HTTP requests, message publishing, etc.).</p>
 *
 * <h2>Detection Strategy</h2>
 * <p>A node is an output point if its class was NOT part of the analyzed bytecode.
 * During analysis, {@link BytecodeAnalyzer} creates placeholder nodes for non-JDK
 * external call targets. This detector identifies those placeholder nodes by
 * comparing each node's class name against the set of analyzed class names.</p>
 *
 * <h2>Configuration</h2>
 * <p>When an {@link OutputPointConfig} is provided, the detector applies additional
 * filtering after the standard detection:</p>
 * <ol>
 *   <li>Standard detection: mark nodes whose class is not in the analyzed set</li>
 *   <li>Exclude patterns: un-mark output points matching exclude patterns</li>
 *   <li>ForceInclude patterns: re-mark nodes matching forceInclude (overrides exclude)</li>
 * </ol>
 *
 * <h2>Algorithm</h2>
 * <ol>
 *   <li>Receive the set of analyzed class names from BytecodeAnalyzer</li>
 *   <li>For each node in the graph, check if its className is in the analyzed set</li>
 *   <li>If not, mark the node as outputPoint=true with outputPointType="EXTERNAL_CALL"</li>
 *   <li>Apply exclude patterns to remove noise</li>
 *   <li>Apply forceInclude patterns to add forced output points (wins over exclude)</li>
 * </ol>
 *
 * <h2>Complexity</h2>
 * <p>O(n) where n = number of nodes. Uses HashSet for O(1) lookups.</p>
 *
 * <p><strong>Thread Safety:</strong> This class is thread-safe (stateless).</p>
 *
 * @see Node#isOutputPoint()
 * @see Node#getOutputPointType()
 */
public class OutputPointDetector {

    private static final Logger log = LoggerFactory.getLogger(OutputPointDetector.class);

    /** Output point type for methods with no implementation in the analyzed project. */
    public static final String TYPE_EXTERNAL_CALL = "EXTERNAL_CALL";

    /** Output point type for methods force-included via configuration. */
    public static final String TYPE_FORCE_INCLUDED = "FORCE_INCLUDED";

    /**
     * Detects and marks output points in the given graph using default behavior
     * (no configuration patterns).
     *
     * @param graph              the call graph to analyze (may be null)
     * @param analyzedClassNames set of fully qualified class names analyzed from bytecode
     * @return the number of output points detected
     */
    public int detectOutputPoints(Graph graph, Set<String> analyzedClassNames) {
        return detectOutputPointsWithResult(graph, analyzedClassNames, null).finalCount();
    }

    /**
     * Detects output points and returns a detailed result with exclude/forceInclude counts.
     *
     * @param graph              the call graph to analyze (may be null)
     * @param analyzedClassNames set of fully qualified class names analyzed from bytecode
     * @param config             output point configuration (may be null for defaults)
     * @return the detection result with breakdown counts
     */
    public OutputPointResult detectOutputPointsWithResult(Graph graph,
                                                           Set<String> analyzedClassNames,
                                                           OutputPointConfig config) {
        if (graph == null) {
            log.debug("Null graph, no output points to detect");
            return OutputPointResult.standard(0);
        }

        Collection<Node> nodes = graph.getNodes();
        if (nodes.isEmpty()) {
            log.debug("Empty graph, no output points to detect");
            return OutputPointResult.standard(0);
        }

        Set<String> analyzed = analyzedClassNames != null ? analyzedClassNames : Set.of();

        // Step 1: Standard detection — mark nodes NOT in analyzedClassNames
        int standardCount = 0;
        for (Node node : nodes) {
            String className = node.getClassName();
            if (className != null && !analyzed.contains(className)) {
                node.setOutputPoint(true);
                node.setOutputPointType(TYPE_EXTERNAL_CALL);
                standardCount++;
            }
        }

        // If no config or no patterns, return standard detection result
        if (config == null || !config.hasPatterns()) {
            log.info("Detected {} output point candidates", standardCount);
            return OutputPointResult.standard(standardCount);
        }

        // Step 2: Apply exclude patterns — un-mark nodes matching exclude
        List<Pattern> excludePatterns = PatternMatcher.compileGlobPatterns(config.getExclude());
        int excluded = 0;
        for (Node node : nodes) {
            if (node.isOutputPoint() && PatternMatcher.matchesAnyPattern(node, excludePatterns)) {
                node.setOutputPoint(false);
                node.setOutputPointType(null);
                excluded++;
            }
        }

        // Step 3: Apply forceInclude patterns — re-mark excluded external nodes
        List<Pattern> forceIncludePatterns = PatternMatcher.compileGlobPatterns(config.getForceInclude());
        int forceIncluded = 0;
        for (Node node : nodes) {
            String className = node.getClassName();
            if (!node.isOutputPoint()
                    && className != null && !analyzed.contains(className)
                    && PatternMatcher.matchesAnyPattern(node, forceIncludePatterns)) {
                node.setOutputPoint(true);
                node.setOutputPointType(TYPE_FORCE_INCLUDED);
                forceIncluded++;
            }
        }

        int finalCount = standardCount - excluded + forceIncluded;
        log.info("Output points: {} detected, {} excluded, {} force-included \u2192 {} final",
                standardCount, excluded, forceIncluded, finalCount);
        return new OutputPointResult(finalCount, excluded, forceIncluded);
    }
}
