package com.servicesgraph.annotations;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method or class as belonging to a specific use case.
 *
 * <p>Use this annotation to document the functional purpose of entry points
 * in your application. The services-graph analyzer will read these annotations
 * to build a dependency graph organized by business use cases.</p>
 *
 * <h2>Usage Examples</h2>
 *
 * <p>Single use case:</p>
 * <pre>{@code
 * @UseCase("OrderCreation")
 * public Order createOrder(OrderRequest request) { ... }
 * }</pre>
 *
 * <p>Multiple use cases (method participates in several flows):</p>
 * <pre>{@code
 * @UseCase("OrderCreation")
 * @UseCase("OrderModification")
 * public void validateOrder(Order order) { ... }
 * }</pre>
 *
 * <p>Class-level annotation (all public methods belong to this use case):</p>
 * <pre>{@code
 * @UseCase("UserManagement")
 * public class UserController { ... }
 * }</pre>
 *
 * @see UseCases
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@Repeatable(UseCases.class)
public @interface UseCase {
    /**
     * The name of the use case this method or class belongs to.
     *
     * <p>Use a clear, business-oriented name that describes the functional
     * purpose, such as "OrderCreation", "UserAuthentication", or "PaymentProcessing".</p>
     *
     * @return the use case name
     */
    String value();
}
