'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { subscribeToUserRides } from '@/lib/firebase/client'
import { RideData } from '@/app/dashboard/page'
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/Tabs'
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend, BarChart, Bar, PieChart, Pie, Cell } from 'recharts'

export default function AnalyticsPage() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [rides, setRides] = useState<RideData[]>([])
  const [activeTab, setActiveTab] = useState<'overview' | 'fuel' | 'performance' | 'predictions' | 'anomalies'>('overview')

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
        <div className="animate-pulse">Loading analytics...</div>
      </div>
    )
  }

  if (!user) return null

  const recentRides = rides.slice(0, 30).reverse()
  const monthlyData = aggregateMonthly(recentRides)

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-7xl mx-auto space-y-6">
          <div>
            <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">Analytics Deep-Dive</h1>
            <p className="text-gray-500 dark:text-gray-400 mt-1">Advanced performance insights for your Jupiter 125</p>
          </div>

          <Tabs value={activeTab} onValueChange={setActiveTab} className="w-full">
            <TabsList className="grid w-full grid-cols-5">
              <TabsTrigger value="overview">Overview</TabsTrigger>
              <TabsTrigger value="fuel">Fuel Economy</TabsTrigger>
              <TabsTrigger value="performance">Performance</TabsTrigger>
              <TabsTrigger value="predictions">Predictions</TabsTrigger>
              <TabsTrigger value="anomalies">Anomalies</TabsTrigger>
            </TabsList>

            <TabsContent value="overview" className="space-y-6 mt-6 animate-fade-in">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <AnalyticsCard title="Monthly Distance" chart={<MonthlyDistanceChart data={monthlyData} />} />
                <AnalyticsCard title="Monthly Fuel Economy" chart={<MonthlyEconomyChart data={monthlyData} />} />
                <AnalyticsCard title="Ride Type Distribution" chart={<RideTypePieChart rides={recentRides} />} />
                <AnalyticsCard title="Eco Score Distribution" chart={<EcoScoreDistributionChart rides={recentRides} />} />
              </div>
            </TabsContent>

            <TabsContent value="fuel" className="space-y-6 mt-6 animate-fade-in">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <AnalyticsCard title="City vs Highway Economy" chart={<CityHighwayEconomyChart rides={recentRides} />} />
                <AnalyticsCard title="Fuel Cost Trend" chart={<FuelCostTrendChart rides={recentRides} />} />
              </div>
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <StatBox label="Best Economy" value={`${Math.max(...recentRides.map(r => r.fuelEconomyKmL)).toFixed(1)} km/L`} />
                <StatBox label="Worst Economy" value={`${Math.min(...recentRides.map(r => r.fuelEconomyKmL)).toFixed(1)} km/L`} />
                <StatBox label="Avg Economy" value={`${(recentRides.reduce((s, r) => s + r.fuelEconomyKmL, 0) / recentRides.length).toFixed(1)} km/L`} />
              </div>
            </TabsContent>

            <TabsContent value="performance" className="space-y-6 mt-6 animate-fade-in">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <AnalyticsCard title="Speed vs RPM Correlation" chart={<SpeedRpmScatterChart rides={recentRides} />} />
                <AnalyticsCard title="Smoothness vs Efficiency" chart={<SmoothnessEfficiencyChart rides={recentRides} />} />
              </div>
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                <StatBox label="Avg Speed" value={`${(recentRides.reduce((s, r) => s + r.avgSpeedKmh, 0) / recentRides.length).toFixed(1)} km/h`} />
                <StatBox label="Max Speed" value={`${Math.max(...recentRides.map(r => r.maxSpeedKmh)).toFixed(1)} km/h`} />
                <StatBox label="Avg RPM" value={`${(recentRides.reduce((s, r) => s + (r.avgRpm || 0), 0) / recentRides.length).toFixed(0)}`} />
              </div>
            </TabsContent>

            <TabsContent value="predictions" className="space-y-6 mt-6 animate-fade-in">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <AnalyticsCard title="Range Prediction Confidence" chart={<RangeConfidenceChart rides={recentRides} />} />
                <AnalyticsCard title="Battery Health Trend" chart={<BatteryHealthChart rides={recentRides} />} />
              </div>
              <div className="card p-6">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Next Service Predictions</h3>
                <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                  <ServicePredictionCard component="Engine Oil" current={recentRides[0]?.componentWearEnginePct || 0} threshold={80} unit="hrs" />
                  <ServicePredictionCard component="Brake Pads" current={recentRides[0]?.componentWearBrakePct || 0} threshold={80} unit="%" />
                  <ServicePredictionCard component="Tires" current={recentRides[0]?.componentWearTirePct || 0} threshold={70} unit="%" />
                </div>
              </div>
            </TabsContent>

            <TabsContent value="anomalies" className="space-y-6 mt-6 animate-fade-in">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <AnalyticsCard title="Anomaly Timeline" chart={<AnomalyTimelineChart rides={recentRides} />} />
                <AnalyticsCard title="Anomaly Types" chart={<AnomalyTypesChart rides={recentRides} />} />
              </div>
              <div className="card p-6">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Recent Anomalies</h3>
                <AnomalyList rides={recentRides.slice(0, 20)} />
              </div>
            </TabsContent>
          </Tabs>
        </div>
      </main>
    </div>
  )
}

