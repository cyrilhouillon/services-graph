# Services Graph

A toolkit for living documentation in legacy services layers architecture. Analyzes Java bytecode to build a call graph and visualize use case dependencies.

## Features

- Static bytecode analysis (Java 8+)
- `@UseCase` annotation for marking entry points
- Call graph construction with method-level granularity
- JSON export in Cytoscape.js format
- CLI tool for analysis and visualization
- **Web UI** with interactive graph visualization (Cytoscape.js)
- Use case list with color-coded indicators
- Click-to-navigate from graph nodes to source code

## Prerequisites

- Java 21+
- Maven 3.9+
- Node.js 20 LTS (for frontend development only)

## Quick Start

### Build the project

```bash
# Build all modules
mvn clean install

# Build without tests (faster)
mvn clean install -DskipTests
```

### Run the CLI

```bash
# After build, the executable JAR is in services-graph-cli/target/
java -jar services-graph-cli/target/services-graph-cli-1.0.0-SNAPSHOT.jar --help

# Analyze a JAR file
java -jar services-graph-cli/target/services-graph-cli-1.0.0-SNAPSHOT.jar analyze \
  --input /path/to/your-project.jar \
  --output services-graph.json

# Analyze the project itself (dogfooding)
java -jar services-graph-cli/target/services-graph-cli-1.0.0-SNAPSHOT.jar analyze \
  --input services-graph-core/target/services-graph-core-1.0.0-SNAPSHOT.jar \
  --output services-graph.json
```

### View the Graph in Browser

```bash
# Start the web server (after running analyze)
java -jar services-graph-cli/target/services-graph-cli-1.0.0-SNAPSHOT.jar serve

# Open http://localhost:8080 in your browser

# Use a custom port
java -jar services-graph-cli/target/services-graph-cli-1.0.0-SNAPSHOT.jar serve --port 3000
```

## Project Structure

```
services-graph/
├── services-graph-annotations/   # @UseCase annotation (zero dependencies)
├── services-graph-core/          # Bytecode analysis engine
├── services-graph-cli/           # CLI + REST API + bundled frontend
├── services-graph-web/           # Vue 3 frontend (TypeScript + Cytoscape.js)
└── services-graph-maven-plugin/  # Maven plugin (Epic 6)
```

## Modules

### services-graph-annotations
Zero-dependency module containing the `@UseCase` annotation. Add this to your project to mark entry points.

```xml
<dependency>
    <groupId>com.servicesgraph</groupId>
    <artifactId>services-graph-annotations</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### services-graph-core
Analysis engine using ASM for bytecode parsing. Contains:
- `BytecodeAnalyzer` - Scans JAR files and builds call graph
- `CallGraph` - Domain model for nodes and edges
- `JsonGraphStore` - Persistence in Cytoscape.js format

### services-graph-cli
Spring Boot CLI application with Picocli commands:
- `analyze` - Analyze a JAR and output the call graph
- `serve` - Start web server for graph visualization

The CLI bundles the Vue frontend and serves it at `http://localhost:8080`.

### services-graph-web
Vue 3 + TypeScript frontend for graph visualization:
- Cytoscape.js with force-directed layout (fcose)
- Use case sidebar with color indicators
- Node details panel with source code navigation
- Dark theme (GitHub Soft Dark)

## Development

### Run tests

```bash
# Run all tests
mvn test

# Run tests for a specific module
mvn test -pl services-graph-core

# Run a specific test class
mvn test -pl services-graph-core -Dtest=BytecodeAnalyzerTest
```

### Frontend development

```bash
# Install dependencies
cd services-graph-web
npm install

# Start dev server (hot reload)
npm run dev
# Frontend runs on http://localhost:5173

# Run frontend tests
npm test

# Type check
npm run type-check

# Build for production
npm run build

# Build and copy to CLI (for bundled JAR)
npm run build
cp -r dist/* ../services-graph-cli/src/main/resources/static/
```

**Dev mode setup:** Run backend and frontend separately:
```bash
# Terminal 1: Start backend API
cd services-graph-cli
mvn spring-boot:run

# Terminal 2: Start frontend dev server
cd services-graph-web
npm run dev

# Open http://localhost:5173 (Vite proxies API calls to :8080)
```

### Code style

See [docs/code-review-checklist.md](docs/code-review-checklist.md) for coding standards and review guidelines.

## Output Format

The analysis outputs JSON in Cytoscape.js format:

```json
{
  "elements": {
    "nodes": [
      { "data": { "id": "com.example.Service.method()", "type": "METHOD" } }
    ],
    "edges": [
      { "data": { "source": "...", "target": "...", "type": "CALLS" } }
    ]
  }
}
```

## License

[To be defined]
