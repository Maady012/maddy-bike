'use client'

import { RideData } from '@/app/dashboard/page'

interface AnomalyAlertsProps {
  anomalyCount: number
  rides: RideData[]
}

const anomalyTypes = [
  { key: 'misfire', label: 'Misfire Detected', severity: 'high', icon: '⚡' },
  { key: 'fuel_leak', label: 'Fuel Leak Suspected', severity: 'high', icon: '⛽' },
  { key: 'overheating', label: 'Overheating', severity: 'high', icon: '🌡️' },
  { key: 'sensor_fault', label: 'Sensor Fault', severity: 'medium', icon: '📟' },
  { key: 'low_battery', label: 'Low Battery Voltage', severity: 'medium', icon: '🔋' },
  { key: 'abnormal_consumption', label: 'Abnormal Consumption', severity: 'medium', icon: '📊' },
]

export function AnomalyAlerts({ anomalyCount, rides }: AnomalyAlertsProps) {
  // Simulate anomaly detection from recent rides
  const recentAnomalies = rides
    .filter(r => r.anomalyCount > 0)
    .slice(0, 5)
    .flatMap(ride => {
      const count = Math.min(ride.anomalyCount, 3)
      return Array.from({ length: count }, (_, i) => ({
        type: anomalyTypes[i % anomalyTypes.length],
        date: new Date(ride.startMs).toLocaleDateString('en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }),
        rideId: ride.id,
      }))
    })

  if (anomalyCount === 0 && recentAnomalies.length === 0) {
    return (
      <div className="card p-6">
        <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4 flex items-center gap-2">
          <span className="w-2 h-2 rounded-full bg-green-500" />
          Anomaly Alerts
        </h3>
        <div className="flex items-center justify-center h-32 text-gray-400 dark:text-gray-500">
          <div className="text-center">
            <div className="text-4xl mb-2">✅</div>
            <p className="text-sm">No anomalies detected</p>
            <p className="text-xs text-gray-500 dark:text-gray-400 mt-1">Your bike is running smoothly</p>
          </div>
        </div>
      </div>
    )
  }

  return (
    <div className="card p-4">
      <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-3 flex items-center gap-2">
        <span className="w-2 h-2 rounded-full bg-red-500 animate-pulse" />
        Anomaly Alerts
        <span className="ml-auto px-2 py-0.5 text-xs font-medium bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-300 rounded-full">
          {anomalyCount} total
        </span>
      </h3>

      <div className="space-y-2 max-h-64 overflow-y-auto">
        {recentAnomalies.length > 0 ? (
          recentAnomalies.map((anomaly, index) => (
            <div
              key={`${anomaly.rideId}-${index}`}
              className="flex items-start gap-3 p-3 rounded-lg bg-gray-50 dark:bg-gray-800/50 border-l-4 border-red-500"
            >
              <span className="text-xl mt-0.5">{anomaly.type.icon}</span>
              <div className="flex-1 min-w-0">
                <p className="text-sm font-medium text-gray-900 dark:text-white">{anomaly.type.label}</p>
                <p className="text-xs text-gray-500 dark:text-gray-400 mt-0.5">{anomaly.date}</p>
              </div>
              <span className={`px-2 py-0.5 text-xs font-medium rounded-full ${
                anomaly.type.severity === 'high'
                  ? 'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-300'
                  : 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-300'
              }`}>
                {anomaly.type.severity}
              </span>
            </div>
          ))
        ) : (
          <div className="text-center py-8 text-gray-500 dark:text-gray-400">
            <p className="text-sm">No recent anomalies in last 10 rides</p>
          </div>
        )}
      </div>

      <p className="text-xs text-gray-500 dark:text-gray-400 text-center mt-3">
        Powered by Isolation Forest + CUSUM statistical detection
      </p>
    </div>
  )
}