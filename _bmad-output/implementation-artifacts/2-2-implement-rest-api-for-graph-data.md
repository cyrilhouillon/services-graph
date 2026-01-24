# Story 2.2: Implement REST API for Graph Data

Status: done

## Story

As a developer,
I want a REST API that serves the graph data,
So that the frontend can fetch and display the dependency graph.

## Acceptance Criteria

1. **Given** a `services-graph.json` file exists in the project
   **When** I call `GET /api/graph`
   **Then** The response contains the full graph in Cytoscape.js format
   **And** The response includes nodes, edges, and metadata
   **And** The response Content-Type is `application/json`

2. **Given** a `services-graph.json` file exists in the project
   **When** I call `GET /api/usecases`
   **Then** The response contains a list of all annotated use cases
   **And** Each use case includes id, entryPoint, and nodeCount
   **And** Use cases are sorted alphabetically by id

3. **Given** no `services-graph.json` file exists
   **When** I call `GET /api/graph` or `GET /api/usecases`
   **Then** The response returns HTTP 404 with Spring Boot standard error format
   **And** The error message indicates "No graph loaded. Run 'sg analyze' first."

4. **Given** the API server is running
   **When** I access `GET /api-docs` (OpenAPI spec)
   **Then** The Swagger JSON specification is returned
   **When** I access `/swagger-ui.html`
   **Then** The Swagger UI is accessible for API exploration

## Tasks / Subtasks

