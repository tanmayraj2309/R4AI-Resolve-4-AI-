import { Bot, BookOpen, CheckSquare, FlaskConical, ShieldCheck, UserCircle2 } from 'lucide-react'
import type { HealthStatus } from '../types'

export type TabKey = 'chat' | 'knowledge' | 'orders' | 'evals'

interface SidebarProps {
  activeTab: TabKey
  onSelectTab: (tab: TabKey) => void
  userId: string
  onChangeUser: (userId: string) => void
  health: HealthStatus | null
  pendingCount: number
}

const NAV_ITEMS: Array<{ key: TabKey; label: string; icon: typeof Bot }> = [
  { key: 'chat', label: 'Support Agent', icon: Bot },
  { key: 'knowledge', label: 'Knowledge Base', icon: BookOpen },
  { key: 'orders', label: 'Orders & HITL', icon: CheckSquare },
  { key: 'evals', label: 'Evals & Guardrails', icon: FlaskConical },
]

export function Sidebar({
  activeTab,
  onSelectTab,
  userId,
  onChangeUser,
  health,
  pendingCount,
}: SidebarProps) {
  return (
    <aside className="flex w-72 shrink-0 flex-col border-r border-slate-800 bg-slate-900/70 p-4">
      <div className="mb-6 flex items-center gap-3 px-2">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-500/20 text-indigo-400 ring-1 ring-indigo-500/40">
          <ShieldCheck className="h-5 w-5" />
        </div>
        <div>
          <h1 className="text-base font-semibold tracking-tight text-white">R4AI</h1>
          <p className="text-xs text-slate-400">Spring AI Operations Platform</p>
        </div>
      </div>

      <nav className="flex-1 space-y-1">
        {NAV_ITEMS.map(({ key, label, icon: Icon }) => {
          const isActive = activeTab === key
          return (
            <button
              key={key}
              type="button"
              onClick={() => onSelectTab(key)}
              className={`flex w-full items-center justify-between rounded-xl px-3 py-2.5 text-sm font-medium transition ${
                isActive
                  ? 'bg-indigo-600/20 text-indigo-300 ring-1 ring-indigo-500/40'
                  : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
              }`}
            >
              <span className="flex items-center gap-2.5">
                <Icon className="h-4 w-4" />
                {label}
              </span>
              {key === 'orders' && pendingCount > 0 && (
                <span className="rounded-full bg-amber-500/20 px-2 py-0.5 text-xs font-semibold text-amber-300 ring-1 ring-amber-500/30">
                  {pendingCount}
                </span>
              )}
            </button>
          )
        })}
      </nav>

      <div className="mt-6 space-y-3 border-t border-slate-800 pt-4">
        <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-3">
          <label className="mb-1.5 flex items-center gap-1.5 text-xs font-medium text-slate-400">
            <UserCircle2 className="h-3.5 w-3.5 text-indigo-400" />
            Authenticated Demo Persona
          </label>
          <select
            value={userId}
            onChange={(e) => onChangeUser(e.target.value)}
            className="w-full rounded-lg border border-slate-700 bg-slate-900 px-2.5 py-1.5 text-xs text-slate-100 focus:border-indigo-500 focus:outline-none"
          >
            <option value="USER-17">USER-17 (Owns ORD-101..104)</option>
            <option value="USER-24">USER-24 (Owns ORD-999)</option>
          </select>
          <p className="mt-1.5 text-[11px] leading-relaxed text-slate-500">
            Used by backend <code className="text-slate-300">ToolContext</code> to enforce ownership.
          </p>
        </div>

        <div className="rounded-xl border border-slate-800 bg-slate-950/70 p-3 text-xs">
          <div className="flex items-center justify-between">
            <span className="text-slate-400">Backend</span>
            <span className="inline-flex items-center gap-1.5 font-medium text-emerald-400">
              <span className="h-2 w-2 rounded-full bg-emerald-400" />
              {health?.status ?? 'Checking...'}
            </span>
          </div>
          <div className="mt-1.5 flex items-center justify-between">
            <span className="text-slate-400">{health?.provider ?? 'AI'} Key</span>
            <span className={health?.aiConfigured ? 'font-medium text-emerald-400' : 'font-medium text-amber-400'}>
              {health ? (health.aiConfigured ? 'Configured' : 'Not set') : '—'}
            </span>
          </div>
          {health && (
            <div className="mt-1.5 space-y-1 text-[11px] text-slate-500">
              <div className="flex items-center justify-between gap-2">
                <span>Model</span>
                <span className="truncate font-mono text-slate-300">{health.chatModel}</span>
              </div>
              <div className="flex items-center justify-between">
                <span>Embeddings / DB</span>
                <span>{health.embeddingProvider} · {health.profiles.join(', ') || 'h2'}</span>
              </div>
            </div>
          )}
        </div>
      </div>
    </aside>
  )
}