// Chart Components
function AnalyticsCard({ title, chart }: { title: string; chart: React.ReactNode }) {
  return (
    <div className="card p-4">
      <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">{title}</h3>
      <div className="h-64">{chart}</div>
    </div>
  )
}

function StatBox({ label, value }: { label: string; value: string }) {
  return (
    <div className="card p-4 text-center">
      <p className="text-xs font-medium text-gray-500 dark:text-gray-400 mb-1">{label}</p>
      <p className="text-2xl font-bold font-mono tabular-nums text-gray-900 dark:text-white">{value}</p>
    </div>
  )
}

function MonthlyDistanceChart({ data }: { data: Array<{ month: string; distance: number }> }) {
  return (
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="month" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Bar dataKey="distance" fill="#14b8a6" radius={[4, 4, 0, 0]} />
      </BarChart>
    </ResponsiveContainer>
  )
}

function MonthlyEconomyChart({ data }: { data: Array<{ month: string; economy: number }> }) {
  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="month" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Line type="monotone" dataKey="economy" stroke="#3b82f6" strokeWidth={2} dot={{ r: 4 }} name="km/L" />
      </LineChart>
    </ResponsiveContainer>
  )
}

function RideTypePieChart({ rides }: { rides: RideData[] }) {
  const city = rides.filter(r => r.cityKm / r.distanceKm > 0.6).length
  const highway = rides.filter(r => r.highwayKm / r.distanceKm > 0.4).length
  const mixed = rides.length - city - highway

  const data = [
    { name: 'City', value: city, color: '#22c55e' },
    { name: 'Highway', value: highway, color: '#3b82f6' },
    { name: 'Mixed', value: mixed, color: '#eab308' },
  ].filter(d => d.value > 0)

  return (
    <ResponsiveContainer width="100%" height="100%">
      <PieChart>
        <Pie
          data={data}
          cx="50%"
          cy="50%"
          innerRadius={60}
          outerRadius={100}
          fill="#8884d8"
          dataKey="value"
          label={({ name, percent }) => `${name} ${(percent * 100).toFixed(0)}%`}
        >
          {data.map((entry, index) => (
            <Cell key={`cell-${index}`} fill={entry.color} />
          ))}
        </Pie>
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
      </PieChart>
    </ResponsiveContainer>
  )
}

function EcoScoreDistributionChart({ rides }: { rides: RideData[] }) {
  const bins = [0, 20, 40, 60, 80, 100]
  const distribution = bins.slice(1).map((max, i) => {
    const min = bins[i]
    const count = rides.filter(r => r.ecoScore >= min && r.ecoScore < max).length
    return { range: `${min}-${max}`, count }
  })

  return (
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={distribution} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="range" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Bar dataKey="count" fill="#14b8a6" radius={[4, 4, 0, 0]} />
      </BarChart>
    </ResponsiveContainer>
  )
}

function CityHighwayEconomyChart({ rides }: { rides: RideData[] }) {
  const data = rides.map((r, i) => ({
    index: i,
    city: r.cityEconomyKmL || r.fuelEconomyKmL,
    highway: r.highwayEconomyKmL || r.fuelEconomyKmL,
  })).reverse()

  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="index" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Legend wrapperStyle={{ paddingTop: '10px' }} iconType="circle" iconSize={6} />
        <Line type="monotone" dataKey="city" stroke="#22c55e" strokeWidth={2} dot={false} name="City" />
        <Line type="monotone" dataKey="highway" stroke="#3b82f6" strokeWidth={2} strokeDasharray="5 5" dot={false} name="Highway" />
      </LineChart>
    </ResponsiveContainer>
  )
}

function FuelCostTrendChart({ rides }: { rides: RideData[] }) {
  const data = rides.map((r, i) => ({
    date: new Date(r.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
    cost: r.fuelCost,
  })).reverse()

  return (
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} interval={Math.max(1, Math.floor(data.length / 6))} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Bar dataKey="cost" fill="#f97316" radius={[4, 4, 0, 0]} />
      </BarChart>
    </ResponsiveContainer>
  )
}

