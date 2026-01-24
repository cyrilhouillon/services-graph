# Services Graph

A toolkit for living documentation in legacy services layers architecture. Analyzes Java bytecode to build a call graph and visualize use case dependencies.

## Features

- Static bytecode analysis (Java 8+)
- `@UseCase` annotation for marking entry points
- Call graph construction with method-level granularity
- JSON export in Cytoscape.js format
- CLI tool for analysis

## Prerequisites

- Java 21+
- Maven 3.8+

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
  --output graph.json

# Analyze the project itself (dogfooding)
java -jar services-graph-cli/target/services-graph-cli-1.0.0-SNAPSHOT.jar analyze \
  --input services-graph-core/target/services-graph-core-1.0.0-SNAPSHOT.jar \
  --output output/graph.json
```

## Project Structure

```
services-graph/
├── services-graph-annotations/   # @UseCase annotation (zero dependencies)
├── services-graph-core/          # Bytecode analysis engine
├── services-graph-cli/           # Command-line interface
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
