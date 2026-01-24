package com.servicesgraph.cli.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the Graph API.
 *
 * <p>Tests the full API flow with a real graph file and verifies
 * Cytoscape.js format compliance.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class GraphApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GraphServiceImpl graphService;

    @BeforeEach
    void setUp() throws Exception {
        graphService.clearCache();
        // Use ClassPathResource to get the correct path regardless of OS
        ClassPathResource resource = new ClassPathResource("fixtures/test-graph.json");
        graphService.setGraphFilePath(resource.getFile().getAbsolutePath());
    }

    @Test
    void should_return_graph_in_cytoscape_format() throws Exception {
        mockMvc.perform(get("/api/graph"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                // Verify Cytoscape.js structure: elements.nodes and elements.edges
                .andExpect(jsonPath("$.elements").exists())
                .andExpect(jsonPath("$.elements.nodes").isArray())
                .andExpect(jsonPath("$.elements.edges").isArray())
                // Verify node structure: { data: { id, label, ... } }
                .andExpect(jsonPath("$.elements.nodes[0].data").exists())
                .andExpect(jsonPath("$.elements.nodes[0].data.id").exists())
                .andExpect(jsonPath("$.elements.nodes[0].data.label").exists())
                // Verify edge structure: { data: { id, source, target } }
                .andExpect(jsonPath("$.elements.edges[0].data").exists())
                .andExpect(jsonPath("$.elements.edges[0].data.source").exists())
                .andExpect(jsonPath("$.elements.edges[0].data.target").exists())
                // Verify metadata
                .andExpect(jsonPath("$.metadata").exists())
                .andExpect(jsonPath("$.metadata.projectName", is("test-project")));
    }

    @Test
    void should_return_usecases_sorted_alphabetically() throws Exception {
        mockMvc.perform(get("/api/usecases"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                // Verify sorted alphabetically
                .andExpect(jsonPath("$[0].id", is("Authentication")))
                .andExpect(jsonPath("$[1].id", is("OrderCreation")))
                // Verify fields
                .andExpect(jsonPath("$[0].entryPoint").exists())
                .andExpect(jsonPath("$[0].nodeCount").isNumber());
    }

    @Test
    void should_return_usecase_with_correct_node_count() throws Exception {
        mockMvc.perform(get("/api/usecases"))
                .andExpect(status().isOk())
                // OrderCreation has 2 nodes, Authentication has 1
                .andExpect(jsonPath("$[?(@.id == 'OrderCreation')].nodeCount", contains(2)))
                .andExpect(jsonPath("$[?(@.id == 'Authentication')].nodeCount", contains(1)));
    }

    @Test
    void should_return_graph_nodes_with_usecases_array() throws Exception {
        mockMvc.perform(get("/api/graph"))
                .andExpect(status().isOk())
                // Verify nodes have useCases array
                .andExpect(jsonPath("$.elements.nodes[?(@.data.type == 'ENTRY_POINT')].data.useCases").exists());
    }

    @Test
    void should_return_404_when_graph_file_not_found() throws Exception {
        // Given
        graphService.clearCache();
        graphService.setGraphFilePath("nonexistent-file.json");

        // When/Then
        mockMvc.perform(get("/api/graph"))
                .andExpect(status().isNotFound());
    }

    @Test
    void should_return_404_for_usecases_when_graph_not_loaded() throws Exception {
        // Given
        graphService.clearCache();
        graphService.setGraphFilePath("nonexistent-file.json");

        // When/Then
        mockMvc.perform(get("/api/usecases"))
                .andExpect(status().isNotFound());
    }
}
