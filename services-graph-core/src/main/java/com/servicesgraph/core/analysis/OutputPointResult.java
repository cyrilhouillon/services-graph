package com.servicesgraph.core.analysis;

/**
 * Result of output point detection, carrying counts for summary reporting.
 *
 * <p>This record is immutable and thread-safe.</p>
 */
public record OutputPointResult(
        int finalCount,
        int excludedCount,
        int forceIncludedCount
) {
    /** Creates a result for standard detection (no config patterns). */
    public static OutputPointResult standard(int count) {
        return new OutputPointResult(count, 0, 0);
    }
}
