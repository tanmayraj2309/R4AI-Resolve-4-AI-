import { Activity, Clock, Database, ShieldAlert, ShieldCheck, Wrench } from 'lucide-react'
import type { ExecutionTrace } from '../types'

interface TraceInspectorProps {
  trace: ExecutionTrace | null
}

export function TraceInspector({ trace }: TraceInspectorProps) {
  if (!trace) {
    return (
      <div className="flex h-full flex-col items-center justify-center p-6 text-center text-slate-500">
        <Activity className="mb-2 h-8 w-8 text-slate-700" />
        <p className="text-sm font-medium text-slate-300">Execution Trace Inspector</p>
        <p className="mt-1 text-xs">
          Send a message or click an assistant reply to inspect router intent, RAG sources, scoped tools, and guardrails.
        </p>
      </div>
    )
  }

  return (
    <div className="flex h-full flex-col overflow-y-auto p-4 text-xs">
      <div className="mb-4 flex items-center justify-between border-b border-slate-800 pb-3">
        <div className="flex items-center gap-2 font-semibold text-slate-200">
          <Activity className="h-4 w-4 text-indigo-400" />
          Execution Trace
        </div>
        <span className="inline-flex items-center gap-1 rounded-md bg-slate-800 px-2 py-0.5 text-[11px] text-slate-300">
          <Clock className="h-3 w-3" />
          {trace.latencyMs} ms
        </span>
      </div>

      <div className="space-y-4">
        <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-3">
          <div className="text-[11px] uppercase tracking-wider text-slate-500">Router Intent</div>
          <div className="mt-1 flex items-center justify-between">
            <span className="font-mono text-sm font-semibold text-indigo-300">{trace.intent}</span>
            <span className="rounded bg-slate-800 px-1.5 py-0.5 text-[10px] text-slate-400">
              {trace.streamed ? 'Flux SSE Stream' : 'Tool-Loop Call'}
            </span>
          </div>
        </div>

        <div
          className={`rounded-xl border p-3 ${
            trace.securityBlocked
              ? 'border-rose-500/40 bg-rose-950/30 text-rose-200'
              : 'border-emerald-500/30 bg-emerald-950/20 text-emerald-200'
          }`}
        >
          <div className="flex items-center gap-1.5 font-semibold">
            {trace.securityBlocked ? <ShieldAlert className="h-4 w-4 text-rose-400" /> : <ShieldCheck className="h-4 w-4 text-emerald-400" />}
            {trace.securityBlocked ? 'Input Guardrail Blocked' : 'Guardrails Passed'}
          </div>
          {trace.securityReason && <p className="mt-1 text-[11px] text-rose-300">{trace.securityReason}</p>}
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-3">
          <div className="mb-2 flex items-center gap-1.5 font-semibold text-slate-300">
            <Database className="h-3.5 w-3.5 text-cyan-400" />
            Retrieved Policies ({trace.retrievedDocuments.length})
          </div>
          {trace.retrievedDocuments.length === 0 ? (
            <p className="text-slate-500">None retrieved for this intent.</p>
          ) : (
            <div className="flex flex-wrap gap-1.5">
              {trace.retrievedDocuments.map((doc) => (
                <span key={doc} className="rounded-md bg-cyan-500/15 px-2 py-0.5 font-mono text-[11px] text-cyan-300 ring-1 ring-cyan-500/30">
                  {doc}
                </span>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-3">
          <div className="mb-2 flex items-center gap-1.5 font-semibold text-slate-300">
            <Wrench className="h-3.5 w-3.5 text-amber-400" />
            Scoped Tools Executed ({trace.toolsUsed.length})
          </div>
          {trace.toolsUsed.length === 0 ? (
            <p className="text-slate-500">Zero tools exposed / called.</p>
          ) : (
            <div className="space-y-2">
              {trace.toolsUsed.map((tool, idx) => (
                <div key={`${tool}-${idx}`} className="rounded-lg bg-slate-900 p-2 font-mono text-[11px]">
                  <div className="font-semibold text-amber-300">{tool}</div>
                  {trace.toolArguments[idx] && (
                    <pre className="mt-1 overflow-x-auto text-[10px] text-slate-400">
                      {JSON.stringify(trace.toolArguments[idx], null, 2)}
                    </pre>
                  )}
                </div>
              ))}
            </div>
          )}
        </div>

        {trace.contextUsed && (
          <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-3">
            <div className="mb-1.5 font-semibold text-slate-300">Supplied RAG Context</div>
            <pre className="max-h-48 overflow-y-auto whitespace-pre-wrap rounded-lg bg-slate-900 p-2 text-[10px] leading-relaxed text-slate-400">
              {trace.contextUsed}
            </pre>
          </div>
        )}
      </div>
    </div>
  )
}
