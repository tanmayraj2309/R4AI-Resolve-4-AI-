import type {
  CustomerOrder,
  EvalRunSummary,
  GoldenCase,
  HealthStatus,
  HybridSearchHit,
  PendingAction,
  PolicyDocument,
  StreamEventPayload,
} from '../types'

async function requestJson<T>(url: string, init?: RequestInit): Promise<T> {
  const res = await fetch(url, init)
  if (!res.ok) {
    let message = `HTTP ${res.status}`
    try {
      const body = (await res.json()) as { message?: string }
      if (body?.message) {
        message = body.message
      }
    } catch {
      // ignore non-json error body
    }
    throw new Error(message)
  }
  return (await res.json()) as T
}

export const api = {
  getHealth: () => requestJson<HealthStatus>('/api/health'),

  getHistory: (sessionId: string, userId: string) =>
    requestJson<Array<{ id: number; role: 'USER' | 'ASSISTANT'; content: string; hasAttachment: boolean; traceJson: string | null }>>(
      `/api/chat/history/${encodeURIComponent(sessionId)}?userId=${encodeURIComponent(userId)}`
    ),

  clearHistory: async (sessionId: string, userId: string) => {
    const res = await fetch(`/api/chat/history/${encodeURIComponent(sessionId)}?userId=${encodeURIComponent(userId)}`, {
      method: 'DELETE',
    })
    if (!res.ok) {
      throw new Error(`Failed to clear history (${res.status})`)
    }
  },

  streamChat: async (
    params: { message: string; sessionId: string; userId: string; image?: File | null },
    onEvent: (event: StreamEventPayload) => void
  ) => {
    const form = new FormData()
    form.append('message', params.message)
    form.append('sessionId', params.sessionId)
    form.append('userId', params.userId)
    if (params.image) {
      form.append('image', params.image)
    }

    const response = await fetch('/api/chat/stream', {
      method: 'POST',
      body: form,
    })

    if (!response.ok || !response.body) {
      throw new Error(`Stream connection failed (${response.status})`)
    }

    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { value, done } = await reader.read()
      if (done) {
        break
      }
      buffer += decoder.decode(value, { stream: true })
      const blocks = buffer.split('\n\n')
      buffer = blocks.pop() ?? ''

      for (const block of blocks) {
        const dataLines = block
          .split('\n')
          .filter((line) => line.startsWith('data:'))
          .map((line) => line.slice(5).trim())
        if (dataLines.length === 0) {
          continue
        }
        const jsonText = dataLines.join('\n')
        try {
          const parsed = JSON.parse(jsonText) as StreamEventPayload
          onEvent(parsed)
        } catch {
          // skip malformed SSE chunk
        }
      }
    }

    const trailing = decoder.decode()
    if (trailing.trim().startsWith('data:')) {
      try {
        const parsed = JSON.parse(trailing.trim().slice(5).trim()) as StreamEventPayload
        onEvent(parsed)
      } catch {
        // ignore trailing fragment
      }
    }
  },

  getOrders: (userId?: string) =>
    requestJson<CustomerOrder[]>(userId ? `/api/orders?userId=${encodeURIComponent(userId)}` : '/api/orders'),

  getActions: (userId: string) =>
    requestJson<PendingAction[]>(`/api/actions?userId=${encodeURIComponent(userId)}`),

  approveAction: (actionId: string, userId: string) =>
    requestJson<PendingAction>(`/api/actions/${encodeURIComponent(actionId)}/approve?userId=${encodeURIComponent(userId)}`, {
      method: 'POST',
    }),

  rejectAction: (actionId: string, userId: string) =>
    requestJson<PendingAction>(`/api/actions/${encodeURIComponent(actionId)}/reject?userId=${encodeURIComponent(userId)}`, {
      method: 'POST',
    }),

  getPolicies: () => requestJson<PolicyDocument[]>('/api/policies'),

  upsertPolicy: (payload: { sourceKey: string; title: string; category: string; content: string }) =>
    requestJson<PolicyDocument>('/api/policies', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    }),

  reindexPolicies: () =>
    requestJson<{ indexed: boolean }>('/api/policies/reindex', {
      method: 'POST',
    }),

  searchPolicies: (q: string, category?: string, topK = 4, threshold = 0.35) => {
    const params = new URLSearchParams({
      q,
      topK: String(topK),
      threshold: String(threshold),
    })
    if (category && category.trim()) {
      params.set('category', category.trim())
    }
    return requestJson<HybridSearchHit[]>(`/api/policies/search?${params.toString()}`)
  },

  getEvalDataset: () => requestJson<GoldenCase[]>('/api/evals/dataset'),

  runEvals: () =>
    requestJson<EvalRunSummary>('/api/evals/run', {
      method: 'POST',
    }),

  getEvalRuns: () => requestJson<EvalRunSummary[]>('/api/evals/runs'),
}
