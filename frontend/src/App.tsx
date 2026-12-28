import { useEffect, useState } from 'react'
import { api } from './api/client'
import { ChatWorkspace } from './components/ChatWorkspace'
import { EvalsLabView } from './components/EvalsLabView'
import { KnowledgeBaseView } from './components/KnowledgeBaseView'
import { OrdersView } from './components/OrdersView'
import { Sidebar, type TabKey } from './components/Sidebar'
import type { HealthStatus } from './types'

export function App() {
  const [activeTab, setActiveTab] = useState<TabKey>('chat')
  const [userId, setUserId] = useState('USER-17')
  const [sessionId] = useState('portfolio-demo-session')
  const [health, setHealth] = useState<HealthStatus | null>(null)
  const [pendingCount, setPendingCount] = useState(0)
  const [ordersRefreshToken, setOrdersRefreshToken] = useState(0)

  function refreshActionsCount(targetUser: string) {
    api.getActions(targetUser)
      .then((list) => setPendingCount(list.filter((a) => a.status === 'PENDING').length))
      .catch(() => setPendingCount(0))
  }

  useEffect(() => {
    api.getHealth().then(setHealth).catch(() => {})
  }, [])

  useEffect(() => {
    refreshActionsCount(userId)
  }, [userId, ordersRefreshToken])

  return (
    <div className="flex h-screen w-screen overflow-hidden bg-slate-950 text-slate-100">
      <Sidebar
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        userId={userId}
        onChangeUser={setUserId}
        health={health}
        pendingCount={pendingCount}
      />
      <main className="min-w-0 flex-1 overflow-hidden">
        {activeTab === 'chat' && (
          <ChatWorkspace
            userId={userId}
            sessionId={sessionId}
            onActionResolved={() => setOrdersRefreshToken((n) => n + 1)}
          />
        )}
        {activeTab === 'knowledge' && <KnowledgeBaseView />}
        {activeTab === 'orders' && (
          <OrdersView
            userId={userId}
            refreshToken={ordersRefreshToken}
            onActionChanged={() => setOrdersRefreshToken((n) => n + 1)}
          />
        )}
        {activeTab === 'evals' && <EvalsLabView />}
      </main>
    </div>
  )
}

export default App
