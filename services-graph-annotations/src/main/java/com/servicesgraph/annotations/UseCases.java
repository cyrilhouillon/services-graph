package com.servicesgraph.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Container annotation for multiple {@link UseCase} annotations.
 *
 * <p>This annotation is automatically used by the Java compiler when
 * multiple {@code @UseCase} annotations are applied to the same element.
 * You typically don't need to use this annotation directly.</p>
 *
 * <h2>Example</h2>
 *
 * <p>These two forms are equivalent:</p>
 * <pre>{@code
 * // Preferred (uses @Repeatable)
 * @UseCase("OrderCreation")
 * @UseCase("OrderModification")
 * public void validateOrder(Order order) { ... }
 *
 * // Explicit container (rarely needed)
 * @UseCases({
 *     @UseCase("OrderCreation"),
 *     @UseCase("OrderModification")
 * })
 * public void validateOrder(Order order) { ... }
 * }</pre>
 *
 * @see UseCase
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface UseCases {
    /**
     * The array of use case annotations.
     *
     * @return the use case annotations
     */
    UseCase[] value();
}
