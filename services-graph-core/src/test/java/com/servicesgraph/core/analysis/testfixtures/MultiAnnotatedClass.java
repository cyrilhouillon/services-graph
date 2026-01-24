package com.servicesgraph.core.analysis.testfixtures;

import com.servicesgraph.annotations.UseCase;

/**
 * Test fixture class with multiple class-level @UseCase annotations.
 * Tests the @UseCases container pattern at class level.
 */
@UseCase("ClassUseCaseA")
@UseCase("ClassUseCaseB")
public class MultiAnnotatedClass {

    public void methodInheritsMultiple() {
        // Should inherit both "ClassUseCaseA" and "ClassUseCaseB"
    }

    @UseCase("MethodSpecific")
    public void methodAddsToClassLevel() {
        // Should have all three: ClassUseCaseA, ClassUseCaseB, MethodSpecific
    }
}
