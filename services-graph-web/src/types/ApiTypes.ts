/**
 * API response types
 * Matches Spring Boot REST API format
 */

import type { Graph } from './Graph'
import type { UseCase } from './UseCase'

export interface GraphResponse extends Graph {}

export interface UseCasesResponse {
  useCases: UseCase[]
}

/**
 * Spring Boot standard error response format
 */
export interface ErrorResponse {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
}
