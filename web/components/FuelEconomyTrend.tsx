'use client'

import { useEffect, useRef } from 'react'
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend } from 'recharts'
import { RideData } from '@/app/dashboard/page'
import { SettingsData } from '@/app/dashboard/page'

interface FuelEconomyTrendProps {
  rides: RideData[]
  settings: SettingsData | null
}

export function FuelEconomyTrend({ rides, settings }: FuelEconomyTrendProps) {
  const chartRef = useRef<HTMLDivElement>(null)

  // Prepare chart data
  const chartData = rides.map((ride, index) => ({
    name: new Date(ride.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric' }),
    overall: ride.fuelEconomyKmL,
    city: ride.cityEconomyKmL || ride.fuelEconomyKmL,
    highway: ride.highwayEconomyKmL || ride.fuelEconomyKmL,
    index,
  })).reverse()

  if (rides.length === 0) {
    return (
      <div className="card p-6">
        <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Fuel Economy Trend</h3>
        <div className="flex items-center justify-center h-48 text-gray-400 dark:text-gray-500">
          No ride data available
        </div>
      </div>
    )
  }

  const avgOverall = rides.reduce((sum, r) => sum + r.fuelEconomyKmL, 0) / rides.length
  const avgCity = rides.reduce((sum, r) => sum + (r.cityEconomyKmL || r.fuelEconomyKmL), 0) / rides.length
  const avgHighway = rides.reduce((sum, r) => sum + (r.highwayEconomyKmL || r.fuelEconomyKmL), 0) / rides.length

  return (
    <div className="card p-4">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-sm font-semibold text-gray-900 dark:text-white">Fuel Economy Trend</h3>
        <div className="flex items-center gap-4 text-xs">
          <span className="flex items-center gap-1 text-maddy-600 dark:text-maddy-400">
            <span className="w-2 h-2 rounded-full bg-maddy-500" /> Overall: {avgOverall.toFixed(1)} km/L
          </span>
          <span className="flex items-center gap-1 text-blue-600 dark:text-blue-400">
            <span className="w-2 h-2 rounded-full bg-blue-500" /> City: {avgCity.toFixed(1)}
          </span>
          <span className="flex items-center gap-1 text-green-600 dark:text-green-400">
            <span className="w-2 h-2 rounded-full bg-green-500" /> Highway: {avgHighway.toFixed(1)}
          </span>
        </div>
      </div>

      <div className="h-56" ref={chartRef}>
        <ResponsiveContainer width="100%" height="100%">
          <LineChart data={chartData} margin={{ top: 5, right: 10, left: 0, bottom: 0 }}>
            <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" vertical={false} />
            <XAxis
              dataKey="name"
              tick={{ fontSize: 10, fill: '#9ca3af' }}
              axisLine={false}
              tickLine={false}
              interval={Math.max(1, Math.floor(chartData.length / 6))}
            />
            <YAxis
              tick={{ fontSize: 10, fill: '#9ca3af' }}
              axisLine={false}
              tickLine={false}
              tickFormatter={(value) => `${value}`}
            />
            <Tooltip
              contentStyle={{
                backgroundColor: '#1f2937',
                border: 'none',
                borderRadius: '8px',
                boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1)',
              }}
              labelStyle={{ color: '#fff', fontSize: '11px' }}
              formatter={(value: number) => [`${value.toFixed(1)} km/L`, '']}
            />
            <Legend
              wrapperStyle={{ paddingTop: '10px' }}
              iconType="circle"
              iconSize={6}
              formatter={(value) => (
                <span style={{ fontSize: '11px', color: '#6b7280' }}>{value}</span>
              )}
            />
            <Line
              type="monotone"
              dataKey="overall"
              stroke="#14b8a6"
              strokeWidth={2}
              dot={false}
              activeDot={{ r: 6, strokeWidth: 2 }}
              name="Overall"
            />
            <Line
              type="monotone"
              dataKey="city"
              stroke="#3b82f6"
              strokeWidth={2}
              strokeDasharray="5 5"
              dot={false}
              activeDot={{ r: 6, strokeWidth: 2 }}
              name="City"
            />
            <Line
              type="monotone"
              dataKey="highway"
              stroke="#22c55e"
              strokeWidth={2}
              strokeDasharray="2 2"
              dot={false}
              activeDot={{ r: 6, strokeWidth: 2 }}
              name="Highway"
            />
          </LineChart>
        </ResponsiveContainer>
      </div>

      {settings && (
        <div className="mt-4 p-3 bg-gray-50 dark:bg-gray-800/50 rounded-lg">
          <div className="flex items-center justify-between text-sm">
            <span className="text-gray-600 dark:text-gray-400">Est. Cost / km</span>
            <span className="font-mono font-semibold text-gray-900 dark:text-white">
              {(settings.fuelPricePerLiter / avgOverall).toFixed(2)} {settings.currency}
            </span>
          </div>
        </div>
      )}
    </div>
  )
}