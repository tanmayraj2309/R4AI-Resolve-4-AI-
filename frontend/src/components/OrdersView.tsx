import { useEffect, useState } from 'react'
import { CheckCircle2, Package, ShieldCheck, XCircle } from 'lucide-react'
import { api } from '../api/client'
import type { CustomerOrder, PendingAction } from '../types'

interface OrdersViewProps {
  userId: string
  refreshToken: number
  onActionChanged: () => void
}

export function OrdersView({ userId, refreshToken, onActionChanged }: OrdersViewProps) {
  const [orders, setOrders] = useState<CustomerOrder[]>([])
  const [actions, setActions] = useState<PendingAction[]>([])
  const [showAllUsers, setShowAllUsers] = useState(true)
  const [busyId, setBusyId] = useState<string | null>(null)

  async function loadData() {
    const [orderList, actionList] = await Promise.all([
      api.getOrders(showAllUsers ? undefined : userId),
      api.getActions(userId),
    ])
    setOrders(orderList)
    setActions(actionList)
  }

  useEffect(() => {
    loadData().catch(() => {})
  }, [userId, showAllUsers, refreshToken])

  async function handleResolve(actionId: string, approve: boolean) {
    setBusyId(actionId)
    try {
      if (approve) {
        await api.approveAction(actionId, userId)
      } else {
        await api.rejectAction(actionId, userId)
      }
      await loadData()
      onActionChanged()
    } finally {
      setBusyId(null)
    }
  }

  return (
    <div className="h-full overflow-y-auto p-6">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h2 className="text-lg font-semibold text-white">Customer Orders &amp; HITL Confirmations</h2>
          <p className="text-xs text-slate-400">
            Inspect multi-user order ownership and approve or reject high-impact mutations queued by the agent.
          </p>
        </div>
        <label className="flex items-center gap-2 rounded-xl border border-slate-800 bg-slate-900 px-3 py-2 text-xs text-slate-300">
          <input
            type="checkbox"
            checked={showAllUsers}
            onChange={(e) => setShowAllUsers(e.target.checked)}
          />
          Show all customers (demonstrates USER-17 vs USER-24 ownership)
        </label>
      </div>

      <div className="mb-8 overflow-hidden rounded-2xl border border-slate-800 bg-slate-900/50">
        <div className="flex items-center gap-2 border-b border-slate-800 px-5 py-3.5 text-sm font-semibold text-slate-200">
          <Package className="h-4 w-4 text-indigo-400" />
          Orders ({orders.length})
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="border-b border-slate-800 bg-slate-950/60 text-slate-400">
              <tr>
                <th className="px-4 py-3">Order ID</th>
                <th className="px-4 py-3">Owner</th>
                <th className="px-4 py-3">Product</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3">Amount</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Delivery / Tracking</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/70">
              {orders.map((o) => {
                const isMine = o.userId === userId
                return (
                  <tr key={o.orderId} className={isMine ? '' : 'bg-slate-950/40 opacity-75'}>
                    <td className="px-4 py-3 font-mono font-semibold text-indigo-300">{o.orderId}</td>
                    <td className="px-4 py-3">
                      <span
                        className={`rounded px-2 py-0.5 font-mono text-[11px] ${
                          isMine ? 'bg-emerald-500/15 text-emerald-300' : 'bg-rose-500/15 text-rose-300'
                        }`}
                      >
                        {o.userId} {isMine ? '(you)' : '(other user)'}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-200">{o.productName}</td>
                    <td className="px-4 py-3 text-slate-400">{o.category}</td>
                    <td className="px-4 py-3 font-mono text-slate-200">INR {o.amount}</td>
                    <td className="px-4 py-3">
                      <span className="rounded-md bg-slate-800 px-2 py-0.5 font-mono text-[11px] text-amber-300">
                        {o.status}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-400">
                      {o.deliveredDate ? `Delivered ${o.deliveredDate}` : `ETA ${o.estimatedDeliveryDate ?? 'TBD'}`} · {o.trackingCode}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      </div>

      <div>
        <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-200">
          <ShieldCheck className="h-4 w-4 text-amber-400" />
          HITL Action Queue for {userId} ({actions.length})
        </h3>
        {actions.length === 0 ? (
          <div className="rounded-2xl border border-slate-800 bg-slate-900/40 p-6 text-center text-xs text-slate-500">
            No pending or historical confirmation actions for {userId}. Ask the agent to cancel ORD-103 or refund ORD-102 to trigger HITL approval.
          </div>
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {actions.map((a) => (
              <div key={a.id} className="rounded-2xl border border-slate-800 bg-slate-900/60 p-4 text-xs">
                <div className="flex items-center justify-between">
                  <span className="font-mono font-semibold text-white">{a.id} · {a.actionType}</span>
                  <span className="rounded bg-slate-800 px-2 py-0.5 font-mono text-[10px] text-amber-300">{a.status}</span>
                </div>
                <p className="mt-1.5 text-slate-300">
                  Order <span className="font-mono">{a.orderId}</span> · Verified Refund: <span className="font-semibold">INR {a.computedAmount}</span>
                </p>
                <p className="mt-1 text-slate-400">Reason: {a.reason}</p>
                {a.resolutionNote && <p className="mt-1.5 text-emerald-300">{a.resolutionNote}</p>}
                {a.status === 'PENDING' && (
                  <div className="mt-3 flex gap-2">
                    <button
                      type="button"
                      disabled={busyId === a.id}
                      onClick={() => handleResolve(a.id, true)}
                      className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 font-medium text-white hover:bg-emerald-500"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" /> Approve
                    </button>
                    <button
                      type="button"
                      disabled={busyId === a.id}
                      onClick={() => handleResolve(a.id, false)}
                      className="inline-flex items-center gap-1 rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 font-medium text-slate-300 hover:bg-slate-800"
                    >
                      <XCircle className="h-3.5 w-3.5" /> Reject
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
