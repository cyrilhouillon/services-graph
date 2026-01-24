package com.servicesgraph.cli.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for OpenAPI documentation generation.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void should_return_openapi_specification() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                // Verify OpenAPI structure
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.info").exists())
                .andExpect(jsonPath("$.paths").exists());
    }

    @Test
    void should_document_graph_endpoint() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths./api/graph").exists())
                .andExpect(jsonPath("$.paths./api/graph.get").exists())
                .andExpect(jsonPath("$.paths./api/graph.get.responses.200").exists())
                .andExpect(jsonPath("$.paths./api/graph.get.responses.404").exists());
    }

    @Test
    void should_document_usecases_endpoint() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths./api/usecases").exists())
                .andExpect(jsonPath("$.paths./api/usecases.get").exists())
                .andExpect(jsonPath("$.paths./api/usecases.get.responses.200").exists())
                .andExpect(jsonPath("$.paths./api/usecases.get.responses.404").exists());
    }

    @Test
    void should_include_tags() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags").isArray())
                .andExpect(jsonPath("$.tags[*].name", hasItem("Graph")))
                .andExpect(jsonPath("$.tags[*].name", hasItem("Use Cases")));
    }
}
