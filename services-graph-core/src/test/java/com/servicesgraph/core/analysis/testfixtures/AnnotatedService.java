package com.servicesgraph.core.analysis.testfixtures;

import com.servicesgraph.annotations.UseCase;

/**
 * Test fixture class with method-level @UseCase annotations.
 * Used to verify annotation extraction from bytecode.
 */
public class AnnotatedService {

    @UseCase("OrderCreation")
    public void createOrder() {
        // Method body intentionally empty - only annotation matters for testing
    }

    @UseCase("OrderCreation")
    @UseCase("OrderModification")
    public void validateOrder() {
        // Method with multiple use cases (repeatable annotation)
    }

    public void noAnnotation() {
        // Method without @UseCase annotation
    }

    @UseCase("InternalProcess")
    private void privateMethod() {
        // Private method with annotation
    }
}