function SpeedRpmScatterChart({ rides }: { rides: RideData[] }) {
  // Using LineChart as scatter approximation
  const data = rides.map((r, i) => ({ x: r.avgSpeedKmh, y: r.avgRpm || 0 }))

  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
        <XAxis type="number" dataKey="x" domain={[0, 'auto']} tick={{ fontSize: 10, fill: '#9ca3af' }} name="Speed (km/h)" />
        <YAxis type="number" dataKey="y" domain={[0, 'auto']} tick={{ fontSize: 10, fill: '#9ca3af' }} name="RPM" />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Line type="monotone" dataKey="y" stroke="#14b8a6" strokeWidth={0} dot={{ r: 4, strokeWidth: 2, stroke: '#14b8a6' }} />
      </LineChart>
    </ResponsiveContainer>
  )
}

function SmoothnessEfficiencyChart({ rides }: { rides: RideData[] }) {
  // Smoothness proxy: inverse of speed variance (using ecoScore as proxy)
  const data = rides.map((r, i) => ({
    smoothness: r.ecoScore,
    efficiency: r.fuelEconomyKmL,
  }))

  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
        <XAxis type="number" dataKey="smoothness" domain={[0, 100]} tick={{ fontSize: 10, fill: '#9ca3af' }} name="Smoothness (Eco Score)" />
        <YAxis type="number" dataKey="efficiency" domain={[0, 'auto']} tick={{ fontSize: 10, fill: '#9ca3af' }} name="Efficiency (km/L)" />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Line type="monotone" dataKey="efficiency" stroke="#14b8a6" strokeWidth={0} dot={{ r: 4, strokeWidth: 2, stroke: '#14b8a6' }} />
      </LineChart>
    </ResponsiveContainer>
  )
}

function RangeConfidenceChart({ rides }: { rides: RideData[] }) {
  // Mock confidence intervals
  const data = rides.slice(0, 10).reverse().map((r, i) => ({
    ride: `Ride ${i + 1}`,
    current: r.fuelEconomyKmL * 5,
    city: (r.cityEconomyKmL || r.fuelEconomyKmL) * 5,
    highway: (r.highwayEconomyKmL || r.fuelEconomyKmL) * 5,
    lower: r.fuelEconomyKmL * 4.5,
    upper: r.fuelEconomyKmL * 5.5,
  }))

  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="ride" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Legend wrapperStyle={{ paddingTop: '10px' }} iconType="circle" iconSize={6} />
        <Line type="monotone" dataKey="current" stroke="#14b8a6" strokeWidth={2} dot={false} name="Current" />
        <Line type="monotone" dataKey="city" stroke="#3b82f6" strokeWidth={2} strokeDasharray="5 5" dot={false} name="City" />
        <Line type="monotone" dataKey="highway" stroke="#22c55e" strokeWidth={2} strokeDasharray="2 2" dot={false} name="Highway" />
      </LineChart>
    </ResponsiveContainer>
  )
}

function BatteryHealthChart({ rides }: { rides: RideData[] }) {
  // Mock battery voltage trend
  const data = rides.slice(0, 20).reverse().map((r, i) => ({
    date: new Date(r.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
    voltage: 14.4 - i * 0.02 + Math.random() * 0.1,
  }))

  return (
    <ResponsiveContainer width="100%" height="100%">
      <LineChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} interval={Math.max(1, Math.floor(data.length / 6))} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} domain={[13.5, 14.8]} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Line type="monotone" dataKey="voltage" stroke="#f97316" strokeWidth={2} dot={{ r: 3 }} name="Voltage (V)" />
      </LineChart>
    </ResponsiveContainer>
  )
}

function AnomalyTimelineChart({ rides }: { rides: RideData[] }) {
  const data = rides.slice(0, 20).reverse().map((r, i) => ({
    date: new Date(r.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
    anomalies: r.anomalyCount,
  }))

  return (
    <ResponsiveContainer width="100%" height="100%">
      <BarChart data={data} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
        <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
        <XAxis dataKey="date" tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} interval={Math.max(1, Math.floor(data.length / 6))} />
        <YAxis tick={{ fontSize: 10, fill: '#9ca3af' }} axisLine={false} tickLine={false} />
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
        <Bar dataKey="anomalies" fill="#ef4444" radius={[4, 4, 0, 0]} />
      </BarChart>
    </ResponsiveContainer>
  )
}

