'use client'

interface ComponentWearBarsProps {
  enginePct: number
  brakePct: number
  tirePct: number
}

const components = [
  {
    key: 'engine',
    label: 'Engine',
    icon: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
      </svg>
    ),
    color: 'orange',
    unit: 'hrs',
    estimate: 'Next service: 500 hrs',
  },
  {
    key: 'brake',
    label: 'Brakes',
    icon: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
      </svg>
    ),
    color: 'red',
    unit: '%',
    estimate: 'Replace at 80%',
  },
  {
    key: 'tire',
    label: 'Tires',
    icon: (
      <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24">
        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
      </svg>
    ),
    color: 'blue',
    unit: '%',
    estimate: 'Replace at 70%',
  },
] as const

const colorClasses = {
  orange: { bg: 'bg-orange-100 dark:bg-orange-900/30', text: 'text-orange-700 dark:text-orange-300', bar: 'bg-orange-500' },
  red: { bg: 'bg-red-100 dark:bg-red-900/30', text: 'text-red-700 dark:text-red-300', bar: 'bg-red-500' },
  blue: { bg: 'bg-blue-100 dark:bg-blue-900/30', text: 'text-blue-700 dark:text-blue-300', bar: 'bg-blue-500' },
  green: { bg: 'bg-green-100 dark:bg-green-900/30', text: 'text-green-700 dark:text-green-300', bar: 'bg-green-500' },
  yellow: { bg: 'bg-yellow-100 dark:bg-yellow-900/30', text: 'text-yellow-700 dark:text-yellow-300', bar: 'bg-yellow-500' },
}

export function ComponentWearBars({ enginePct, brakePct, tirePct }: ComponentWearBarsProps) {
  const values = { engine: enginePct, brake: brakePct, tire: tirePct }

  return (
    <div className="card p-4">
      <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-4">Component Wear</h3>
      <div className="space-y-4">
        {components.map(({ key, label, icon, color, unit, estimate }) => {
          const pct = values[key as keyof typeof values]
          const colors = colorClasses[color as keyof typeof colorClasses]
          const isCritical = pct >= 80
          const isWarning = pct >= 60

          return (
            <div key={key} className="animate-slide-up">
              <div className="flex items-center justify-between mb-2">
                <div className="flex items-center gap-2">
                  <div className={`p-2 rounded-lg ${colors.bg}`}>
                    {icon}
                  </div>
                  <div>
                    <p className="text-sm font-medium text-gray-900 dark:text-white">{label}</p>
                    <p className="text-xs text-gray-500 dark:text-gray-400">{estimate}</p>
                  </div>
                </div>
                <div className="text-right">
                  <p className={`text-lg font-bold font-mono tabular-nums ${colors.text}`}>
                    {pct.toFixed(0)}<span className="text-sm font-normal">{unit}</span>
                  </p>
                  {isCritical && (
                    <p className="text-xs text-red-600 dark:text-red-400">⚠️ Service needed</p>
                  )}
                  {isWarning && !isCritical && (
                    <p className="text-xs text-yellow-600 dark:text-yellow-400">⚡ Monitor closely</p>
                  )}
                </div>
              </div>
              <div className="h-2 bg-gray-100 dark:bg-gray-800 rounded-full overflow-hidden">
                <div
                  className={`h-full rounded-full transition-all duration-1000 ease-out ${
                    isCritical ? 'bg-red-500' : isWarning ? 'bg-yellow-500' : colors.bar
                  }`}
                  style={{ width: `${Math.min(pct, 100)}%` }}
                />
              </div>
            </div>
          )
        })}
      </div>

      <div className="mt-4 p-3 bg-gray-50 dark:bg-gray-800/50 rounded-lg">
        <p className="text-xs text-gray-600 dark:text-gray-400 text-center">
          Engine: Based on RPM × time | Brakes: Deceleration events &gt; 5 km/h/s | Tires: Distance + lean angle estimation
        </p>
      </div>
    </div>
  )
}