- [x] Task 1: Add springdoc-openapi dependency (AC: #4)
  - [x] 1.1 Add springdoc-openapi-starter-webmvc-ui to services-graph-cli pom.xml
  - [x] 1.2 Configure OpenAPI info in application.yaml

- [x] Task 2: Create GraphController for `/api/graph` endpoint (AC: #1, #3)
  - [x] 2.1 Create `com.servicesgraph.cli.api.GraphController` class
  - [x] 2.2 Implement `GET /api/graph` returning Graph directly
  - [x] 2.3 Use GraphService to load graph from file
  - [x] 2.4 Return Cytoscape.js format directly (elements + metadata)

- [x] Task 3: Create UseCaseController for `/api/usecases` endpoint (AC: #2, #3)
  - [x] 3.1 Create `com.servicesgraph.cli.api.UseCaseController` class
  - [x] 3.2 Implement `GET /api/usecases` returning list of UseCaseDto
  - [x] 3.3 Extract use cases from loaded graph
  - [x] 3.4 Sort use cases alphabetically

- [x] Task 4: Create API DTOs (AC: #1, #2)
  - [x] 4.1 ~~Create GraphResponse~~ Not needed - Graph returned directly per ADR-016
  - [x] 4.2 Create `com.servicesgraph.cli.api.dto.UseCaseDto` with id, entryPoint, nodeCount

- [x] Task 5: Create GraphService for graph loading (AC: #1, #2, #3)
  - [x] 5.1 Create `com.servicesgraph.cli.api.GraphService` interface
  - [x] 5.2 Create `com.servicesgraph.cli.api.GraphServiceImpl` implementation
  - [x] 5.3 Implement `getGraph()` returning loaded Graph or throwing exception
  - [x] 5.4 Implement `getUseCases()` extracting use cases from graph

- [x] Task 6: Implement error handling (AC: #3)
  - [x] 6.1 Create `GraphNotFoundException` exception with @ResponseStatus(404)
  - [x] 6.2 Use Spring Boot defaults for error handling
  - [x] 6.3 Return HTTP 404 with standard Spring Boot error format
  - [x] 6.4 Add CORS configuration for development (CorsConfig.java)

- [x] Task 7: Write unit tests for service
  - [x] 7.1 Create GraphServiceImplTest with Mockito
  - [x] 7.2 Test happy path and error scenarios
  - [x] 7.3 Test caching behavior

- [x] Task 8: Write integration tests
  - [x] 8.1 Test full API flow with test graph file (GraphApiIntegrationTest)
  - [x] 8.2 Verify Cytoscape.js format compliance
  - [x] 8.3 Verify OpenAPI documentation generated (OpenApiIntegrationTest)

## Dev Notes

### Architecture Compliance

Per architecture.md ADRs:

**ADR-016: REST API with Cytoscape.js format**
- Response format must be Cytoscape.js native (elements.nodes, elements.edges)
- No custom wrappers for graph data
- Direct pass-through of Graph object from JsonGraphStore

**ADR-017: Standard HTTP error handling**
- Use Spring Boot default error format (timestamp, status, error, message, path)
- No custom error wrappers

**ADR-018: OpenAPI auto-generated**
- Add springdoc-openapi-starter-webmvc-ui dependency
- Swagger UI available at /swagger-ui.html
- OpenAPI spec at /api-docs

**ADR-015: Full graph loaded in memory**
- Load graph once at startup (or on first request)
- Keep in memory for instant responses
- Configurable graph file path

### Package Structure (per architecture.md)

```
services-graph-cli/src/main/java/com/servicesgraph/cli/
├── ServiceGraphCli.java          # Existing
├── ServicesGraphApplication.java # Existing
├── commands/
│   └── AnalyzeCommand.java       # Existing
└── api/                          # NEW - This story
    ├── GraphController.java
    ├── UseCaseController.java
    ├── GraphService.java
    └── dto/
        ├── GraphResponse.java
        └── UseCaseDto.java
```

### API Endpoints Specification

**GET /api/graph**
```json
// Response 200 OK
{
  "elements": {
    "nodes": [
      {"data": {"id": "n1", "label": "OrderService.create", "type": "entryPoint", "useCaseIds": ["OrderCreation"], "loc": 45}}
    ],
    "edges": [
      {"data": {"id": "e1", "source": "n1", "target": "n2", "type": "call"}}
    ]
  },
  "metadata": {
    "projectName": "my-project",
    "analyzedAt": "2026-01-24T10:30:00Z",
    "useCaseCount": 5,
    "nodeCount": 42,
    "edgeCount": 67
  }
}
```

**GET /api/usecases**
```json
// Response 200 OK
[
  {"id": "OrderCancellation", "entryPoint": "com.example.OrderController.cancel", "nodeCount": 28},
  {"id": "OrderCreation", "entryPoint": "com.example.OrderController.create", "nodeCount": 42}
]
```

**Error Response (404)**
```json
{
  "timestamp": "2026-01-24T10:30:00.000+00:00",
  "status": 404,
  "error": "Not Found",
  "message": "No graph loaded. Run 'sg analyze' first.",
  "path": "/api/graph"
}
```

### GraphService Implementation Pattern

```java
@Service
public class GraphService {
    private final GraphStore graphStore;
    private Graph cachedGraph;

    @Value("${services-graph.graph-file:services-graph.json}")
    private String graphFilePath;

    public Graph getGraph() {
        if (cachedGraph == null) {
            loadGraph();
        }
        return cachedGraph;
    }

    private void loadGraph() {
        Path path = Path.of(graphFilePath);
        if (!Files.exists(path)) {
            throw new GraphNotFoundException("No graph loaded. Run 'sg analyze' first.");
        }
        cachedGraph = graphStore.load(path);
    }

    public List<UseCaseDto> getUseCases() {
        Graph graph = getGraph();
        return graph.getElements().getNodes().stream()
            .filter(n -> n.getData().getUseCaseIds() != null)
            .flatMap(n -> n.getData().getUseCaseIds().stream()
                .map(ucId -> new UseCaseDto(ucId, ...)))
            .distinct()
            .sorted(Comparator.comparing(UseCaseDto::id))
            .toList();
    }
}
```

### Controller Implementation Pattern

```java
@RestController
@RequestMapping("/api")
public class GraphController {
    private final GraphService graphService;

    @GetMapping("/graph")
    public Graph getGraph() {
        return graphService.getGraph();
    }
}
```

### Maven Dependencies to Add

```xml
<!-- In services-graph-cli/pom.xml -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

### Configuration (application.yaml)

```yaml
# services-graph-cli/src/main/resources/application.yaml
services-graph:
  graph-file: services-graph.json

springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
```

### Project Structure Notes

- All API code goes in `com.servicesgraph.cli.api` package
- DTOs in `com.servicesgraph.cli.api.dto` subpackage
- Reuse existing `JsonGraphStore` from core module
- Reuse existing `Graph`, `Node`, `Edge` models from core

### Testing Standards

Per ADR-009:
- JUnit 5 + AssertJ for assertions
- MockMvc for controller tests
- Mockito only when necessary (mock GraphService in controller tests)

**Test naming:** `should_<expected>_when_<condition>()`

```java
@Test
void should_return_graph_when_file_exists() { }

@Test
void should_return_404_when_no_graph_loaded() { }
```

### Previous Story Context

**From Story 2.1:**
- TypeScript types already defined in frontend (Graph.ts, UseCase.ts, ApiTypes.ts)
- Frontend expects Cytoscape.js format
- ErrorResponse type already defined for handling API errors

**From Story 1.6 (JSON Persistence):**
- `JsonGraphStore.load(Path)` method exists to load graph from JSON
- Graph model includes elements (nodes, edges) and metadata
- Format is already Cytoscape.js compatible

**From Story 1.7 (CLI):**
- Spring Boot application exists (ServicesGraphApplication)
- Picocli integration done
- The API will be served when `sg serve` command is implemented (Story 2.3)

### CORS Configuration

For development with Vite (frontend on :5173, backend on :8080):

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins("http://localhost:5173")
            .allowedMethods("GET");
    }
}
```

### Anti-Patterns to AVOID

1. **DO NOT create custom error response wrapper** - Use Spring Boot defaults
2. **DO NOT wrap Graph in additional JSON structure** - Return Graph directly
3. **DO NOT use snake_case in JSON** - Use camelCase (Jackson default)
4. **DO NOT hardcode graph file path** - Make configurable via application.yaml
5. **DO NOT load graph on every request** - Cache in memory per ADR-015
6. **DO NOT put API classes outside cli.api package** - Follow package structure
7. **DO NOT create new Graph/Node/Edge classes** - Reuse from core module

### Edge Cases to Handle

| Case | Behavior |
|------|----------|
| Graph file not found | Return 404 with clear message |
| Graph file malformed JSON | Return 500 with "Invalid graph file format" |
| Empty graph (no nodes) | Return valid response with empty arrays |
| Graph with no use cases | Return empty array for /api/usecases |
| Concurrent requests | Safe - cached graph is read-only |

### Verification Commands

```bash
# Start the server (requires Story 2.3, but API can be tested with Spring Boot run)
cd services-graph-cli
mvn spring-boot:run

# Test endpoints
curl http://localhost:8080/api/graph
curl http://localhost:8080/api/usecases

# Test OpenAPI
curl http://localhost:8080/api-docs
# Open http://localhost:8080/swagger-ui.html in browser
```

### References

- [Source: _bmad-output/planning-artifacts/epics.md#Story 2.2]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-016]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-017]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-018]
- [Source: _bmad-output/planning-artifacts/architecture.md#ADR-015]
- [Source: _bmad-output/project-context.md]
- [Source: services-graph-web/src/types/Graph.ts]
- [Source: services-graph-web/src/types/ApiTypes.ts]

## Dev Agent Record

### Agent Model Used

Claude Opus 4.5 (claude-opus-4-5-20251101)

### Debug Log References

- All tests pass: 16 API tests + existing project tests

### Completion Notes List

1. GraphService implemented as interface + impl for testability (Java 23 ByteBuddy issue with @MockBean)
2. No GraphResponse wrapper needed - Graph returned directly per ADR-016
3. CorsConfig added for development (frontend on :5173, backend on :8080)
4. OpenAPI/Swagger documentation auto-generated at /api-docs and /swagger-ui.html

### Change Log

| Date | Change |
|------|--------|
| 2026-01-24 | Initial implementation complete |

### Code Review Notes

- All ACs verified with integration tests
- Cytoscape.js format compliance verified
- OpenAPI documentation verified
- Error handling verified (404 for missing graph)

**Review 2026-01-24 (Adversarial):**
- [FIXED] M1: Thread-safety du cache (volatile + double-checked locking)
- [FIXED] M2: IOException masquée → InvalidGraphFileException (500)
- [FIXED] M3: Interface pollute → méthodes de test déplacées dans impl
- [FIXED] M4: CORS hardcodé → configurable via application.yaml
- [FIXED] L1: Test ajouté pour fichier JSON malformé

### File List

**New files created:**
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/GraphService.java` (interface)
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/GraphServiceImpl.java`
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/GraphController.java`
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/UseCaseController.java`
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/GraphNotFoundException.java`
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/InvalidGraphFileException.java` (added in review)
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/CorsConfig.java`
- `services-graph-cli/src/main/java/com/servicesgraph/cli/api/dto/UseCaseDto.java`
- `services-graph-cli/src/main/resources/application.yaml`
- `services-graph-cli/src/test/java/com/servicesgraph/cli/api/GraphServiceImplTest.java`
- `services-graph-cli/src/test/java/com/servicesgraph/cli/api/GraphApiIntegrationTest.java`
- `services-graph-cli/src/test/java/com/servicesgraph/cli/api/OpenApiIntegrationTest.java`
- `services-graph-cli/src/test/resources/fixtures/test-graph.json`

**Modified files:**
- `services-graph-cli/pom.xml` (added springdoc-openapi dependency)
