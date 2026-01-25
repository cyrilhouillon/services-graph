package com.servicesgraph.core.analysis;

/**
 * Result of entry point detection, carrying counts for summary reporting.
 *
 * <p>This record is immutable and thread-safe.</p>
 */
public record EntryPointResult(
        int finalCount,
        int excludedCount,
        int forceIncludedCount
) {
    /** Creates a result for standard detection (no config patterns). */
    public static EntryPointResult standard(int count) {
        return new EntryPointResult(count, 0, 0);
    }
}
