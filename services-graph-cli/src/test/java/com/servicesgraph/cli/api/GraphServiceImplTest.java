package com.servicesgraph.cli.api;

import com.servicesgraph.cli.api.dto.UseCaseDto;
import com.servicesgraph.core.model.Graph;
import com.servicesgraph.core.model.Node;
import com.servicesgraph.core.model.NodeType;
import com.servicesgraph.core.model.UseCase;
import com.servicesgraph.core.store.GraphStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for GraphServiceImpl.
 */
class GraphServiceImplTest {

    @TempDir
    Path tempDir;

    private GraphServiceImpl graphService;
    private GraphStore mockGraphStore;

    @BeforeEach
    void setUp() {
        mockGraphStore = mock(GraphStore.class);
        graphService = new GraphServiceImpl(mockGraphStore);
    }

    @Test
    void should_return_graph_when_file_exists() throws IOException {
        // Given
        Path graphFile = tempDir.resolve("services-graph.json");
        Files.writeString(graphFile, "{}");
        graphService.setGraphFilePath(graphFile.toString());

        Graph expectedGraph = createTestGraph();
        when(mockGraphStore.load(any())).thenReturn(expectedGraph);

        // When
        Graph result = graphService.getGraph();

        // Then
        assertThat(result).isEqualTo(expectedGraph);
    }

    @Test
    void should_throw_exception_when_file_not_found() {
        // Given
        graphService.setGraphFilePath("nonexistent-file.json");

        // When/Then
        assertThatThrownBy(() -> graphService.getGraph())
                .isInstanceOf(GraphNotFoundException.class)
                .hasMessageContaining("No graph loaded");
    }

    @Test
    void should_cache_graph_after_first_load() throws IOException {
        // Given
        Path graphFile = tempDir.resolve("services-graph.json");
        Files.writeString(graphFile, "{}");
        graphService.setGraphFilePath(graphFile.toString());

        Graph expectedGraph = createTestGraph();
        when(mockGraphStore.load(any())).thenReturn(expectedGraph);

        // When - first call loads
        Graph result1 = graphService.getGraph();
        // Second call should use cache
        Graph result2 = graphService.getGraph();

        // Then - both return same instance
        assertThat(result1).isSameAs(result2);
    }

    @Test
    void should_return_usecases_sorted_alphabetically() throws IOException {
        // Given
        Path graphFile = tempDir.resolve("services-graph.json");
        Files.writeString(graphFile, "{}");
        graphService.setGraphFilePath(graphFile.toString());

        Graph graph = createGraphWithUseCases();
        when(mockGraphStore.load(any())).thenReturn(graph);

        // When
        List<UseCaseDto> useCases = graphService.getUseCases();

        // Then
        assertThat(useCases).hasSize(2);
        assertThat(useCases.get(0).id()).isEqualTo("Authentication");
        assertThat(useCases.get(1).id()).isEqualTo("OrderCreation");
    }

    @Test
    void should_return_empty_list_when_no_usecases() throws IOException {
        // Given
        Path graphFile = tempDir.resolve("services-graph.json");
        Files.writeString(graphFile, "{}");
        graphService.setGraphFilePath(graphFile.toString());

        Graph graph = new Graph();
        when(mockGraphStore.load(any())).thenReturn(graph);

        // When
        List<UseCaseDto> useCases = graphService.getUseCases();

        // Then
        assertThat(useCases).isEmpty();
    }

    @Test
    void should_clear_cache_when_requested() throws IOException {
        // Given
        Path graphFile = tempDir.resolve("services-graph.json");
        Files.writeString(graphFile, "{}");
        graphService.setGraphFilePath(graphFile.toString());

        Graph graph1 = createTestGraph();
        Graph graph2 = createTestGraph();
        when(mockGraphStore.load(any())).thenReturn(graph1, graph2);

        // When
        Graph result1 = graphService.getGraph();
        graphService.clearCache();
        Graph result2 = graphService.getGraph();

        // Then - different instances after cache clear
        assertThat(result1).isNotSameAs(result2);
    }

    @Test
    void should_throw_invalid_graph_exception_when_file_malformed() throws IOException {
        // Given
        Path graphFile = tempDir.resolve("services-graph.json");
        Files.writeString(graphFile, "not valid json");
        graphService.setGraphFilePath(graphFile.toString());

        when(mockGraphStore.load(any())).thenThrow(new IOException("Invalid JSON"));

        // When/Then
        assertThatThrownBy(() -> graphService.getGraph())
                .isInstanceOf(InvalidGraphFileException.class)
                .hasMessageContaining("Invalid graph file format");
    }

    private Graph createTestGraph() {
        Graph graph = new Graph();
        Node node = new Node.Builder()
                .className("com.example.Service")
                .methodName("process")
                .methodDescriptor("()V")
                .type(NodeType.METHOD)
                .build();
        graph.addNode(node);
        return graph;
    }

    private Graph createGraphWithUseCases() {
        Graph graph = new Graph();

        // Add use cases (out of order to test sorting)
        UseCase orderCreation = new UseCase("OrderCreation");
        orderCreation.setEntryPointId("com.example.OrderController.create");
        orderCreation.addNodeId("node1");
        orderCreation.addNodeId("node2");

        UseCase authentication = new UseCase("Authentication");
        authentication.setEntryPointId("com.example.AuthController.login");
        authentication.addNodeId("node3");

        graph.addUseCase(orderCreation);
        graph.addUseCase(authentication);

        return graph;
    }
}
