'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { subscribeToUserRides } from '@/lib/firebase/client'
import { RideData } from '@/app/dashboard/page'
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend, BarChart, Bar } from 'recharts'

export default function WearPage() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [rides, setRides] = useState<RideData[]>([])

  useEffect(() => {
    const unsubscribeAuth = onAuthStateChange((user) => {
      setUser(user)
      setLoading(false)
    })
    return () => unsubscribeAuth()
  }, [])

  useEffect(() => {
    if (!user) return
    const unsubscribe = subscribeToUserRides(user.uid, (ridesData) => {
      setRides(ridesData as RideData[])
    })
    return () => unsubscribe()
  }, [user])

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
        <Navbar />
        <div className="animate-pulse">Loading wear data...</div>
      </div>
    )
  }

  if (!user) return null

  const latestRide = rides[0]
  const engineHours = latestRide?.componentWearEnginePct || 0
  const brakePct = latestRide?.componentWearBrakePct || 0
  const tirePct = latestRide?.componentWearTirePct || 0

  // Generate historical wear data
  const wearHistory = rides.slice(0, 30).reverse().map((r, i) => ({
    date: new Date(r.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
    engine: r.componentWearEnginePct,
    brake: r.componentWearBrakePct,
    tire: r.componentWearTirePct,
  }))

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-7xl mx-auto space-y-6">
          <div>
            <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">Component Wear</h1>
            <p className="text-gray-500 dark:text-gray-400 mt-1">Track engine, brake, and tire wear over time</p>
          </div>

          {/* Current Wear Status */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <WearCard
              component="Engine"
              icon={<EngineIcon />}
              current={engineHours}
              threshold={80}
              unit="hrs"
              color="orange"
              estimate="Next oil change at 80 hrs"
              history={wearHistory.map(h => h.engine)}
            />
            <WearCard
              component="Brakes"
              icon={<BrakeIcon />}
              current={brakePct}
              threshold={80}
              unit="%"
              color="red"
              estimate="Replace pads at 80%"
              history={wearHistory.map(h => h.brake)}
            />
            <WearCard
              component="Tires"
              icon={<TireIcon />}
              current={tirePct}
              threshold={70}
              unit="%"
              color="blue"
              estimate="Replace at 70%"
              history={wearHistory.map(h => h.tire)}
            />
          </div>

          {/* Wear History Charts */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="card p-4">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Engine Hours Trend</h3>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={wearHistory} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
                    <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} interval={Math.max(1, Math.floor(wearHistory.length / 6))} />
                    <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
                    <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
                    <Line type="monotone" dataKey="engine" stroke="#f97316" strokeWidth={2} dot={{ r: 3 }} name="Engine Hours" />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="card p-4">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Brake & Tire Wear</h3>
              <div className="h-64">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={wearHistory} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
                    <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} interval={Math.max(1, Math.floor(wearHistory.length / 6))} />
                    <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} domain={[0, 100]} />
                    <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
                    <Legend wrapperStyle={{ paddingTop: '10px' }} iconType="circle" iconSize={6} />
                    <Line type="monotone" dataKey="brake" stroke="#ef4444" strokeWidth={2} dot={{ r: 3 }} name="Brakes %" />
                    <Line type="monotone" dataKey="tire" stroke="#3b82f6" strokeWidth={2} strokeDasharray="5 5" dot={{ r: 3 }} name="Tires %" />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Maintenance Schedule */}
          <div className="card p-4">
            <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Maintenance Schedule</h3>
            <div className="space-y-3">
              <MaintenanceRow
                task="Engine Oil Change"
                interval="Every 3000 km / 6 months"
                lastDone={rides.length > 0 ? new Date(rides[0].startMs) : null}
                nextDue={rides.length > 0 ? new Date(rides[0].startMs + 3000 * 1000 * 60 * 60 / 40) : null} // rough estimate
                status={engineHours >= 80 ? 'overdue' : engineHours >= 60 ? 'due-soon' : 'ok'}
              />
              <MaintenanceRow
                task="Brake Pad Inspection"
                interval="Every 10000 km"
                lastDone={rides.length > 0 ? new Date(rides[0].startMs) : null}
                nextDue={rides.length > 0 ? new Date(rides[0].startMs + 10000 * 1000 * 60 * 60 / 40) : null}
                status={brakePct >= 80 ? 'overdue' : brakePct >= 60 ? 'due-soon' : 'ok'}
              />
              <MaintenanceRow
                task="Tire Replacement"
                interval="Every 20000 km or 3 years"
                lastDone={rides.length > 0 ? new Date(rides[0].startMs) : null}
                nextDue={rides.length > 0 ? new Date(rides[0].startMs + 20000 * 1000 * 60 * 60 / 40) : null}
                status={tirePct >= 70 ? 'overdue' : tirePct >= 50 ? 'due-soon' : 'ok'}
              />
              <MaintenanceRow
                task="Air Filter Clean/Replace"
                interval="Every 6000 km"
                lastDone={rides.length > 0 ? new Date(rides[0].startMs) : null}
                nextDue={rides.length > 0 ? new Date(rides[0].startMs + 6000 * 1000 * 60 * 60 / 40) : null}
                status="ok"
              />
              <MaintenanceRow
                task="Spark Plug Check"
                interval="Every 12000 km"
                lastDone={rides.length > 0 ? new Date(rides[0].startMs) : null}
                nextDue={rides.length > 0 ? new Date(rides[0].startMs + 12000 * 1000 * 60 * 60 / 40) : null}
                status="ok"
              />
              <MaintenanceRow
                task="Coolant Check"
                interval="Every 24000 km / 2 years"
                lastDone={rides.length > 0 ? new Date(rides[0].startMs) : null}
                nextDue={rides.length > 0 ? new Date(rides[0].startMs + 24000 * 1000 * 60 * 60 / 40) : null}
                status="ok"
              />
            </div>
          </div>

          {/* Cost Estimates */}
          <div className="card p-4">
            <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Estimated Replacement Costs</h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <CostEstimateCard item="Engine Oil" cost={800} currency="INR" frequency="Every 3000 km" />
              <CostEstimateCard item="Brake Pads (Front)" cost={1200} currency="INR" frequency="Every 10000 km" />
              <CostEstimateCard item="Brake Pads (Rear)" cost={800} currency="INR" frequency="Every 15000 km" />
              <CostEstimateCard item="Tire (Front)" cost={2500} currency="INR" frequency="Every 20000 km" />
              <CostEstimateCard item="Tire (Rear)" cost={3000} currency="INR" frequency="Every 20000 km" />
              <CostEstimateCard item="Air Filter" cost={300} currency="INR" frequency="Every 12000 km" />
              <CostEstimateCard item="Spark Plug" cost={150} currency="INR" frequency="Every 12000 km" />
              <CostEstimateCard item="Coolant" cost={400} currency="INR" frequency="Every 24000 km" />
              <CostEstimateCard item="Chain & Sprocket" cost={2500} currency="INR" frequency="Every 25000 km" />
            </div>
          </div>
        </div>
      </main>
    </div>
  )
}

