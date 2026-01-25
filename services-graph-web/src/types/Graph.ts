/**
 * Graph type definitions matching Cytoscape.js format
 * Per ADR-016 from architecture.md
 */

export interface NodeData {
  id: string
  label: string
  className?: string
  methodName?: string
  methodDescriptor?: string
  type?: 'ENTRY_POINT' | 'METHOD' | 'OUTPUT_POINT'
  useCases?: string[]
  loc?: number // Lines of code
  sourceLocation?: {
    file: string
    line: number
  }
  entryPoint?: boolean
  entryPointType?: string
  outputPoint?: boolean
  outputPointType?: string
}

export interface Node {
  data: NodeData
}

export interface EdgeData {
  id: string
  source: string
  target: string
  type?: 'call' | 'inject'
}

export interface Edge {
  data: EdgeData
}

export interface GraphElements {
  nodes: Node[]
  edges: Edge[]
}

export interface GraphMetadata {
  projectName?: string
  analyzedAt?: string
  useCaseCount?: number
  nodeCount?: number
  edgeCount?: number
  entryPointCount?: number
  outputPointCount?: number
}

export interface UseCaseData {
  id: string
  name: string
  entryPointId?: string  // Optional - may be inferred from nodeIds
  nodeIds: string[]
}

export interface Graph {
  elements: GraphElements
  useCases?: UseCaseData[]
  metadata?: GraphMetadata
}
