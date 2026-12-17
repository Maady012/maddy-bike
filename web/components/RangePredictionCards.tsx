'use client'

interface RangePredictionCardsProps {
  current: number
  city: number
  highway: number
  eco: number
}

const scenarios = [
  { key: 'current', label: 'Current Style', color: 'maddy' },
  { key: 'city', label: 'City Commute', color: 'blue' },
  { key: 'highway', label: 'Highway Cruise', color: 'green' },
  { key: 'eco', label: 'Eco Mode', color: 'emerald' },
] as const

export function RangePredictionCards({ current, city, highway, eco }: RangePredictionCardsProps) {
  const values = { current, city, highway, eco }

  return (
    <div className="card p-4">
      <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-3">Range Prediction</h3>
      <div className="grid grid-cols-2 gap-3">
        {scenarios.map(({ key, label, color }) => {
          const value = values[key]
          const colorClasses = {
            maddy: 'bg-maddy-100 dark:bg-maddy-900/30 text-maddy-700 dark:text-maddy-300',
            blue: 'bg-blue-100 dark:bg-blue-900/30 text-blue-700 dark:text-blue-300',
            green: 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300',
            emerald: 'bg-emerald-100 dark:bg-emerald-900/30 text-emerald-700 dark:text-emerald-300',
          }

          return (
            <div
              key={key}
              className={`p-3 rounded-xl ${colorClasses[color]} text-center`}
            >
              <div className="text-2xl font-bold font-mono tabular-nums">{value}</div>
              <div className="text-xs font-medium mt-0.5">km</div>
              <div className="text-xs text-gray-500 dark:text-gray-400 mt-1">{label}</div>
            </div>
          )
        })}
      </div>
      <p className="text-xs text-gray-500 dark:text-gray-400 text-center mt-3">
        Based on current fuel level & recent consumption patterns
      </p>
    </div>
  )
}