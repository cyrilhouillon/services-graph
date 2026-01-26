package com.servicesgraph.core.analysis;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OutputPointResult")
class OutputPointResultTest {

    @Test
    @DisplayName("should store counts correctly")
    void should_store_counts_correctly() {
        OutputPointResult result = new OutputPointResult(10, 3, 2);

        assertThat(result.finalCount()).isEqualTo(10);
        assertThat(result.excludedCount()).isEqualTo(3);
        assertThat(result.forceIncludedCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("should create standard result with zero config counts")
    void should_create_standard_result_with_zero_config_counts() {
        OutputPointResult result = OutputPointResult.standard(5);

        assertThat(result.finalCount()).isEqualTo(5);
        assertThat(result.excludedCount()).isZero();
        assertThat(result.forceIncludedCount()).isZero();
    }

    @Test
    @DisplayName("should be equal when same values")
    void should_be_equal_when_same_values() {
        OutputPointResult a = new OutputPointResult(10, 3, 2);
        OutputPointResult b = new OutputPointResult(10, 3, 2);

        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("should not be equal when different values")
    void should_not_be_equal_when_different_values() {
        OutputPointResult a = new OutputPointResult(10, 3, 2);
        OutputPointResult b = new OutputPointResult(10, 4, 2);

        assertThat(a).isNotEqualTo(b);
    }
}
