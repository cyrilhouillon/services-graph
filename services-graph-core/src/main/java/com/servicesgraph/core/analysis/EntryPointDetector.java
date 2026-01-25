package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Set;

/**
 * Detects entry point candidates in a call graph.
 *
 * <p>Entry points are methods with no incoming calls (no callers in the analyzed project).
 * These methods are typically:</p>
 * <ul>
 *   <li>REST controller methods called by external clients</li>
 *   <li>Message listeners triggered by message brokers</li>
 *   <li>Scheduled tasks invoked by the runtime</li>
 *   <li>Main methods serving as application entry points</li>
 * </ul>
 *
 * <p>This detector uses call graph analysis (no callers = entry point) rather than
 * pattern-based detection. It runs as a post-processing step after the full call graph
 * is built.</p>
 *
 * <h2>Algorithm</h2>
 * <ol>
 *   <li>Build a set of all node IDs that are call targets (have incoming edges)</li>
 *   <li>Any node NOT in this set is an entry point candidate</li>
 *   <li>Mark detected nodes with entryPoint=true and entryPointType="NO_CALLERS"</li>
 * </ol>
 *
 * <h2>Edge Cases</h2>
 * <ul>
 *   <li><b>Self-calling methods (A→A):</b> NOT marked as entry points because the self-call
 *       adds the node to the "called" set. While semantically a recursive method with no
 *       external callers could be considered an entry point, this implementation treats
 *       any incoming edge (including self-edges) as disqualifying.</li>
 *   <li><b>Circular dependencies (A→B→A):</b> Neither node is an entry point since both
 *       have incoming edges from each other.</li>
 *   <li><b>Disconnected subgraphs:</b> Each subgraph's roots are detected independently.</li>
 * </ul>
 *
 * <h2>Complexity</h2>
 * <p>O(n + e) where n = nodes, e = edges. Uses HashSet for O(1) lookups.</p>
 *
 * @see Node#isEntryPoint()
 * @see Node#getEntryPointType()
 */
public class EntryPointDetector {

    private static final Logger log = LoggerFactory.getLogger(EntryPointDetector.class);

    /**
     * Entry point type constant for methods with no callers in the call graph.
     */
    public static final String TYPE_NO_CALLERS = "NO_CALLERS";

    /**
     * Detects and marks entry points in the given graph.
     *
     * <p>Entry points are nodes with no incoming edges (not called by any other method
     * in the analyzed project). After calling this method, detected entry points will have:</p>
     * <ul>
     *   <li>{@link Node#isEntryPoint()} returning {@code true}</li>
     *   <li>{@link Node#getEntryPointType()} returning {@code "NO_CALLERS"}</li>
     * </ul>
     *
     * @param graph the call graph to analyze (may be null)
     * @return the number of entry points detected
     */
    public int detectEntryPoints(Graph graph) {
        if (graph == null || graph.getNodes().isEmpty()) {
            log.debug("Empty or null graph, no entry points to detect");
            return 0;
        }

        // Build set of all node IDs that are called (targets of edges)
        Set<String> calledNodeIds = new HashSet<>();
        for (Edge edge : graph.getEdges()) {
            calledNodeIds.add(edge.getTarget());
        }

        // Mark nodes with no incoming edges as entry points
        int entryPointCount = 0;
        for (Node node : graph.getNodes()) {
            if (!calledNodeIds.contains(node.getId())) {
                node.setEntryPoint(true);
                node.setEntryPointType(TYPE_NO_CALLERS);
                entryPointCount++;
            }
        }

        log.info("Detected {} entry point candidates", entryPointCount);
        return entryPointCount;
    }
}
