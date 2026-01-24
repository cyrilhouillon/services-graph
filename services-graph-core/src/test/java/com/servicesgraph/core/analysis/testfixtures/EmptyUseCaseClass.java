package com.servicesgraph.core.analysis.testfixtures;

import com.servicesgraph.annotations.UseCase;

/**
 * Test fixture class with empty string @UseCase annotation.
 * Tests edge case where use case name is empty string.
 */
public class EmptyUseCaseClass {

    @UseCase("")
    public void methodWithEmptyUseCase() {
        // Empty string is valid use case name
    }
}
