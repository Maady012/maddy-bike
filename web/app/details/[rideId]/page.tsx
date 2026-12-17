'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { db } from '@/lib/firebase/client'
import { doc, getDoc } from 'firebase/firestore'
import { useParams } from 'next/navigation'
import { MapContainer, TileLayer, Polyline, Marker, Popup } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend } from 'recharts'

interface RideDetailData {
  id: string
  startMs: number
  endMs: number
  distanceKm: number
  durationMs: number
  avgSpeedKmh: number
  maxSpeedKmh: number
  avgRpm: number
  maxRpm: number
  fuelEconomyKmL: number
  fuelUsedL: number
  ecoScore: number
  cityKm: number
  highwayKm: number
  idleKm: number
  cityEconomyKmL: number
  highwayEconomyKmL: number
  startLat: number
  startLng: number
  endLat: number
  endLng: number
  anomalyCount: number
  componentWearEnginePct: number
  componentWearBrakePct: number
  componentWearTirePct: number
  co2g: number
  fuelCost: number
  // Telemetry arrays for charts
  telemetry?: Array<{
    timestamp: number
    speed: number
    rpm: number
    fuel: number
    temp: number
    voltage: number
  }>
}

export default function RideDetailPage() {
  const params = useParams()
  const rideId = params.rideId as string
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [ride, setRide] = useState<RideDetailData | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const unsubscribeAuth = onAuthStateChange((user) => {
      setUser(user)
    })
    return () => unsubscribeAuth()
  }, [])

  useEffect(() => {
    if (!user || !rideId) return

    const fetchRide = async () => {
      setLoading(true)
      try {
        const rideRef = doc(db, 'users', user.uid, 'rides', rideId)
        const snap = await getDoc(rideRef)
        if (snap.exists()) {
          setRide(snap.data() as RideDetailData)
        } else {
          setError('Ride not found')
        }
      } catch (err: any) {
        setError(err.message)
      } finally {
        setLoading(false)
      }
    }

    fetchRide()
  }, [user, rideId])

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
        <Navbar />
        <div className="animate-pulse">Loading ride details...</div>
      </div>
    )
  }

  if (!user) return null

  if (error || !ride) {
    return (
      <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
        <Navbar />
        <main className="lg:pt-8 pb-20 px-4 lg:px-8">
          <div className="max-w-4xl mx-auto text-center py-12">
            <h1 className="text-2xl font-bold text-gray-900 dark:text-white mb-2">Ride Not Found</h1>
            <p className="text-gray-500 dark:text-gray-400">{error || 'Unknown error'}</p>
          </div>
        </main>
      </div>
    )
  }

  // Generate mock telemetry for chart if not present
  const telemetry = ride.telemetry || generateMockTelemetry(ride)

  const mapCenter = ride.startLat && ride.startLng
    ? [ride.startLat, ride.startLng]
    : [12.9716, 77.5946] // Default to Bangalore

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-7xl mx-auto space-y-6">
          {/* Header */}
          <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
            <div>
              <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">
                Ride Details
              </h1>
              <p className="text-gray-500 dark:text-gray-400 mt-1">
                {new Date(ride.startMs).toLocaleDateString('en-US', {
                  weekday: 'long',
                  month: 'long',
                  day: 'numeric',
                  year: 'numeric',
                  hour: '2-digit',
                  minute: '2-digit',
                })}
              </p>
            </div>
            <div className="flex items-center gap-3">
              <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-sm font-medium ${
                ride.ecoScore >= 80 ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300' :
                ride.ecoScore >= 60 ? 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-300' :
                'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-300'
              }`}>
                Eco Score: {ride.ecoScore}/100
              </span>
            </div>
          </div>

          {/* Summary Cards */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <SummaryCard label="Distance" value={ride.distanceKm.toFixed(1)} unit="km" color="maddy" />
            <SummaryCard label="Duration" value={formatDuration(ride.durationMs)} unit="" color="blue" />
            <SummaryCard label="Avg Speed" value={ride.avgSpeedKmh.toFixed(1)} unit="km/h" color="green" />
            <SummaryCard label="Economy" value={ride.fuelEconomyKmL.toFixed(1)} unit="km/L" color="amber" />
          </div>

          {/* Map + Charts */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            {/* Map */}
            <div className="card overflow-hidden">
              <div className="p-4 border-b border-gray-200 dark:border-gray-800">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Route Map</h3>
              </div>
              <div className="h-80">
                <MapContainer center={mapCenter} zoom={13} scrollWheelZoom={true}>
                  <TileLayer
                    attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                    url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                  />
                  {ride.startLat && ride.startLng && ride.endLat && ride.endLng && (
                    <>
                      <Polyline
                        positions={[
                          [ride.startLat, ride.startLng],
                          [ride.endLat, ride.endLng],
                        ]}
                        pathOptions={{ color: '#14b8a6', weight: 4, opacity: 0.8 }}
                      />
                      <Marker position={[ride.startLat, ride.startLng]}>
                        <Popup>Start</Popup>
                      </Marker>
                      <Marker position={[ride.endLat, ride.endLng]}>
                        <Popup>End</Popup>
                      </Marker>
                    </>
                  )}
                </MapContainer>
              </div>
            </div>

            {/* Telemetry Charts */}
            <div className="card">
              <div className="p-4 border-b border-gray-200 dark:border-gray-800">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Telemetry</h3>
              </div>
              <div className="p-4 h-80">
                <ResponsiveContainer width="100%" height="100%">
                  <LineChart data={telemetry} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
                    <XAxis
                      dataKey="timestamp"
                      tick={{ fontSize: 10, fill: '#9ca3af' }}
                      axisLine={false}
                      tickLine={false}
                      tickFormatter={(value) => new Date(value).toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit' })}
                    />
                    <YAxis
                      tick={{ fontSize: 10, fill: '#9ca3af' }}
                      axisLine={false}
                      tickLine={false}
                    />
                    <Tooltip
                      contentStyle={{
                        backgroundColor: '#1f2937',
                        border: 'none',
                        borderRadius: '8px',
                      }}
                      labelStyle={{ color: '#fff', fontSize: '11px' }}
                    />
                    <Legend wrapperStyle={{ paddingTop: '10px' }} iconType="circle" iconSize={6} />
                    <Line type="monotone" dataKey="speed" stroke="#14b8a6" strokeWidth={2} dot={false} name="Speed (km/h)" yAxisId="left" />
                    <Line type="monotone" dataKey="rpm" stroke="#f97316" strokeWidth={2} strokeDasharray="5 5" dot={false} name="RPM" yAxisId="right" />
                    <Line type="monotone" dataKey="fuel" stroke="#eab308" strokeWidth={2} strokeDasharray="2 2" dot={false} name="Fuel (bars)" yAxisId="left" />
                  </LineChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          {/* Segment Breakdown */}
          <div className="card p-4">
            <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Segment Breakdown</h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <SegmentCard
                label="City"
                distance={ride.cityKm}
                economy={ride.cityEconomyKmL || ride.fuelEconomyKmL}
                color="green"
                icon="🏙️"
              />
              <SegmentCard
                label="Highway"
                distance={ride.highwayKm}
                economy={ride.highwayEconomyKmL || ride.fuelEconomyKmL}
                color="blue"
                icon="🛣️"
              />
              <SegmentCard
                label="Idle"
                distance={ride.idleKm}
                economy={0}
                color="gray"
                icon="⏸️"
              />
            </div>
          </div>

          {/* Additional Metrics */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
            <MetricCard label="Max Speed" value={ride.maxSpeedKmh.toFixed(1)} unit="km/h" />
            <MetricCard label="Max RPM" value={ride.maxRpm.toFixed(0)} unit="" />
            <MetricCard label="Fuel Used" value={ride.fuelUsedL.toFixed(2)} unit="L" />
            <MetricCard label="CO₂" value={ride.co2g.toFixed(0)} unit="g" />
            <MetricCard label="Fuel Cost" value={ride.fuelCost.toFixed(0)} unit="INR" />
            <MetricCard label="Anomalies" value={ride.anomalyCount.toString()} unit="" />
          </div>
        </div>
      </main>
    </div>
  )
}

function SummaryCard({ label, value, unit, color }: { label: string; value: string; unit: string; color: string }) {
  const colorMap: Record<string, string> = {
    maddy: 'bg-maddy-100 dark:bg-maddy-900/30 text-maddy-700 dark:text-maddy-300',
    blue: 'bg-blue-100 dark:bg-blue-900/30 text-blue-700 dark:text-blue-300',
    green: 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300',
    amber: 'bg-amber-100 dark:bg-amber-900/30 text-amber-700 dark:text-amber-300',
  }

  return (
    <div className={`card p-4 ${colorMap[color]}`}>
      <p className="text-xs font-medium text-gray-500 dark:text-gray-400 mb-1">{label}</p>
      <div className="flex items-baseline gap-1">
        <span className="text-2xl font-bold font-mono tabular-nums">{value}</span>
        {unit && <span className="text-sm font-medium">{unit}</span>}
      </div>
    </div>
  )
}

function SegmentCard({ label, distance, economy, color, icon }: { label: string; distance: number; economy: number; color: string; icon: string }) {
  const colorMap: Record<string, string> = {
    green: 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300',
    blue: 'bg-blue-100 dark:bg-blue-900/30 text-blue-700 dark:text-blue-300',
    gray: 'bg-gray-100 dark:bg-gray-800 text-gray-700 dark:text-gray-300',
  }

  return (
    <div className={`card p-4 ${colorMap[color]}`}>
      <div className="flex items-center gap-2 mb-2">
        <span className="text-xl">{icon}</span>
        <span className="font-medium text-gray-900 dark:text-white">{label}</span>
      </div>
      <div className="space-y-1">
        <div className="flex justify-between text-sm">
          <span className="text-gray-600 dark:text-gray-400">Distance</span>
          <span className="font-mono font-semibold">{distance.toFixed(1)} km</span>
        </div>
        {economy > 0 && (
          <div className="flex justify-between text-sm">
            <span className="text-gray-600 dark:text-gray-400">Economy</span>
            <span className="font-mono font-semibold">{economy.toFixed(1)} km/L</span>
          </div>
        )}
      </div>
    </div>
  )
}

function MetricCard({ label, value, unit }: { label: string; value: string; unit: string }) {
  return (
    <div className="card p-4">
      <p className="text-xs font-medium text-gray-500 dark:text-gray-400 mb-1">{label}</p>
      <div className="flex items-baseline gap-1">
        <span className="text-xl font-bold font-mono tabular-nums text-gray-900 dark:text-white">{value}</span>
        {unit && <span className="text-sm text-gray-500 dark:text-gray-400">{unit}</span>}
      </div>
    </div>
  )
}

function formatDuration(ms: number): string {
  const hours = Math.floor(ms / 3600000)
  const minutes = Math.floor((ms % 3600000) / 60000)
  if (hours > 0) return `${hours}h ${minutes}m`
  return `${minutes}m`
}

function generateMockTelemetry(ride: RideDetailData): Array<{ timestamp: number; speed: number; rpm: number; fuel: number; temp: number; voltage: number }> {
  const points = 50
  const result = []
  const startTime = ride.startMs
  const interval = ride.durationMs / points

  for (let i = 0; i <= points; i++) {
    const progress = i / points
    const timestamp = startTime + i * interval
    // Simulate realistic patterns
    const speed = Math.max(0, ride.avgSpeedKmh * (0.5 + Math.sin(progress * Math.PI * 4) * 0.5 + Math.random() * 0.3))
    const rpm = Math.max(800, ride.avgRpm * (0.6 + Math.sin(progress * Math.PI * 3) * 0.4 + Math.random() * 0.2))
    const fuel = Math.max(0, 5 - progress * 3 + Math.random() * 0.5)
    const temp = 80 + progress * 15 + Math.random() * 5
    const voltage = 14.4 - progress * 0.5 + Math.random() * 0.2

    result.push({ timestamp, speed, rpm, fuel, temp, voltage })
  }

  return result
}