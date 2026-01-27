package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Node;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Shared glob pattern matching utility for entry point and output point detectors.
 *
 * <p>Supports glob-style patterns applied to node IDs and labels:</p>
 * <ul>
 *   <li>{@code *} matches any characters within a single segment (no dots)</li>
 *   <li>{@code **} matches any characters including dots (cross-package)</li>
 * </ul>
 *
 * <p>This class is stateless and thread-safe.</p>
 */
public final class PatternMatcher {

    private PatternMatcher() {
        // utility class
    }

    /**
     * Pre-compiles glob patterns into regex {@link Pattern} objects.
     *
     * @param globs the glob patterns to compile (may be null or empty)
     * @return list of compiled patterns (empty if input is null/empty)
     */
    public static List<Pattern> compileGlobPatterns(List<String> globs) {
        if (globs == null || globs.isEmpty()) {
            return List.of();
        }
        return globs.stream()
                .map(PatternMatcher::globToRegex)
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
     *
     * @param glob the glob pattern
     * @return the equivalent regex string
     */
    public static String globToRegex(String glob) {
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
     * Checks if a string value matches any of the compiled patterns.
     *
     * <p>This method operates on raw strings (e.g., fully-qualified class names)
     * and is suitable for scope filtering before nodes are created.</p>
     *
     * @param value    the string to check (e.g., a class name)
     * @param patterns the compiled patterns to match against
     * @return true if any pattern matches the value
     */
    public static boolean matchesAny(String value, List<Pattern> patterns) {
        if (patterns.isEmpty() || value == null) {
            return false;
        }
        for (Pattern pattern : patterns) {
            if (pattern.matcher(value).matches()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if a node's ID or label matches any of the compiled patterns.
     *
     * @param node     the node to check
     * @param patterns the compiled patterns to match against
     * @return true if any pattern matches the node's ID or label
     */
    public static boolean matchesAnyPattern(Node node, List<Pattern> patterns) {
        if (patterns.isEmpty() || node == null) {
            return false;
        }
        String id = node.getId();
        String label = node.getLabel();
        for (Pattern pattern : patterns) {
            if ((id != null && pattern.matcher(id).matches())
                    || (label != null && pattern.matcher(label).matches())) {
                return true;
            }
        }
        return false;
    }
}
