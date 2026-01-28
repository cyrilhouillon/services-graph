package com.servicesgraph.core.analysis;

import com.servicesgraph.core.model.Edge;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SpringDiResolver")
class SpringDiResolverTest {

    private SpringDiResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new SpringDiResolver();
    }

    @Nested
    @DisplayName("Implementation map building")
    class ImplementationMapBuilding {

        @Test
        @DisplayName("should map interface to implementation class")
        void should_map_interface_to_implementation() {
            // Given
            ClassAnalyzer.Result interfaceResult = new ClassAnalyzer.Result(
                    "com.example.OrderRepository", List.of(), List.of(),
                    "java.lang.Object", List.of(), null, List.of());

            ClassAnalyzer.Result implResult = new ClassAnalyzer.Result(
                    "com.example.JpaOrderRepository", List.of(), List.of(),
                    "java.lang.Object", List.of("com.example.OrderRepository"),
                    "REPOSITORY", List.of());

            // When
            Map<String, Set<String>> map = resolver.buildImplementationMap(
                    List.of(interfaceResult, implResult));

            // Then
            assertThat(map).containsKey("com.example.OrderRepository");
            assertThat(map.get("com.example.OrderRepository"))
                    .containsExactly("com.example.JpaOrderRepository");
        }

        @Test
        @DisplayName("should map abstract class to subclass")
        void should_map_abstract_class_to_subclass() {
            // Given
            ClassAnalyzer.Result abstractResult = new ClassAnalyzer.Result(
                    "com.example.AbstractService", List.of(), List.of(),
                    "java.lang.Object", List.of(), null, List.of());

            ClassAnalyzer.Result concreteResult = new ClassAnalyzer.Result(
                    "com.example.ConcreteService", List.of(), List.of(),
                    "com.example.AbstractService", List.of(),
                    "SERVICE", List.of());

            // When
            Map<String, Set<String>> map = resolver.buildImplementationMap(
                    List.of(abstractResult, concreteResult));

            // Then
            assertThat(map).containsKey("com.example.AbstractService");
            assertThat(map.get("com.example.AbstractService"))
                    .containsExactly("com.example.ConcreteService");
        }

        @Test
        @DisplayName("should map interface to multiple implementations")
        void should_map_interface_to_multiple_implementations() {
            // Given
            ClassAnalyzer.Result interfaceResult = new ClassAnalyzer.Result(
                    "com.example.Notifier", List.of(), List.of(),
                    "java.lang.Object", List.of(), null, List.of());

            ClassAnalyzer.Result implA = new ClassAnalyzer.Result(
                    "com.example.EmailNotifier", List.of(), List.of(),
                    "java.lang.Object", List.of("com.example.Notifier"),
                    "COMPONENT", List.of());

            ClassAnalyzer.Result implB = new ClassAnalyzer.Result(
                    "com.example.SmsNotifier", List.of(), List.of(),
                    "java.lang.Object", List.of("com.example.Notifier"),
                    "COMPONENT", List.of());

            // When
            Map<String, Set<String>> map = resolver.buildImplementationMap(
                    List.of(interfaceResult, implA, implB));

            // Then
            assertThat(map.get("com.example.Notifier"))
                    .containsExactlyInAnyOrder("com.example.EmailNotifier", "com.example.SmsNotifier");
        }

        @Test
        @DisplayName("should map transitive interface to grandchild implementation")
        void should_map_transitive_interface_to_grandchild() {
            // Given: JpaOrderRepository extends AbstractOrderRepository,
            //        AbstractOrderRepository implements BaseRepository
            ClassAnalyzer.Result interfaceA = new ClassAnalyzer.Result(
                    "com.example.BaseRepository", List.of(), List.of(),
                    "java.lang.Object", List.of(), null, List.of());

            ClassAnalyzer.Result classB = new ClassAnalyzer.Result(
                    "com.example.AbstractOrderRepository", List.of(), List.of(),
                    "java.lang.Object", List.of("com.example.BaseRepository"), null, List.of());

            ClassAnalyzer.Result classC = new ClassAnalyzer.Result(
                    "com.example.JpaOrderRepository", List.of(), List.of(),
                    "com.example.AbstractOrderRepository", List.of(),
                    "REPOSITORY", List.of());

            // When
            Map<String, Set<String>> map = resolver.buildImplementationMap(
                    List.of(interfaceA, classB, classC));

            // Then — C should be mapped as implementation of both B (direct) and A (transitive)
            assertThat(map.get("com.example.AbstractOrderRepository"))
                    .containsExactly("com.example.JpaOrderRepository");
            assertThat(map.get("com.example.BaseRepository"))
                    .containsExactly("com.example.JpaOrderRepository");
        }

        @Test
        @DisplayName("should not map non-Spring class as implementation")
        void should_not_map_non_spring_class_as_implementation() {
            // Given: TestOrderRepository implements OrderRepository but is NOT a Spring component
            ClassAnalyzer.Result interfaceResult = new ClassAnalyzer.Result(
                    "com.example.OrderRepository", List.of(), List.of(),
                    "java.lang.Object", List.of(), null, List.of());

            ClassAnalyzer.Result nonSpringImpl = new ClassAnalyzer.Result(
                    "com.example.TestOrderRepository", List.of(), List.of(),
                    "java.lang.Object", List.of("com.example.OrderRepository"),
                    null, List.of()); // No Spring component type

            // When
            Map<String, Set<String>> map = resolver.buildImplementationMap(
                    List.of(interfaceResult, nonSpringImpl));

            // Then — non-Spring class should NOT be in the implementation map
            assertThat(map).doesNotContainKey("com.example.OrderRepository");
        }

        @Test
        @DisplayName("should not map java.lang.Object as superclass")
        void should_not_map_java_lang_object() {
            // Given
            ClassAnalyzer.Result result = new ClassAnalyzer.Result(
                    "com.example.MyService", List.of(), List.of(),
                    "java.lang.Object", List.of(), "SERVICE", List.of());

            // When
            Map<String, Set<String>> map = resolver.buildImplementationMap(List.of(result));

            // Then
            assertThat(map).doesNotContainKey("java.lang.Object");
        }
    }

    @Nested
    @DisplayName("Edge resolution")
    class EdgeResolution {

        @Test
        @DisplayName("should resolve single implementation")
        void should_resolve_single_implementation() {
            // Given
            Graph graph = createTestGraph();
            List<ClassAnalyzer.Result> classResults = createSingleImplResults();
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            // When
            SpringDiResolver.ResolutionResult result = resolver.resolve(graph, classResults, implMap);

            // Then
            assertThat(result.resolvedCallCount()).isPositive();
            // The resolved edge should point to the implementation
            assertThat(graph.getEdges())
                    .anyMatch(e -> e.getTarget().contains("com.example.JpaOrderRepository"));
        }

        @Test
        @DisplayName("should resolve multiple implementations with polymorphic edges")
        void should_resolve_multiple_implementations() {
            // Given
            Graph graph = createMultiImplTestGraph();
            List<ClassAnalyzer.Result> classResults = createMultiImplResults();
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            // When
            SpringDiResolver.ResolutionResult result = resolver.resolve(graph, classResults, implMap);

            // Then
            assertThat(result.resolvedCallCount()).isPositive();
            // Should have edges to both implementations
            assertThat(graph.getEdges())
                    .anyMatch(e -> e.getTarget().contains("com.example.EmailNotifier"));
            assertThat(graph.getEdges())
                    .anyMatch(e -> e.getTarget().contains("com.example.SmsNotifier"));
        }

        @Test
        @DisplayName("should keep original edge when no implementation found")
        void should_keep_edge_when_no_implementation_found() {
            // Given
            Graph graph = createTestGraph();
            // Results with injected field but no implementation in the codebase
            ClassAnalyzer.InjectedField field = new ClassAnalyzer.InjectedField(
                    "externalService", "com.external.ExternalService", "AUTOWIRED");
            ClassAnalyzer.Result serviceResult = new ClassAnalyzer.Result(
                    "com.example.OrderService", List.of(), List.of(),
                    "java.lang.Object", List.of(),
                    "SERVICE", List.of(field));

            List<ClassAnalyzer.Result> classResults = List.of(serviceResult);
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            int edgeCountBefore = graph.getEdges().size();

            // When
            SpringDiResolver.ResolutionResult result = resolver.resolve(graph, classResults, implMap);

            // Then — edges should be unchanged
            assertThat(graph.getEdges()).hasSize(edgeCountBefore);
        }

        @Test
        @DisplayName("should set SPRING_INJECTED call type on resolved edges")
        void should_set_spring_injected_call_type() {
            // Given
            Graph graph = createTestGraph();
            List<ClassAnalyzer.Result> classResults = createSingleImplResults();
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            // When
            resolver.resolve(graph, classResults, implMap);

            // Then
            assertThat(graph.getEdges())
                    .filteredOn(e -> e.getTarget().contains("JpaOrderRepository"))
                    .allMatch(e -> SpringDiResolver.SPRING_INJECTED_CALL_TYPE.equals(e.getCallType()));
        }

        @Test
        @DisplayName("should not modify non-injected calls")
        void should_not_modify_non_injected_calls() {
            // Given
            Graph graph = new Graph();
            // Add service node with non-injected method call
            Node serviceNode = createNode("com.example.OrderService", "process", "()V");
            Node helperNode = createNode("com.example.StringHelper", "trim", "(Ljava/lang/String;)Ljava/lang/String;");
            graph.addNode(serviceNode);
            graph.addNode(helperNode);

            Edge nonInjectedEdge = Edge.builder()
                    .source(serviceNode.getId())
                    .target(helperNode.getId())
                    .callType("INVOKEVIRTUAL")
                    .build();
            graph.addEdge(nonInjectedEdge);

            // Service has no injected fields of type StringHelper
            ClassAnalyzer.InjectedField field = new ClassAnalyzer.InjectedField(
                    "repository", "com.example.OrderRepository", "AUTOWIRED");
            ClassAnalyzer.Result serviceResult = new ClassAnalyzer.Result(
                    "com.example.OrderService", List.of(), List.of(),
                    "java.lang.Object", List.of(),
                    "SERVICE", List.of(field));

            List<ClassAnalyzer.Result> classResults = List.of(serviceResult);
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            // When
            resolver.resolve(graph, classResults, implMap);

            // Then — edge should remain unchanged
            assertThat(graph.getEdges()).hasSize(1);
            assertThat(graph.getEdges().get(0).getCallType()).isEqualTo("INVOKEVIRTUAL");
        }

        @Test
        @DisplayName("should count Spring components correctly")
        void should_count_spring_components() {
            // Given
            Graph graph = createTestGraph();
            List<ClassAnalyzer.Result> classResults = createSingleImplResults();
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            // When
            SpringDiResolver.ResolutionResult result = resolver.resolve(graph, classResults, implMap);

            // Then
            assertThat(result.springComponentCount()).isEqualTo(2); // OrderService + JpaOrderRepository
            assertThat(result.injectedFieldCount()).isEqualTo(1); // repository field
        }

        @Test
        @DisplayName("should return zero counts for non-Spring project")
        void should_return_zero_counts_for_non_spring_project() {
            // Given
            Graph graph = new Graph();
            ClassAnalyzer.Result plainResult = new ClassAnalyzer.Result(
                    "com.example.PlainClass", List.of(), List.of(),
                    "java.lang.Object", List.of(), null, List.of());

            List<ClassAnalyzer.Result> classResults = List.of(plainResult);
            Map<String, Set<String>> implMap = resolver.buildImplementationMap(classResults);

            // When
            SpringDiResolver.ResolutionResult result = resolver.resolve(graph, classResults, implMap);

            // Then
            assertThat(result.springComponentCount()).isZero();
            assertThat(result.injectedFieldCount()).isZero();
            assertThat(result.resolvedCallCount()).isZero();
        }
    }

    // ==================== Helper Methods ====================

    private Node createNode(String className, String methodName, String descriptor) {
        String id = Node.createId(className, methodName, descriptor);
        String label = Node.createHumanReadableLabel(className, methodName, descriptor);
        return new Node(id, label, className, methodName, descriptor, NodeType.METHOD);
    }

    /**
     * Creates a test graph with: OrderService -> OrderRepository.findAll()
     */
    private Graph createTestGraph() {
        Graph graph = new Graph();

        Node serviceMethod = createNode("com.example.OrderService", "process", "()V");
        Node repoMethod = createNode("com.example.OrderRepository", "findAll", "()Ljava/util/List;");
        graph.addNode(serviceMethod);
        graph.addNode(repoMethod);

        Edge edge = Edge.builder()
                .source(serviceMethod.getId())
                .target(repoMethod.getId())
                .callType("INVOKEINTERFACE")
                .build();
        graph.addEdge(edge);

        return graph;
    }

    /**
     * Creates class results where OrderService has an @Autowired OrderRepository field,
     * and JpaOrderRepository implements OrderRepository.
     */
    private List<ClassAnalyzer.Result> createSingleImplResults() {
        ClassAnalyzer.InjectedField field = new ClassAnalyzer.InjectedField(
                "repository", "com.example.OrderRepository", "AUTOWIRED");

        ClassAnalyzer.Result serviceResult = new ClassAnalyzer.Result(
                "com.example.OrderService", List.of(), List.of(),
                "java.lang.Object", List.of(),
                "SERVICE", List.of(field));

        ClassAnalyzer.Result interfaceResult = new ClassAnalyzer.Result(
                "com.example.OrderRepository", List.of(), List.of(),
                "java.lang.Object", List.of(), null, List.of());

        ClassAnalyzer.Result implResult = new ClassAnalyzer.Result(
                "com.example.JpaOrderRepository", List.of(), List.of(),
                "java.lang.Object", List.of("com.example.OrderRepository"),
                "REPOSITORY", List.of());

        return List.of(serviceResult, interfaceResult, implResult);
    }

    /**
     * Creates a graph with: NotificationService -> Notifier.send()
     */
    private Graph createMultiImplTestGraph() {
        Graph graph = new Graph();

        Node serviceMethod = createNode("com.example.NotificationService", "notify", "()V");
        Node notifierMethod = createNode("com.example.Notifier", "send", "(Ljava/lang/String;)V");
        graph.addNode(serviceMethod);
        graph.addNode(notifierMethod);

        Edge edge = Edge.builder()
                .source(serviceMethod.getId())
                .target(notifierMethod.getId())
                .callType("INVOKEINTERFACE")
                .build();
        graph.addEdge(edge);

        return graph;
    }

    /**
     * Creates class results with Notifier interface having two implementations.
     */
    private List<ClassAnalyzer.Result> createMultiImplResults() {
        ClassAnalyzer.InjectedField field = new ClassAnalyzer.InjectedField(
                "notifier", "com.example.Notifier", "AUTOWIRED");

        ClassAnalyzer.Result serviceResult = new ClassAnalyzer.Result(
                "com.example.NotificationService", List.of(), List.of(),
                "java.lang.Object", List.of(),
                "SERVICE", List.of(field));

        ClassAnalyzer.Result interfaceResult = new ClassAnalyzer.Result(
                "com.example.Notifier", List.of(), List.of(),
                "java.lang.Object", List.of(), null, List.of());

        ClassAnalyzer.Result implA = new ClassAnalyzer.Result(
                "com.example.EmailNotifier", List.of(), List.of(),
                "java.lang.Object", List.of("com.example.Notifier"),
                "COMPONENT", List.of());

        ClassAnalyzer.Result implB = new ClassAnalyzer.Result(
                "com.example.SmsNotifier", List.of(), List.of(),
                "java.lang.Object", List.of("com.example.Notifier"),
                "COMPONENT", List.of());

        return List.of(serviceResult, interfaceResult, implA, implB);
    }
}
