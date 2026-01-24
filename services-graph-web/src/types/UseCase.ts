/**
 * UseCase type definition
 * Represents an annotated use case in the analyzed project
 */

export interface UseCase {
  id: string
  entryPoint: string
  nodeCount: number
  coupledWith?: string[] // IDs of coupled use cases
}
