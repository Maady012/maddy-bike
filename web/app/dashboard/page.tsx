'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { subscribeToUserRides, subscribeToUserSettings } from '@/lib/firebase/client'
import { EcoScoreGauge } from '@/components/EcoScoreGauge'
import { StatTile } from '@/components/StatTile'
import { RangePredictionCards } from '@/components/RangePredictionCards'
import { FuelEconomyTrend } from '@/components/FuelEconomyTrend'
import { AnomalyAlerts } from '@/components/AnomalyAlerts'
import { ComponentWearBars } from '@/components/ComponentWearBars'

interface RideData {
  id: string
  ecoScore: number
  fuelEconomyKmL: number
  distanceKm: number
  startMs: number
  cityKm: number
  highwayKm: number
  idleKm: number
  cityEconomyKmL: number
  highwayEconomyKmL: number
  anomalyCount: number
  componentWearEnginePct: number
  componentWearBrakePct: number
  componentWearTirePct: number
  co2g: number
  fuelCost: number
}

interface SettingsData {
  fuelPricePerLiter: number
  currency: string
  unitsMetric: boolean
}

export default function DashboardPage() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [rides, setRides] = useState<RideData[]>([])
  const [settings, setSettings] = useState<SettingsData | null>(null)
  const [latestRide, setLatestRide] = useState<RideData | null>(null)

  useEffect(() => {
    const unsubscribeAuth = onAuthStateChange((user) => {
      setUser(user)
      setLoading(false)
    })

    return () => unsubscribeAuth()
  }, [])

  useEffect(() => {
    if (!user) return

    const unsubscribeRides = subscribeToUserRides(user.uid, (ridesData) => {
      const typedRides = ridesData as RideData[]
      setRides(typedRides)
      if (typedRides.length > 0) {
        setLatestRide(typedRides[0])
      }
    })

    const unsubscribeSettings = subscribeToUserSettings(user.uid, (settingsData) => {
      if (settingsData) {
        setSettings(settingsData as SettingsData)
      }
    })

    return () => {
      unsubscribeRides()
      unsubscribeSettings()
    }
  }, [user])

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
        <div className="animate-pulse flex items-center gap-3">
          <svg className="w-8 h-8 text-maddy-600 animate-spin" fill="none" viewBox="0 0 24 24">
            <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
            <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
          </svg>
          <span className="text-gray-600 dark:text-gray-400">Loading dashboard...</span>
        </div>
      </div>
    )
  }

  if (!user) {
    return null // Middleware will redirect
  }

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-7xl mx-auto space-y-6">
          {/* Header */}
          <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4 animate-fade-in">
            <div>
              <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">Dashboard</h1>
              <p className="text-gray-500 dark:text-gray-400 mt-1">Real-time overview of your Jupiter 125</p>
            </div>
            <div className="flex items-center gap-3">
              <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-sm font-medium bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400">
                <span className="w-2 h-2 rounded-full bg-green-500 animate-pulse" />
                Connected
              </span>
            </div>
          </div>

          {/* Hero Stats Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4 animate-slide-up" style={{ animationDelay: '50ms' }}>
            <StatTile
              label="Speed"
              value={latestRide ? '—' : '—'}
              unit="km/h"
              icon={<SpeedIcon />}
              trend={null}
              isLive={true}
            />
            <StatTile
              label="RPM"
              value={latestRide ? '—' : '—'}
              unit=""
              icon={<RpmIcon />}
              trend={null}
              isLive={true}
            />
            <StatTile
              label="Fuel"
              value={latestRide ? '—' : '—'}
              unit="bars"
              icon={<FuelIcon />}
              trend={null}
              isLive={true}
            />
            <StatTile
              label="Battery"
              value={latestRide ? '—' : '—'}
              unit="V"
              icon={<BatteryIcon />}
              trend={null}
              isLive={true}
            />
            <StatTile
              label="Temp"
              value={latestRide ? '—' : '—'}
              unit="°C"
              icon={<TempIcon />}
              trend={null}
              isLive={true}
            />
            <StatTile
              label="DTE"
              value={latestRide ? '—' : '—'}
              unit="km"
              icon={<DteIcon />}
              trend={null}
              isLive={true}
            />
          </div>

          {/* Eco Score Gauge + Range Predictions */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-4 animate-slide-up" style={{ animationDelay: '100ms' }}>
            <div className="lg:col-span-2 card p-6">
              <h2 className="text-lg font-semibold text-gray-900 dark:text-white mb-4">Eco Score</h2>
              <EcoScoreGauge score={latestRide?.ecoScore ?? 0} size={280} />
              <p className="text-center text-sm text-gray-500 dark:text-gray-400 mt-3">
                Based on smoothness, efficiency, idle time, gear usage & warm-up
              </p>
            </div>
            <RangePredictionCards
              current={latestRide ? Math.round(latestRide.fuelEconomyKmL * 5) : 0}
              city={latestRide ? Math.round((latestRide.cityEconomyKmL || latestRide.fuelEconomyKmL) * 5) : 0}
              highway={latestRide ? Math.round((latestRide.highwayEconomyKmL || latestRide.fuelEconomyKmL) * 5) : 0}
              eco={latestRide ? Math.round(latestRide.fuelEconomyKmL * 6) : 0}
            />
          </div>

          {/* Fuel Economy Trend + Anomaly Alerts */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 animate-slide-up" style={{ animationDelay: '150ms' }}>
            <FuelEconomyTrend
              rides={rides.slice(0, 30).reverse()}
              settings={settings}
            />
            <AnomalyAlerts
              anomalyCount={latestRide?.anomalyCount ?? 0}
              rides={rides.slice(0, 10)}
            />
          </div>

          {/* Component Wear */}
          <div className="animate-slide-up" style={{ animationDelay: '200ms' }}>
            <ComponentWearBars
              enginePct={latestRide?.componentWearEnginePct ?? 0}
              brakePct={latestRide?.componentWearBrakePct ?? 0}
              tirePct={latestRide?.componentWearTirePct ?? 0}
            />
          </div>

          {/* Quick Stats Row */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 animate-slide-up" style={{ animationDelay: '250ms' }}>
            <StatTile
              label="Total Distance"
              value={rides.reduce((sum, r) => sum + r.distanceKm, 0).toFixed(1)}
              unit="km"
              icon={<DistanceIcon />}
            />
            <StatTile
              label="Avg Economy"
              value={rides.length > 0 ? (rides.reduce((sum, r) => sum + r.fuelEconomyKmL, 0) / rides.length).toFixed(1) : '—'}
              unit="km/L"
              icon={<EconomyIcon />}
            />
            <StatTile
              label="CO₂ Saved"
              value={rides.reduce((sum, r) => sum + r.co2g, 0).toFixed(0)}
              unit="g"
              icon={<Co2Icon />}
            />
            <StatTile
              label="Fuel Cost"
              value={settings ? (rides.reduce((sum, r) => sum + r.fuelCost, 0) * settings.fuelPricePerLiter).toFixed(0) : '—'}
              unit={settings?.currency || 'INR'}
              icon={<CostIcon />}
            />
          </div>
        </div>
      </main>
    </div>
  )
}

// Icon components
function SpeedIcon() {
  return (
    <svg className="w-6 h-6 text-maddy-600 dark:text-maddy-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
    </svg>
  )
}

function RpmIcon() {
  return (
    <svg className="w-6 h-6 text-orange-600 dark:text-orange-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 4v16m8-8H4" />
    </svg>
  )
}

function FuelIcon() {
  return (
    <svg className="w-6 h-6 text-amber-600 dark:text-amber-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3.055 11H5a2 2 0 012 2v1a2 2 0 002 2 2 2 0 012 2v2.945M8 3.935V5.5A2.5 2.5 0 0010.5 8h.5a2 2 0 012 2 2 2 0 104 0 2 2 0 012-2h1.064M15 20.488V18a2 2 0 012-2h3.064M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  )
}

function BatteryIcon() {
  return (
    <svg className="w-6 h-6 text-green-600 dark:text-green-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13.19 8.688a4.5 4.5 0 011.242 7.244l-4.5 4.5a4.5 4.5 0 01-6.364-6.364l1.757-1.757m13.35-.622l1.757-1.757a4.5 4.5 0 00-6.364-6.364l-4.5 4.5a4.5 4.5 0 001.242 7.244" />
    </svg>
  )
}

function TempIcon() {
  return (
    <svg className="w-6 h-6 text-red-600 dark:text-red-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
    </svg>
  )
}

function DteIcon() {
  return (
    <svg className="w-6 h-6 text-blue-600 dark:text-blue-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
    </svg>
  )
}

function DistanceIcon() {
  return (
    <svg className="w-6 h-6 text-purple-600 dark:text-purple-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 18.657A8 8 0 016.343 7.343S7 9 9 10c0-2 .5-5 2.986-7C14 5 16.09 5.777 17.656 7.343A7.975 7.975 0 0120 13a7.975 7.975 0 01-2.343 5.657z" />
    </svg>
  )
}

function EconomyIcon() {
  return (
    <svg className="w-6 h-6 text-teal-600 dark:text-teal-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  )
}

function Co2Icon() {
  return (
    <svg className="w-6 h-6 text-emerald-600 dark:text-emerald-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3.055 11H5a2 2 0 012 2v1a2 2 0 002 2 2 2 0 012 2v2.945M8 3.935V5.5A2.5 2.5 0 0010.5 8h.5a2 2 0 012 2 2 2 0 104 0 2 2 0 012-2h1.064M15 20.488V18a2 2 0 012-2h3.064M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  )
}

function CostIcon() {
  return (
    <svg className="w-6 h-6 text-indigo-600 dark:text-indigo-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
    </svg>
  )
}