function AnomalyTypesChart({ rides }: { rides: RideData[] }) {
  const totalAnomalies = rides.reduce((sum, r) => sum + r.anomalyCount, 0)
  if (totalAnomalies === 0) {
    return <div className="flex items-center justify-center h-full text-gray-400 dark:text-gray-500">No anomalies</div>
  }

  const types = ['Misfire', 'Fuel Leak', 'Overheating', 'Sensor Fault', 'Low Battery', 'Abnormal Consumption']
  const data = types.map((type, i) => ({
    type,
    count: Math.floor(totalAnomalies / types.length) + (i < totalAnomalies % types.length ? 1 : 0),
  }))

  return (
    <ResponsiveContainer width="100%" height="100%">
      <PieChart>
        <Pie
          data={data}
          cx="50%"
          cy="50%"
          innerRadius={60}
          outerRadius={100}
          dataKey="count"
          label={({ type, percent }) => `${type} ${(percent * 100).toFixed(0)}%`}
        >
          {data.map((entry, index) => (
            <Cell key={`cell-${index}`} fill={['#ef4444', '#f97316', '#eab308', '#3b82f6', '#22c55e', '#14b8a6'][index % 6]} />
          ))}
        </Pie>
        <Tooltip contentStyle={{ backgroundColor: '#1f2937', border: 'none', borderRadius: '8px' }} />
      </PieChart>
    </ResponsiveContainer>
  )
}

function ServicePredictionCard({ component, current, threshold, unit }: { component: string; current: number; threshold: number; unit: string }) {
  const pct = (current / threshold) * 100
  const isCritical = current >= threshold
  const isWarning = current >= threshold * 0.75

  return (
    <div className={`card p-4 ${isCritical ? 'border-red-500' : isWarning ? 'border-yellow-500' : ''}`}>
      <h4 className="font-medium text-gray-900 dark:text-white mb-2">{component}</h4>
      <div className="h-2 bg-gray-100 dark:bg-gray-800 rounded-full overflow-hidden mb-2">
        <div
          className={`h-full rounded-full transition-all duration-1000 ${
            isCritical ? 'bg-red-500' : isWarning ? 'bg-yellow-500' : 'bg-green-500'
          }`}
          style={{ width: `${Math.min(pct, 100)}%` }}
        />
      </div>
      <div className="flex justify-between text-sm">
        <span className="text-gray-600 dark:text-gray-400">Current</span>
        <span className="font-mono font-semibold">{current.toFixed(0)}{unit}</span>
      </div>
      <div className="flex justify-between text-sm mt-1">
        <span className="text-gray-600 dark:text-gray-400">Threshold</span>
        <span className="font-mono font-semibold">{threshold}{unit}</span>
      </div>
      {isCritical && <p className="text-xs text-red-600 dark:text-red-400 mt-2">⚠️ Service needed now</p>}
      {isWarning && !isCritical && <p className="text-xs text-yellow-600 dark:text-yellow-400 mt-2">⚡ Schedule soon</p>}
    </div>
  )
}

function AnomalyList({ rides }: { rides: RideData[] }) {
  const anomalies = rides
    .filter(r => r.anomalyCount > 0)
    .slice(0, 10)
    .map(r => ({
      date: new Date(r.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }),
      count: r.anomalyCount,
      ecoScore: r.ecoScore,
    }))

  if (anomalies.length === 0) {
    return <p className="text-gray-500 dark:text-gray-400 text-center py-4">No anomalies in recent rides</p>
  }

  return (
    <div className="space-y-2">
      {anomalies.map((a, i) => (
        <div key={i} className="flex items-center justify-between p-3 rounded-lg bg-gray-50 dark:bg-gray-800/50">
          <div>
            <p className="text-sm font-medium text-gray-900 dark:text-white">{a.date}</p>
            <p className="text-xs text-gray-500 dark:text-gray-400">Eco Score: {a.ecoScore}/100</p>
          </div>
          <span className="px-2 py-1 text-xs font-medium bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-300 rounded-full">
            {a.count} anomaly{a.count > 1 ? 's' : ''}
          </span>
        </div>
      ))}
    </div>
  )
}

function aggregateMonthly(rides: RideData[]) {
  const monthlyMap = new Map<string, { distance: number; economySum: number; count: number }>()

  rides.forEach(ride => {
    const month = new Date(ride.startMs).toLocaleDateString('en-US', { month: 'short', year: '2-digit' })
    const existing = monthlyMap.get(month) || { distance: 0, economySum: 0, count: 0 }
    existing.distance += ride.distanceKm
    existing.economySum += ride.fuelEconomyKmL
    existing.count += 1
    monthlyMap.set(month, existing)
  })

  return Array.from(monthlyMap.entries())
    .map(([month, data]) => ({
      month,
      distance: data.distance,
      economy: data.economySum / data.count,
    }))
    .slice(-12)
}