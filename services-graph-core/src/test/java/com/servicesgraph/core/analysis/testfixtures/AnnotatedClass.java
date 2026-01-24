package com.servicesgraph.core.analysis.testfixtures;

import com.servicesgraph.annotations.UseCase;

/**
 * Test fixture class with class-level @UseCase annotation.
 * All methods should inherit the class-level use case.
 */
@UseCase("UserManagement")
public class AnnotatedClass {

    public void inheritedUseCase() {
        // Gets "UserManagement" from class-level annotation
    }

    @UseCase("SpecificUseCase")
    public void methodAndClassUseCase() {
        // Gets BOTH "UserManagement" (from class) AND "SpecificUseCase" (from method)
    }

    private void privateMethod() {
        // Also gets "UserManagement" - all methods inherit
    }

    public static void staticMethod() {
        // Static methods also inherit class-level use case
    }
}