function WearCard({
  component,
  icon,
  current,
  threshold,
  unit,
  color,
  estimate,
  history,
}: {
  component: string
  icon: React.ReactNode
  current: number
  threshold: number
  unit: string
  color: string
  estimate: string
  history: number[]
}) {
  const pct = (current / threshold) * 100
  const isCritical = current >= threshold
  const isWarning = current >= threshold * 0.75

  const colorMap: Record<string, { bg: string; text: string; bar: string }> = {
    orange: { bg: 'bg-orange-100 dark:bg-orange-900/30', text: 'text-orange-700 dark:text-orange-300', bar: 'bg-orange-500' },
    red: { bg: 'bg-red-100 dark:bg-red-900/30', text: 'text-red-700 dark:text-red-300', bar: 'bg-red-500' },
    blue: { bg: 'bg-blue-100 dark:bg-blue-900/30', text: 'text-blue-700 dark:text-blue-300', bar: 'bg-blue-500' },
  }

  const colors = colorMap[color]

  return (
    <div className={`card p-4 ${isCritical ? 'border-red-500' : isWarning ? 'border-yellow-500' : ''}`}>
      <div className="flex items-center gap-3 mb-3">
        <div className={`p-3 rounded-xl ${colors.bg}`}>{icon}</div>
        <div>
          <h3 className="font-semibold text-gray-900 dark:text-white">{component}</h3>
          <p className="text-xs text-gray-500 dark:text-gray-400">{estimate}</p>
        </div>
      </div>

      <div className="mb-3">
        <div className="flex justify-between text-sm mb-1">
          <span className="text-gray-600 dark:text-gray-400">Current Wear</span>
          <span className={`font-mono font-bold ${colors.text}`}>{current.toFixed(0)}{unit}</span>
        </div>
        <div className="h-3 bg-gray-100 dark:bg-gray-800 rounded-full overflow-hidden">
          <div
            className={`h-full rounded-full transition-all duration-1000 ${
              isCritical ? 'bg-red-500' : isWarning ? 'bg-yellow-500' : colors.bar
            }`}
            style={{ width: `${Math.min(pct, 100)}%` }}
          />
        </div>
      </div>

      {isCritical && <p className="text-sm text-red-600 dark:text-red-400">⚠️ Service needed immediately</p>}
      {isWarning && !isCritical && <p className="text-sm text-yellow-600 dark:text-yellow-400">⚡ Schedule service soon</p>}
      {!isWarning && !isCritical && <p className="text-sm text-green-600 dark:text-green-400">✅ Good condition</p>}

      {/* Mini sparkline */}
      {history.length > 1 && (
        <div className="mt-3 h-16">
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={history.slice(-10)} margin={{ top: 0, right: 0, left: 0, bottom: 0 }}>
              <Line type="monotone" dataKey={0} stroke={colors.bar} strokeWidth={2} dot={false} />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  )
}

function MaintenanceRow({
  task,
  interval,
  lastDone,
  nextDue,
  status,
}: {
  task: string
  interval: string
  lastDone: Date | null
  nextDue: Date | null
  status: 'ok' | 'due-soon' | 'overdue'
}) {
  const statusConfig = {
    ok: { bg: 'bg-green-100 dark:bg-green-900/30', text: 'text-green-700 dark:text-green-300', label: 'OK' },
    'due-soon': { bg: 'bg-yellow-100 dark:bg-yellow-900/30', text: 'text-yellow-700 dark:text-yellow-300', label: 'Due Soon' },
    overdue: { bg: 'bg-red-100 dark:bg-red-900/30', text: 'text-red-700 dark:text-red-300', label: 'OVERDUE' },
  }

  const config = statusConfig[status]

  return (
    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 p-3 rounded-lg bg-gray-50 dark:bg-gray-800/50">
      <div className="flex-1">
        <p className="font-medium text-gray-900 dark:text-white">{task}</p>
        <p className="text-xs text-gray-500 dark:text-gray-400">{interval}</p>
      </div>
      <div className="flex items-center gap-4 text-sm">
        {lastDone && (
          <span className="text-gray-600 dark:text-gray-400">Last: {lastDone.toLocaleDateString()}</span>
        )}
        {nextDue && (
          <span className="text-gray-600 dark:text-gray-400">Next: {nextDue.toLocaleDateString()}</span>
        )}
        <span className={`px-2 py-0.5 rounded-full text-xs font-medium ${config.bg} ${config.text}`}>
          {config.label}
        </span>
      </div>
    </div>
  )
}

function CostEstimateCard({ item, cost, currency, frequency }: { item: string; cost: number; currency: string; frequency: string }) {
  return (
    <div className="card p-3 text-center">
      <p className="font-medium text-gray-900 dark:text-white text-sm">{item}</p>
      <p className="text-2xl font-bold font-mono text-maddy-600 dark:text-maddy-400 my-1">
        {cost.toLocaleString()} {currency}
      </p>
      <p className="text-xs text-gray-500 dark:text-gray-400">{frequency}</p>
    </div>
  )
}

function EngineIcon() {
  return (
    <svg className="w-6 h-6 text-orange-600 dark:text-orange-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
    </svg>
  )
}

function BrakeIcon() {
  return (
    <svg className="w-6 h-6 text-red-600 dark:text-red-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
    </svg>
  )
}

function TireIcon() {
  return (
    <svg className="w-6 h-6 text-blue-600 dark:text-blue-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
    </svg>
  )
}