package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resolves Spring Dependency Injection by replacing interface-targeted edges
 * with implementation-targeted edges in the call graph.
 *
 * <p>This is a post-processing step that runs after all classes have been analyzed.
 * It uses class hierarchy data (superclass and interface relationships) to build
 * an interface-to-implementation mapping, then resolves calls on injected fields
 * to point to the actual implementation types.</p>
 *
 * <h2>Resolution Strategy</h2>
 * <ul>
 *   <li>Single implementation: replace edge target, set callType=SPRING_INJECTED</li>
 *   <li>Multiple implementations: create edges to ALL implementations (polymorphic)</li>
 *   <li>No implementation found: keep original edge unchanged, log at DEBUG level</li>
 * </ul>
 *
 * <h2>Thread Safety</h2>
 * <p><strong>This class is NOT thread-safe.</strong> Each instance should be used
 * from a single thread only.</p>
 *
 * @see ClassAnalyzer.InjectedField
 */
public class SpringDiResolver {

    private static final Logger log = LoggerFactory.getLogger(SpringDiResolver.class);

    /**
     * Call type assigned to edges resolved via Spring DI.
     */
    public static final String SPRING_INJECTED_CALL_TYPE = "SPRING_INJECTED";

    /**
     * Result of the Spring DI resolution process.
     */
    public record ResolutionResult(int springComponentCount, int injectedFieldCount, int resolvedCallCount) {}

    /**
     * Builds a mapping from interface/abstract class names to their implementation class names.
     *
     * <p>Uses superclass and interface data from class analysis results to populate the mapping.
     * Handles both direct interface implementation and abstract class extension.</p>
     *
     * @param classResults the analysis results for all analyzed classes
     * @return a map from type name to set of implementation class names
     */
    public Map<String, Set<String>> buildImplementationMap(List<ClassAnalyzer.Result> classResults) {
        // Only Spring components are candidates for DI resolution
        Set<String> springComponents = new HashSet<>();
        for (ClassAnalyzer.Result result : classResults) {
            if (result.getSpringComponentType() != null) {
                springComponents.add(result.getClassName());
            }
        }

        Map<String, Set<String>> interfaceToImpls = new HashMap<>();

        for (ClassAnalyzer.Result result : classResults) {
            String className = result.getClassName();

            // Only Spring components should be mapped as implementations
            if (!springComponents.contains(className)) {
                continue;
            }

            // Direct interface implementation
            for (String iface : result.getInterfaces()) {
                interfaceToImpls.computeIfAbsent(iface, k -> new HashSet<>()).add(className);
            }

            // Superclass (for abstract class implementations)
            if (result.getSuperName() != null && !"java.lang.Object".equals(result.getSuperName())) {
                interfaceToImpls.computeIfAbsent(result.getSuperName(), k -> new HashSet<>()).add(className);
            }
        }

        // Handle transitive: if A implements B and B extends C, then C maps to A too
        resolveTransitiveImplementations(interfaceToImpls, classResults, springComponents);

        return interfaceToImpls;
    }

    /**
     * Resolves transitive interface/superclass implementations.
     * If class A implements B and B implements C, then C should also map to A.
     */
    private void resolveTransitiveImplementations(Map<String, Set<String>> interfaceToImpls,
                                                   List<ClassAnalyzer.Result> classResults,
                                                   Set<String> springComponents) {
        // Build a lookup from class name to its Result for hierarchy traversal
        Map<String, ClassAnalyzer.Result> resultsByClassName = new HashMap<>();
        for (ClassAnalyzer.Result result : classResults) {
            resultsByClassName.put(result.getClassName(), result);
        }

        // For each Spring component, walk up the hierarchy and register all ancestors
        for (ClassAnalyzer.Result result : classResults) {
            String className = result.getClassName();

            // Only Spring components as implementations
            if (!springComponents.contains(className)) {
                continue;
            }

            Set<String> visited = new HashSet<>();
            visited.add(className);

            // Walk up through superclasses
            String current = result.getSuperName();
            while (current != null && !"java.lang.Object".equals(current) && visited.add(current)) {
                ClassAnalyzer.Result parentResult = resultsByClassName.get(current);
                if (parentResult == null) {
                    break;
                }
                // Register className as implementation of parent's interfaces too
                for (String iface : parentResult.getInterfaces()) {
                    interfaceToImpls.computeIfAbsent(iface, k -> new HashSet<>()).add(className);
                }
                current = parentResult.getSuperName();
            }
        }
    }

