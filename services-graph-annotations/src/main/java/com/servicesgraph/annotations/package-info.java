/**
 * Annotations for marking use cases in application code.
 *
 * <p>This package provides the {@link UseCase @UseCase} annotation that developers
 * use to mark entry points and associate them with business use cases.
 * The services-graph analysis tool reads these annotations from bytecode
 * to build the dependency graph.</p>
 *
 * <p>For methods that participate in multiple use cases, the {@link UseCases @UseCases}
 * container annotation is automatically applied when using multiple {@code @UseCase}
 * annotations on the same element (via {@code @Repeatable}).</p>
 *
 * <p><strong>Critical:</strong> This module must have zero external dependencies
 * to ensure minimal impact on applications that include it.</p>
 *
 * @see UseCase
 * @see UseCases
 */
package com.servicesgraph.annotations;
