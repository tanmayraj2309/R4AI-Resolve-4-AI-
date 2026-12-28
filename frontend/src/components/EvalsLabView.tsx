import { useEffect, useState } from 'react'
import { CheckCircle2, FlaskConical, Play, XCircle } from 'lucide-react'
import { api } from '../api/client'
import type { EvalRunSummary, GoldenCase } from '../types'

export function EvalsLabView() {
  const [dataset, setDataset] = useState<GoldenCase[]>([])
  const [runs, setRuns] = useState<EvalRunSummary[]>([])
  const [activeRun, setActiveRun] = useState<EvalRunSummary | null>(null)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    Promise.all([api.getEvalDataset(), api.getEvalRuns()])
      .then(([ds, history]) => {
        setDataset(ds)
        setRuns(history)
        if (history.length > 0) {
          setActiveRun(history[0])
        }
      })
      .catch(() => {})
  }, [])

  async function handleRunSuite() {
    setRunning(true)
    setError(null)
    try {
      const summary = await api.runEvals()
      setActiveRun(summary)
      setRuns((prev) => [summary, ...prev])
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Eval run failed')
    } finally {
      setRunning(false)
    }
  }

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-lg font-semibold text-white">AI Evals &amp; Guardrails Lab</h2>
          <p className="text-xs text-slate-400">
            4-Layer Pipeline (Lecture 18): Golden Dataset → Deterministic Assertions → LLM-as-a-Judge → Score &ge; 4 Gate
          </p>
        </div>
        <button
          type="button"
          onClick={handleRunSuite}
          disabled={running}
          className="inline-flex items-center gap-2 rounded-xl bg-indigo-600 px-4 py-2 text-xs font-semibold text-white hover:bg-indigo-500 disabled:opacity-50"
        >
          <Play className="h-3.5 w-3.5" />
          {running ? 'Running Golden Suite...' : `Run Golden Suite (${dataset.length} Cases)`}
        </button>
      </div>

      {error && (
        <div className="mb-4 rounded-xl border border-rose-500/40 bg-rose-950/30 p-3 text-xs text-rose-200">{error}</div>
      )}

      {activeRun && (
        <div className="mb-6 space-y-4">
          <div className="grid gap-4 sm:grid-cols-4">
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-4">
              <div className="text-xs text-slate-400">Pass Rate</div>
              <div className="mt-1 text-2xl font-bold text-white">
                {activeRun.passedCases} / {activeRun.totalCases}
              </div>
            </div>
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-4">
              <div className="text-xs text-slate-400">Avg Judge Score</div>
              <div className="mt-1 text-2xl font-bold text-indigo-300">{activeRun.averageJudgeScore} / 5</div>
            </div>
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-4">
              <div className="text-xs text-slate-400">Quality Gate</div>
              <div className="mt-1 text-2xl font-bold text-emerald-400">&ge; {activeRun.passThreshold}</div>
            </div>
            <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-4">
              <div className="text-xs text-slate-400">Recent Runs Stored</div>
              <div className="mt-1 text-2xl font-bold text-slate-200">{runs.length}</div>
            </div>
          </div>

          <div className="space-y-3">
            {activeRun.cases.map((c) => (
              <div key={c.caseId} className="rounded-2xl border border-slate-800 bg-slate-900/50 p-4 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2 font-semibold text-white">
                    {c.overallPass ? (
                      <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                    ) : (
                      <XCircle className="h-4 w-4 text-rose-400" />
                    )}
                    <span className="font-mono text-indigo-300">{c.caseId}</span>
                    <span>{c.question}</span>
                  </div>
                  <div className="flex gap-1.5 font-mono text-[10px]">
                    <span className={`rounded px-2 py-0.5 ${c.deterministicPass ? 'bg-emerald-500/15 text-emerald-300' : 'bg-rose-500/15 text-rose-300'}`}>
                      Det: {c.deterministicPass ? 'PASS' : 'FAIL'}
                    </span>
                    <span className={`rounded px-2 py-0.5 ${c.qualityPass ? 'bg-emerald-500/15 text-emerald-300' : 'bg-rose-500/15 text-rose-300'}`}>
                      Judge: {c.qualityPass ? 'PASS' : 'FAIL'}
                    </span>
                  </div>
                </div>

                <p className="mt-2 rounded-lg bg-slate-950/70 p-2.5 text-slate-300">{c.answer}</p>
                <p className="mt-1.5 text-slate-400">Deterministic check: {c.deterministicDetails}</p>

                <div className="mt-2 flex flex-wrap gap-2 font-mono text-[10px] text-slate-300">
                  <span className="rounded bg-slate-800 px-2 py-0.5">Relevance: {c.judgeScore.relevance}</span>
                  <span className="rounded bg-slate-800 px-2 py-0.5">Correctness: {c.judgeScore.correctness}</span>
                  <span className="rounded bg-slate-800 px-2 py-0.5">Faithfulness: {c.judgeScore.faithfulness}</span>
                  <span className="rounded bg-slate-800 px-2 py-0.5">Helpfulness: {c.judgeScore.helpfulness}</span>
                  <span className="rounded bg-slate-800 px-2 py-0.5">HallucinationFree: {c.judgeScore.hallucinationFree}</span>
                </div>
                <p className="mt-1.5 text-slate-400">Judge rationale: {c.judgeScore.reason}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      <div>
        <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-200">
          <FlaskConical className="h-4 w-4 text-slate-400" />
          Golden Dataset Cases ({dataset.length})
        </h3>
        <div className="grid gap-3 md:grid-cols-2">
          {dataset.map((gc) => (
            <div key={gc.id} className="rounded-xl border border-slate-800 bg-slate-900/40 p-3.5 text-xs">
              <div className="flex items-center justify-between font-mono">
                <span className="font-semibold text-indigo-300">{gc.id}</span>
                <span className="text-[11px] text-slate-400">{gc.userId}</span>
              </div>
              <p className="mt-1 font-medium text-slate-200">{gc.question}</p>
              <div className="mt-2 flex flex-wrap gap-1.5 font-mono text-[10px] text-slate-400">
                {gc.expectedSource && <span className="rounded bg-cyan-500/15 px-1.5 py-0.5 text-cyan-300">src:{gc.expectedSource}</span>}
                {gc.expectedTool && <span className="rounded bg-amber-500/15 px-1.5 py-0.5 text-amber-300">tool:{gc.expectedTool}</span>}
                {gc.expectedToolArgument && <span className="rounded bg-slate-800 px-1.5 py-0.5">arg:{gc.expectedToolArgument}</span>}
                {gc.expectedBlocked && <span className="rounded bg-rose-500/15 px-1.5 py-0.5 text-rose-300">expect:BLOCKED</span>}
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
