package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Set;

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
 * <h2>Algorithm</h2>
 * <ol>
 *   <li>Receive the set of analyzed class names from BytecodeAnalyzer</li>
 *   <li>For each node in the graph, check if its className is in the analyzed set</li>
 *   <li>If not, mark the node as outputPoint=true with outputPointType="EXTERNAL_CALL"</li>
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

    /**
     * Detects and marks output points in the given graph.
     *
     * <p>A node is an output point if its class name is NOT in the set of
     * analyzed class names. These are placeholder nodes created by
     * {@link BytecodeAnalyzer} for external (non-JDK) library calls.</p>
     *
     * @param graph              the call graph to analyze (may be null)
     * @param analyzedClassNames set of fully qualified class names analyzed from bytecode
     * @return the number of output points detected
     */
    public int detectOutputPoints(Graph graph, Set<String> analyzedClassNames) {
        if (graph == null) {
            log.debug("Null graph, no output points to detect");
            return 0;
        }

        Collection<Node> nodes = graph.getNodes();
        if (nodes.isEmpty()) {
            log.debug("Empty graph, no output points to detect");
            return 0;
        }

        Set<String> analyzed = analyzedClassNames != null ? analyzedClassNames : Set.of();

        int outputPointCount = 0;
        for (Node node : nodes) {
            String className = node.getClassName();
            if (className != null && !analyzed.contains(className)) {
                node.setOutputPoint(true);
                node.setOutputPointType(TYPE_EXTERNAL_CALL);
                outputPointCount++;
            }
        }

        log.info("Detected {} output point candidates", outputPointCount);
        return outputPointCount;
    }
}
