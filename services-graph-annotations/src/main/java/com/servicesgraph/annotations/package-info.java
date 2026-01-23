/**
 * Annotations for marking use cases in application code.
 *
 * <p>This package provides the {@code @UseCase} annotation that developers
 * use to mark entry points and associate them with business use cases.
 * The services-graph analysis tool reads these annotations from bytecode
 * to build the dependency graph.
 *
 * <p><strong>Critical:</strong> This module must have zero external dependencies
 * to ensure minimal impact on applications that include it.
 *
 * @see com.servicesgraph.annotations.UseCase
 */
package com.servicesgraph.annotations;
