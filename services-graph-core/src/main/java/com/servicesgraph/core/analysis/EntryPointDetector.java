package com.servicesgraph.core.analysis;

import com.servicesgraph.core.config.AnalysisConfig.EntryPointConfig;
import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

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
 * <h2>Configuration</h2>
 * <p>When an {@link EntryPointConfig} is provided, the detector applies additional
 * filtering after the standard no-callers detection:</p>
 * <ol>
 *   <li>Standard detection: mark nodes with no incoming edges</li>
 *   <li>Exclude patterns: un-mark entry points matching exclude patterns</li>
 *   <li>ForceInclude patterns: mark nodes matching forceInclude (overrides exclude)</li>
 * </ol>
 *
 * <h2>Algorithm</h2>
 * <ol>
 *   <li>Build a set of all node IDs that are call targets (have incoming edges)</li>
 *   <li>Any node NOT in this set is an entry point candidate</li>
 *   <li>Mark detected nodes with entryPoint=true and entryPointType="NO_CALLERS"</li>
 *   <li>Apply exclude patterns to remove false positives</li>
 *   <li>Apply forceInclude patterns to add forced entry points (wins over exclude)</li>
 * </ol>
 *
 * <h2>Edge Cases</h2>
 * <ul>
 *   <li><b>Self-calling methods (A→A):</b> NOT marked as entry points because the self-call
 *       adds the node to the "called" set.</li>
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

    /** Entry point type for methods with no callers in the call graph. */
    public static final String TYPE_NO_CALLERS = "NO_CALLERS";

    /** Entry point type for methods force-included via configuration. */
    public static final String TYPE_FORCE_INCLUDED = "FORCE_INCLUDED";

    /**
     * Detects and marks entry points in the given graph using default behavior
     * (no configuration patterns).
     *
     * @param graph the call graph to analyze (may be null)
     * @return the number of entry points detected
     */
    public int detectEntryPoints(Graph graph) {
        return detectEntryPoints(graph, null);
    }

    /**
     * Detects and marks entry points in the given graph, applying optional
     * exclude/forceInclude patterns from configuration.
     *
     * @param graph  the call graph to analyze (may be null)
     * @param config entry point configuration (may be null for defaults)
     * @return the final number of entry points
     */
    public int detectEntryPoints(Graph graph, EntryPointConfig config) {
        return detectEntryPointsWithResult(graph, config).finalCount();
    }

    /**
     * Detects entry points and returns a detailed result with exclude/forceInclude counts.
     *
     * @param graph  the call graph to analyze (may be null)
     * @param config entry point configuration (may be null for defaults)
     * @return the detection result with breakdown counts
     */
    public EntryPointResult detectEntryPointsWithResult(Graph graph, EntryPointConfig config) {
        if (graph == null || graph.getNodes().isEmpty()) {
            log.debug("Empty or null graph, no entry points to detect");
            return EntryPointResult.standard(0);
        }

        // Step 1: Standard detection (no-callers)
        Set<String> calledNodeIds = new HashSet<>();
        for (Edge edge : graph.getEdges()) {
            calledNodeIds.add(edge.getTarget());
        }

        int detected = 0;
        for (Node node : graph.getNodes()) {
            if (!calledNodeIds.contains(node.getId())) {
                node.setEntryPoint(true);
                node.setEntryPointType(TYPE_NO_CALLERS);
                detected++;
            }
        }

        // If no config or no patterns, return standard detection result
        if (config == null || !config.hasPatterns()) {
            log.info("Detected {} entry point candidates", detected);
            return EntryPointResult.standard(detected);
        }

        // Step 2: Apply exclude patterns
        List<Pattern> excludePatterns = compileGlobPatterns(config.getExclude());
        int excluded = 0;
        for (Node node : graph.getNodes()) {
            if (node.isEntryPoint() && matchesAnyPattern(node, excludePatterns)) {
                node.setEntryPoint(false);
                node.setEntryPointType(null);
                excluded++;
            }
        }

        // Step 3: Apply forceInclude patterns (wins over exclude)
        List<Pattern> forceIncludePatterns = compileGlobPatterns(config.getForceInclude());
        int forceIncluded = 0;
        for (Node node : graph.getNodes()) {
            if (!node.isEntryPoint() && matchesAnyPattern(node, forceIncludePatterns)) {
                node.setEntryPoint(true);
                node.setEntryPointType(TYPE_FORCE_INCLUDED);
                forceIncluded++;
            }
        }

        int finalCount = countEntryPoints(graph);
        log.info("Entry points: {} detected, {} excluded, {} force-included \u2192 {} final",
                detected, excluded, forceIncluded, finalCount);
        return new EntryPointResult(finalCount, excluded, forceIncluded);
    }

    /**
     * Pre-compiles glob patterns into regex {@link Pattern} objects.
     */
    List<Pattern> compileGlobPatterns(List<String> globs) {
        if (globs == null || globs.isEmpty()) {
            return List.of();
        }
        return globs.stream()
                .map(EntryPointDetector::globToRegex)
                .map(Pattern::compile)
                .collect(Collectors.toList());
    }

    /**
     * Converts a glob pattern to a regex string.
     *
     * <p>Only {@code *} and {@code **} are supported as glob wildcards.
     * The {@code ?} character is treated as a literal (not as a single-character wildcard).</p>
     *
     * <ul>
     *   <li>{@code **} matches any character sequence including dots (cross-package)</li>
     *   <li>{@code *} matches any character sequence within a segment (no dots)</li>
     *   <li>All other regex meta-characters are escaped</li>
     * </ul>
     */
    static String globToRegex(String glob) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < glob.length()) {
            char c = glob.charAt(i);
            if (c == '*' && i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                sb.append(".*");
                i += 2;
            } else if (c == '*') {
                sb.append("[^.]*");
                i++;
            } else if (c == '.') {
                sb.append("\\.");
                i++;
            } else if ("()[]{}+?^$|\\".indexOf(c) >= 0) {
                sb.append('\\').append(c);
                i++;
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    /**
     * Checks if a node's ID or label matches any of the compiled patterns.
     */
    private boolean matchesAnyPattern(Node node, List<Pattern> patterns) {
        if (patterns.isEmpty()) {
            return false;
        }
        for (Pattern pattern : patterns) {
            if (pattern.matcher(node.getId()).matches()
                    || pattern.matcher(node.getLabel()).matches()) {
                return true;
            }
        }
        return false;
    }

    private int countEntryPoints(Graph graph) {
        int count = 0;
        for (Node node : graph.getNodes()) {
            if (node.isEntryPoint()) {
                count++;
            }
        }
        return count;
    }
}
