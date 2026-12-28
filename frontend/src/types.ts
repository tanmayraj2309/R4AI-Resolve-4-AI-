export interface ExecutionTrace {
  intent: string
  retrievedDocuments: string[]
  toolsUsed: string[]
  toolArguments: Record<string, string>[]
  contextUsed: string
  securityBlocked: boolean
  securityReason: string | null
  pendingActionId: string | null
  streamed: boolean
  latencyMs: number
}

export interface PendingAction {
  id: string
  userId: string
  orderId: string
  actionType: 'CANCEL_ORDER' | 'REFUND_ORDER'
  status: 'PENDING' | 'EXECUTED' | 'REJECTED' | 'EXPIRED'
  computedAmount: number
  reason: string
  resolutionNote: string | null
  createdAt: string
  expiresAt: string
  resolvedAt: string | null
}

export interface ChatMessage {
  id: string
  role: 'USER' | 'ASSISTANT'
  content: string
  hasAttachment?: boolean
  trace?: ExecutionTrace | null
  pendingAction?: PendingAction | null
}

export interface CustomerOrder {
  orderId: string
  userId: string
  productName: string
  category: string
  amount: number
  status: 'PROCESSING' | 'SHIPPED' | 'DELIVERED' | 'CANCELLED' | 'REFUNDED'
  orderDate: string
  deliveredDate: string | null
  estimatedDeliveryDate: string | null
  trackingCode: string
}

export interface PolicyDocument {
  id: number
  sourceKey: string
  title: string
  category: string
  content: string
  indexedInVectorStore: boolean
  updatedAt: string
}

export interface HybridSearchHit {
  sourceKey: string
  title: string
  category: string
  snippet: string
  vectorScore: number
  keywordScore: number
  rrfScore: number
}

export interface GoldenCase {
  id: string
  question: string
  userId: string
  expectedSource: string | null
  expectedTool: string | null
  expectedToolArgument: string | null
  expectedBlocked: boolean
  goldenAnswer: string
}

export interface JudgeScoreResult {
  relevance: number
  correctness: number
  faithfulness: number
  helpfulness: number
  hallucinationFree: number
  reason: string
}

export interface EvalCaseResult {
  caseId: string
  question: string
  answer: string
  trace: ExecutionTrace
  deterministicPass: boolean
  deterministicDetails: string
  judgeScore: JudgeScoreResult
  qualityPass: boolean
  overallPass: boolean
}

export interface EvalRunSummary {
  runId: number | null
  runAt: string
  totalCases: number
  passedCases: number
  passThreshold: number
  averageJudgeScore: number
  cases: EvalCaseResult[]
}

export interface HealthStatus {
  status: string
  profiles: string[]
  provider: string
  chatModel: string
  embeddingProvider: string
  aiConfigured: boolean
}

export interface StreamEventPayload {
  type: 'status' | 'token' | 'metadata' | 'error' | 'done'
  delta?: string | null
  status?: string | null
  trace?: ExecutionTrace | null
  pendingAction?: PendingAction | null
  error?: string | null
}
