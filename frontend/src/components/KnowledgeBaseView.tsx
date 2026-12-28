import { type FormEvent, useEffect, useState } from 'react'
import { BookOpen, Plus, RefreshCw, Search } from 'lucide-react'
import { api } from '../api/client'
import type { HybridSearchHit, PolicyDocument } from '../types'

export function KnowledgeBaseView() {
  const [policies, setPolicies] = useState<PolicyDocument[]>([])
  const [query, setQuery] = useState('Can I return my electronics headphones after 10 days?')
  const [category, setCategory] = useState('')
  const [threshold, setThreshold] = useState(0.35)
  const [hits, setHits] = useState<HybridSearchHit[]>([])
  const [searching, setSearching] = useState(false)
  const [reindexing, setReindexing] = useState(false)

  const [sourceKey, setSourceKey] = useState('')
  const [title, setTitle] = useState('')
  const [newCategory, setNewCategory] = useState('RETURNS')
  const [content, setContent] = useState('')
  const [saving, setSaving] = useState(false)

  async function loadPolicies() {
    const list = await api.getPolicies()
    setPolicies(list)
  }

  useEffect(() => {
    loadPolicies().catch(() => {})
  }, [])

  async function handleSearch(e: FormEvent) {
    e.preventDefault()
    if (!query.trim()) return
    setSearching(true)
    try {
      const results = await api.searchPolicies(query, category, 4, threshold)
      setHits(results)
    } finally {
      setSearching(false)
    }
  }

  async function handleReindex() {
    setReindexing(true)
    try {
      await api.reindexPolicies()
      await loadPolicies()
    } finally {
      setReindexing(false)
    }
  }

  async function handleCreate(e: FormEvent) {
    e.preventDefault()
    if (!sourceKey.trim() || !title.trim() || !content.trim()) return
    setSaving(true)
    try {
      await api.upsertPolicy({
        sourceKey: sourceKey.trim(),
        title: title.trim(),
        category: newCategory.trim(),
        content: content.trim(),
      })
      setSourceKey('')
      setTitle('')
      setContent('')
      await loadPolicies()
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-lg font-semibold text-white">Knowledge Base &amp; Hybrid RAG Debugger</h2>
          <p className="text-xs text-slate-400">
            TokenTextSplitter chunking + VectorStore semantic search + Keyword scoring merged via Reciprocal Rank Fusion (RRF)
          </p>
        </div>
        <button
          type="button"
          onClick={handleReindex}
          disabled={reindexing}
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-700 bg-slate-900 px-3.5 py-2 text-xs font-medium text-slate-200 hover:bg-slate-800 disabled:opacity-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${reindexing ? 'animate-spin' : ''}`} />
          Re-index VectorStore
        </button>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-cyan-300">
            <Search className="h-4 w-4" />
            Test Hybrid Retrieval (Vector + Keyword RRF)
          </div>
          <form onSubmit={handleSearch} className="space-y-3">
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Enter retrieval test query..."
              className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3.5 py-2 text-sm text-white focus:border-cyan-500 focus:outline-none"
            />
            <div className="flex flex-wrap items-center gap-3 text-xs">
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="rounded-lg border border-slate-700 bg-slate-950 px-2.5 py-1.5 text-slate-200"
              >
                <option value="">All Categories</option>
                <option value="RETURNS">RETURNS</option>
                <option value="ELECTRONICS">ELECTRONICS</option>
                <option value="CANCELLATION">CANCELLATION</option>
                <option value="SHIPPING">SHIPPING</option>
              </select>
              <label className="flex items-center gap-2 text-slate-400">
                Threshold: <span className="font-mono text-slate-200">{threshold}</span>
                <input
                  type="range"
                  min={0}
                  max={0.9}
                  step={0.05}
                  value={threshold}
                  onChange={(e) => setThreshold(Number(e.target.value))}
                />
              </label>
              <button
                type="submit"
                disabled={searching}
                className="ml-auto rounded-xl bg-cyan-600 px-4 py-1.5 font-medium text-white hover:bg-cyan-500 disabled:opacity-50"
              >
                {searching ? 'Searching...' : 'Search'}
              </button>
            </div>
          </form>

          <div className="mt-4 space-y-2.5">
            {hits.map((hit) => (
              <div key={hit.sourceKey} className="rounded-xl border border-slate-800 bg-slate-950/70 p-3 text-xs">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="font-mono font-semibold text-cyan-300">{hit.sourceKey}</span>
                  <div className="flex gap-1.5 font-mono text-[10px]">
                    <span className="rounded bg-slate-800 px-1.5 py-0.5 text-slate-300">vec: {hit.vectorScore}</span>
                    <span className="rounded bg-slate-800 px-1.5 py-0.5 text-slate-300">kw: {hit.keywordScore}</span>
                    <span className="rounded bg-indigo-500/20 px-1.5 py-0.5 text-indigo-300">RRF: {hit.rrfScore}</span>
                  </div>
                </div>
                <p className="mt-1.5 line-clamp-3 text-slate-300">{hit.snippet}</p>
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-800 bg-slate-900/60 p-5">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-indigo-300">
            <Plus className="h-4 w-4" />
            Ingest New Policy Document
          </div>
          <form onSubmit={handleCreate} className="space-y-3 text-xs">
            <div className="grid gap-3 sm:grid-cols-2">
              <input
                type="text"
                value={sourceKey}
                onChange={(e) => setSourceKey(e.target.value)}
                placeholder="source-key (e.g. warranty-policy)"
                className="rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-white focus:border-indigo-500 focus:outline-none"
              />
              <select
                value={newCategory}
                onChange={(e) => setNewCategory(e.target.value)}
                className="rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-white"
              >
                <option value="RETURNS">RETURNS</option>
                <option value="ELECTRONICS">ELECTRONICS</option>
                <option value="CANCELLATION">CANCELLATION</option>
                <option value="SHIPPING">SHIPPING</option>
                <option value="WARRANTY">WARRANTY</option>
              </select>
            </div>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Policy Title"
              className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-white focus:border-indigo-500 focus:outline-none"
            />
            <textarea
              rows={4}
              value={content}
              onChange={(e) => setContent(e.target.value)}
              placeholder="Policy text to split and embed..."
              className="w-full rounded-xl border border-slate-700 bg-slate-950 px-3 py-2 text-white focus:border-indigo-500 focus:outline-none"
            />
            <button
              type="submit"
              disabled={saving}
              className="rounded-xl bg-indigo-600 px-4 py-2 font-medium text-white hover:bg-indigo-500 disabled:opacity-50"
            >
              {saving ? 'Indexing...' : 'Save & Index Policy'}
            </button>
          </form>
        </div>
      </div>

      <div className="mt-6">
        <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-200">
          <BookOpen className="h-4 w-4 text-slate-400" />
          Indexed Policies ({policies.length})
        </h3>
        <div className="grid gap-4 md:grid-cols-2">
          {policies.map((p) => (
            <div key={p.sourceKey} className="rounded-2xl border border-slate-800 bg-slate-900/50 p-4 text-xs">
              <div className="flex items-center justify-between gap-2">
                <span className="font-semibold text-white">{p.title}</span>
                <div className="flex items-center gap-1.5">
                  <span className="rounded bg-slate-800 px-2 py-0.5 font-mono text-[10px] text-slate-300">{p.category}</span>
                  <span
                    className={`rounded px-2 py-0.5 text-[10px] font-medium ${
                      p.indexedInVectorStore ? 'bg-emerald-500/15 text-emerald-300' : 'bg-amber-500/15 text-amber-300'
                    }`}
                  >
                    {p.indexedInVectorStore ? 'Vector Indexed' : 'Lexical Only'}
                  </span>
                </div>
              </div>
              <div className="mt-1 font-mono text-[11px] text-cyan-400">{p.sourceKey}</div>
              <p className="mt-2 whitespace-pre-line leading-relaxed text-slate-300">{p.content.trim()}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}
