'use client'

import { useEffect, useRef } from 'react'

interface EcoScoreGaugeProps {
  score: number
  size?: number
}

export function EcoScoreGauge({ score, size = 280 }: EcoScoreGaugeProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null)
  const animationRef = useRef<number>()
  const currentScoreRef = useRef(0)

  useEffect(() => {
    const canvas = canvasRef.current
    if (!canvas) return

    const ctx = canvas.getContext('2d')
    if (!ctx) return

    const dpr = window.devicePixelRatio || 1
    const rect = canvas.getBoundingClientRect()
    canvas.width = rect.width * dpr
    canvas.height = rect.height * dpr
    ctx.scale(dpr, dpr)

    const centerX = rect.width / 2
    const centerY = rect.height / 2
    const radius = Math.min(centerX, centerY) - 20

    // Clamp score
    const targetScore = Math.max(0, Math.min(100, score))

    // Animation
    let startTime: number | null = null
    const duration = 1500

    const animate = (timestamp: number) => {
      if (!startTime) startTime = timestamp
      const progress = Math.min((timestamp - startTime) / duration, 1)
      const eased = 1 - Math.pow(1 - progress, 3) // easeOutCubic
      currentScoreRef.current = targetScore * eased

      draw(ctx, centerX, centerY, radius, currentScoreRef.current)

      if (progress < 1) {
        animationRef.current = requestAnimationFrame(animate)
      }
    }

    animationRef.current = requestAnimationFrame(animate)

    return () => {
      if (animationRef.current) cancelAnimationFrame(animationRef.current)
    }
  }, [score, size])

  const draw = (
    ctx: CanvasRenderingContext2D,
    cx: number,
    cy: number,
    radius: number,
    currentScore: number
  ) => {
    const width = cx * 2
    const height = cy * 2
    ctx.clearRect(0, 0, width, height)

    // Background track
    ctx.beginPath()
    ctx.arc(cx, cy, radius, Math.PI * 0.75, Math.PI * 2.25)
    ctx.lineWidth = 16
    ctx.strokeStyle = '#e5e7eb' // gray-200
    ctx.lineCap = 'round'
    ctx.stroke()

    // Score arc
    const startAngle = Math.PI * 0.75
    const endAngle = startAngle + (Math.PI * 1.5) * (currentScore / 100)

    // Gradient for score
    const gradient = ctx.createLinearGradient(
      cx - radius, cy - radius,
      cx + radius, cy + radius
    )

    if (currentScore >= 80) {
      gradient.addColorStop(0, '#14b8a6') // maddy-500
      gradient.addColorStop(1, '#0d9488') // maddy-600
    } else if (currentScore >= 60) {
      gradient.addColorStop(0, '#22c55e') // green-500
      gradient.addColorStop(1, '#16a34a') // green-600
    } else if (currentScore >= 40) {
      gradient.addColorStop(0, '#eab308') // yellow-500
      gradient.addColorStop(1, '#ca8a04') // yellow-600
    } else {
      gradient.addColorStop(0, '#ef4444') // red-500
      gradient.addColorStop(1, '#dc2626') // red-600
    }

    ctx.beginPath()
    ctx.arc(cx, cy, radius, startAngle, endAngle)
    ctx.lineWidth = 16
    ctx.strokeStyle = gradient
    ctx.lineCap = 'round'
    ctx.stroke()

    // Center score text
    ctx.font = `bold ${radius * 0.5}px 'JetBrains Mono', monospace`
    ctx.fillStyle = '#111827' // gray-900
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillText(Math.round(currentScore).toString(), cx, cy - 8)

    ctx.font = `${radius * 0.14}px 'Inter', sans-serif`
    ctx.fillStyle = '#6b7280' // gray-500
    ctx.fillText('/100', cx, cy + radius * 0.35)

    // Labels
    ctx.font = `${radius * 0.12}px 'Inter', sans-serif`
    ctx.fillStyle = '#9ca3af' // gray-400
    ctx.textAlign = 'left'
    ctx.fillText('Poor', cx - radius * 0.9, cy + radius * 0.1)
    ctx.textAlign = 'right'
    ctx.fillText('Excellent', cx + radius * 0.9, cy + radius * 0.1)
  }

  return (
    <div className="flex flex-col items-center">
      <canvas
        ref={canvasRef}
        width={size}
        height={size}
        className="w-full h-auto max-w-[280px]"
        role="img"
        aria-label={`Eco score: ${score} out of 100`}
      />
    </div>
  )
}