    /**
     * Resolves injected field calls in the graph to their implementation types.
     *
     * @param graph              the call graph to modify
     * @param classResults       the analysis results for all analyzed classes
     * @param implementationMap  the interface-to-implementation mapping
     * @return the resolution result with statistics
     */
    public ResolutionResult resolve(Graph graph,
                                     List<ClassAnalyzer.Result> classResults,
                                     Map<String, Set<String>> implementationMap) {
        int springComponentCount = 0;
        int totalInjectedFields = 0;
        int resolvedCallCount = 0;

        // Build a map of className -> injected field types for efficient lookup
        Map<String, Set<String>> classInjectedTypes = new HashMap<>();

        for (ClassAnalyzer.Result result : classResults) {
            if (result.getSpringComponentType() != null) {
                springComponentCount++;
            }

            List<ClassAnalyzer.InjectedField> injectedFields = result.getInjectedFields();
            if (!injectedFields.isEmpty()) {
                totalInjectedFields += injectedFields.size();
                Set<String> fieldTypes = new HashSet<>();
                for (ClassAnalyzer.InjectedField field : injectedFields) {
                    if (field.getTypeName() != null) {
                        fieldTypes.add(field.getTypeName());
                    }
                }
                classInjectedTypes.put(result.getClassName(), fieldTypes);
            }
        }

        if (classInjectedTypes.isEmpty()) {
            log.debug("No injected fields found, skipping Spring DI resolution");
            return new ResolutionResult(springComponentCount, totalInjectedFields, 0);
        }

        // Resolve edges: for each class with injected fields, check outgoing edges
        resolvedCallCount = resolveEdges(graph, classInjectedTypes, implementationMap);

        log.info("Spring DI resolution: {} components, {} injected fields, {} resolved calls",
                springComponentCount, totalInjectedFields, resolvedCallCount);

        return new ResolutionResult(springComponentCount, totalInjectedFields, resolvedCallCount);
    }

    /**
     * Resolves edges by replacing interface-targeted edges with implementation-targeted edges.
     *
     * <p>Uses graph node lookups for reliable class name extraction instead of
     * parsing node ID strings, and prefix-only replacement to avoid corrupting
     * method descriptors.</p>
     */
    private int resolveEdges(Graph graph,
                              Map<String, Set<String>> classInjectedTypes,
                              Map<String, Set<String>> implementationMap) {
        int resolvedCount = 0;

        // Collect edges to remove and add (avoid concurrent modification)
        Set<String> edgesToRemove = new HashSet<>();
        List<Edge> edgesToAdd = new ArrayList<>();

        for (Edge edge : graph.getEdges()) {
            // Use graph node lookup instead of parsing node ID strings
            String sourceClassName = graph.getNode(edge.getSource())
                    .map(Node::getClassName).orElse(null);
            if (sourceClassName == null) {
                continue;
            }

            Set<String> injectedTypes = classInjectedTypes.get(sourceClassName);
            if (injectedTypes == null) {
                continue;
            }

            String targetClassName = graph.getNode(edge.getTarget())
                    .map(Node::getClassName).orElse(null);
            if (targetClassName == null || !injectedTypes.contains(targetClassName)) {
                continue;
            }

            // This edge targets an injected type — try to resolve
            Set<String> implementations = implementationMap.get(targetClassName);
            if (implementations == null || implementations.isEmpty()) {
                log.debug("No implementation found for injected type: {}", targetClassName);
                continue;
            }

            // Create resolved edges to implementation(s)
            for (String impl : implementations) {
                // Only replace the class name prefix to avoid corrupting the descriptor
                String resolvedTarget = impl + edge.getTarget().substring(targetClassName.length());

                // Ensure target node exists
                ensureNodeExists(graph, resolvedTarget, impl);

                String resolvedEdgeId = Edge.createId(edge.getSource(), resolvedTarget);
                Edge resolvedEdge = Edge.builder()
                        .id(resolvedEdgeId)
                        .source(edge.getSource())
                        .target(resolvedTarget)
                        .callType(SPRING_INJECTED_CALL_TYPE)
                        .build();

                edgesToAdd.add(resolvedEdge);
            }

            // Mark original edge for removal
            edgesToRemove.add(edge.getId());
            resolvedCount++;
        }

        // Apply modifications — batch removal for O(n) instead of O(n*k)
        graph.removeEdges(edgesToRemove);
        for (Edge edge : edgesToAdd) {
            addEdgeSafely(graph, edge);
        }

        return resolvedCount;
    }

    /**
     * Ensures a node exists in the graph, creating a placeholder if needed.
     */
    private void ensureNodeExists(Graph graph, String nodeId, String className) {
        if (graph.containsNode(nodeId)) {
            return;
        }
        // Parse node ID to create placeholder
        int parenIndex = nodeId.indexOf('(');
        String methodName = "unknown";
        String descriptor = "()V";
        if (parenIndex > 0) {
            String beforeParen = nodeId.substring(0, parenIndex);
            int lastDot = beforeParen.lastIndexOf('.');
            if (lastDot > 0) {
                methodName = beforeParen.substring(lastDot + 1);
            }
            descriptor = nodeId.substring(parenIndex);
        }

        String label = Node.createHumanReadableLabel(className, methodName, descriptor);
        Node placeholder = new Node(nodeId, label, className, methodName, descriptor, NodeType.METHOD);
        graph.addNode(placeholder);
    }

    /**
     * Adds an edge safely, handling the case where source or target nodes might not exist.
     */
    private void addEdgeSafely(Graph graph, Edge edge) {
        if (!graph.containsNode(edge.getSource()) || !graph.containsNode(edge.getTarget())) {
            log.debug("Skipping resolved edge (missing node): {}", edge.getId());
            return;
        }
        graph.addEdge(edge);
    }
}
