/**
 * Bytecode analysis components for extracting dependency information.
 *
 * <p>This package contains ASM-based visitors and analyzers that process compiled
 * Java class files to build the call graph. The main components are:</p>
 *
 * <ul>
 *   <li>{@link com.servicesgraph.core.analysis.BytecodeAnalyzer} - Main entry point
 *       for analyzing directories and JAR files</li>
 *   <li>{@link com.servicesgraph.core.analysis.ClassAnalyzer} - Parses a single
 *       class file using ASM to extract methods and calls</li>
 *   <li>{@link com.servicesgraph.core.analysis.AnalysisResult} - Container for
 *       analysis results including the graph and statistics</li>
 * </ul>
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * BytecodeAnalyzer analyzer = new BytecodeAnalyzer();
 * AnalysisResult result = analyzer.analyze(Path.of("target/classes"));
 *
 * Graph graph = result.getGraph();
 * System.out.println(result.getSummary());
 * }</pre>
 *
 * @see com.servicesgraph.core.model.Graph
 */
package com.servicesgraph.core.analysis;
