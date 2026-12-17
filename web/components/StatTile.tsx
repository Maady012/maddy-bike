'use client'

import { useEffect, useRef, useState } from 'react'

interface StatTileProps {
  label: string
  value: string | number
  unit: string
  icon: React.ReactNode
  trend?: { value: number; label: string } | null
  isLive?: boolean
}

export function StatTile({ label, value, unit, icon, trend, isLive }: StatTileProps) {
  const [displayValue, setDisplayValue] = useState<string>('0')
  const targetValueRef = useRef<string>(value.toString())
  const animationRef = useRef<number>()

  useEffect(() => {
    targetValueRef.current = value.toString()
    animateValue()
  }, [value])

  const animateValue = () => {
    const target = parseFloat(targetValueRef.current)
    const start = parseFloat(displayValue) || 0
    const duration = 800
    const startTime = Date.now()

    const tick = () => {
      const elapsed = Date.now() - startTime
      const progress = Math.min(elapsed / duration, 1)
      const eased = 1 - Math.pow(1 - progress, 3) // easeOutCubic
      const current = start + (target - start) * eased
      setDisplayValue(current.toFixed(target % 1 === 0 ? 0 : 1))

      if (progress < 1) {
        animationRef.current = requestAnimationFrame(tick)
      }
    }

    if (animationRef.current) cancelAnimationFrame(animationRef.current)
    animationRef.current = requestAnimationFrame(tick)
  }

  useEffect(() => {
    return () => {
      if (animationRef.current) cancelAnimationFrame(animationRef.current)
    }
  }, [])

  return (
    <div className="stat-tile group">
      <div className="flex items-start justify-between">
        <div className="flex flex-col gap-1">
          <span className="text-xs font-medium text-gray-500 dark:text-gray-400">{label}</span>
          <div className="flex items-baseline gap-1">
            <span className="text-2xl lg:text-3xl font-bold tabular-nums font-mono text-gray-900 dark:text-white">
              {displayValue}
            </span>
            {unit && (
              <span className="text-sm text-gray-500 dark:text-gray-400 font-medium">{unit}</span>
            )}
          </div>
          {trend && (
            <span className={`text-xs font-medium flex items-center gap-1 ${
              trend.value >= 0 ? 'text-green-600 dark:text-green-400' : 'text-red-600 dark:text-red-400'
            }`}>
              <svg className="w-3 h-3" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d={trend.value >= 0 ? 'M5 10l7-7m0 0l7 7m-7-7v18' : 'M19 14l-7 7m0 0l-7-7m7 7V5'} />
              </svg>
              {trend.value >= 0 ? '+' : ''}{trend.value.toFixed(1)}% {trend.label}
            </span>
          )}
        </div>
        <div className={`p-2 rounded-xl ${
          isLive ? 'bg-maddy-100 dark:bg-maddy-900/30 animate-pulse' : 'bg-gray-100 dark:bg-gray-800'
        }`}>
          {icon}
        </div>
      </div>
      {isLive && (
        <div className="mt-2 h-1.5 bg-gray-100 dark:bg-gray-800 rounded-full overflow-hidden">
          <div className="h-full bg-maddy-500 w-1/4 animate-pulse" />
        </div>
      )}
    </div>
  )
}