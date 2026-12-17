'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { subscribeToUserRides, firestorePaths } from '@/lib/firebase/client'
import { collection, query, orderBy, limit, getDocs, startAfter, DocumentSnapshot } from 'firebase/firestore'
import { db } from '@/lib/firebase/client'
import { formatDistanceToNow } from 'date-fns'

interface RideData {
  id: string
  startMs: number
  endMs: number
  distanceKm: number
  durationMs: number
  avgSpeedKmh: number
  maxSpeedKmh: number
  fuelEconomyKmL: number
  ecoScore: number
  cityKm: number
  highwayKm: number
  idleKm: number
  anomalyCount: number
}

export default function HistoryPage() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [rides, setRides] = useState<RideData[]>([])
  const [loadingMore, setLoadingMore] = useState(false)
  const [hasMore, setHasMore] = useState(true)
  const [lastDoc, setLastDoc] = useState<DocumentSnapshot | null>(null)
  const [filter, setFilter] = useState<'all' | 'commute' | 'leisure' | 'errand'>('all')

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

  const loadMore = async () => {
    if (!user || loadingMore || !hasMore) return
    setLoadingMore(true)

    try {
      const ridesRef = firestorePaths.rides(user.uid)
      let q = query(ridesRef, orderBy('startMs', 'desc'), limit(20))
      if (lastDoc) {
        q = query(ridesRef, orderBy('startMs', 'desc'), startAfter(lastDoc), limit(20))
      }

      const snapshot = await getDocs(q)
      const newRides = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() })) as RideData[]

      if (newRides.length < 20) setHasMore(false)
      if (snapshot.docs.length > 0) setLastDoc(snapshot.docs[snapshot.docs.length - 1])

      setRides(prev => [...prev, ...newRides])
    } catch (error) {
      console.error('Error loading more rides:', error)
    } finally {
      setLoadingMore(false)
    }
  }

  const filteredRides = rides.filter(ride => {
    if (filter === 'all') return true
    // Simple heuristic for ride type
    const highwayRatio = ride.highwayKm / ride.distanceKm
    const cityRatio = ride.cityKm / ride.distanceKm
    if (filter === 'commute') return cityRatio > 0.6 && ride.distanceKm < 30
    if (filter === 'leisure') return highwayRatio > 0.4 || ride.distanceKm > 40
    if (filter === 'errand') return ride.distanceKm < 10 && ride.durationMs < 15 * 60 * 1000
    return true
  })

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
        <Navbar />
        <div className="animate-pulse">Loading...</div>
      </div>
    )
  }

  if (!user) return null

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-4xl mx-auto space-y-6">
          <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
            <div>
              <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">Ride History</h1>
              <p className="text-gray-500 dark:text-gray-400 mt-1">{rides.length} rides recorded</p>
            </div>
            <div className="flex items-center gap-2">
              <select
                value={filter}
                onChange={(e) => setFilter(e.target.value as typeof filter)}
                className="input-field py-2 px-3 text-sm"
              >
                <option value="all">All Rides</option>
                <option value="commute">Commute</option>
                <option value="leisure">Leisure</option>
                <option value="errand">Errand</option>
              </select>
            </div>
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead className="bg-gray-50 dark:bg-gray-800/50">
                  <tr>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Date</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Type</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Distance</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Duration</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Avg Speed</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Economy</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Eco Score</th>
                    <th className="px-4 py-3 text-left text-xs font-semibold text-gray-500 dark:text-gray-400 uppercase tracking-wider">Anomalies</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200 dark:divide-gray-800">
                  {filteredRides.length === 0 ? (
                    <tr>
                      <td colSpan={8} className="px-4 py-12 text-center text-gray-500 dark:text-gray-400">
                        No rides found
                      </td>
                    </tr>
                  ) : (
                    filteredRides.map((ride, index) => (
                      <tr key={ride.id} className={`hover:bg-gray-50 dark:hover:bg-gray-800/50 animate-slide-up`} style={{ animationDelay: `${index * 20}ms` }}>
                        <td className="px-4 py-3 text-sm text-gray-900 dark:text-white">
                          {new Date(ride.startMs).toLocaleDateString('en-US', {
                            weekday: 'short',
                            month: 'short',
                            day: 'numeric',
                            year: 'numeric',
                            hour: '2-digit',
                            minute: '2-digit',
                          })}
                        </td>
                        <td className="px-4 py-3 text-sm">
                          <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${
                            ride.highwayKm / ride.distanceKm > 0.4
                              ? 'bg-blue-100 dark:bg-blue-900/30 text-blue-700 dark:text-blue-300'
                              : ride.cityKm / ride.distanceKm > 0.6
                              ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300'
                              : 'bg-amber-100 dark:bg-amber-900/30 text-amber-700 dark:text-amber-300'
                          }`}>
                            {ride.highwayKm / ride.distanceKm > 0.4 ? 'Highway' : ride.cityKm / ride.distanceKm > 0.6 ? 'City' : 'Mixed'}
                          </span>
                        </td>
                        <td className="px-4 py-3 text-sm font-mono tabular-nums text-gray-900 dark:text-white">{ride.distanceKm.toFixed(1)} km</td>
                        <td className="px-4 py-3 text-sm text-gray-600 dark:text-gray-400">
                          {Math.floor(ride.durationMs / 60000)}m {Math.floor((ride.durationMs % 60000) / 1000)}s
                        </td>
                        <td className="px-4 py-3 text-sm font-mono tabular-nums text-gray-900 dark:text-white">{ride.avgSpeedKmh.toFixed(1)} km/h</td>
                        <td className="px-4 py-3 text-sm font-mono tabular-nums text-maddy-600 dark:text-maddy-400">{ride.fuelEconomyKmL.toFixed(1)} km/L</td>
                        <td className="px-4 py-3 text-sm">
                          <span className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium ${
                            ride.ecoScore >= 80 ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300' :
                            ride.ecoScore >= 60 ? 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-300' :
                            'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-300'
                          }`}>
                            {ride.ecoScore}/100
                          </span>
                        </td>
                        <td className="px-4 py-3 text-sm">
                          {ride.anomalyCount > 0 ? (
                            <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-xs font-medium bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-300">
                              ⚠️ {ride.anomalyCount}
                            </span>
                          ) : (
                            <span className="text-gray-400 dark:text-gray-500">—</span>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            {hasMore && (
              <div className="p-4 border-t border-gray-200 dark:border-gray-800">
                <button
                  onClick={loadMore}
                  disabled={loadingMore}
                  className="btn-secondary w-full"
                >
                  {loadingMore ? 'Loading...' : 'Load More Rides'}
                </button>
              </div>
            )}
          </div>

          {filteredRides.length > 0 && (
            <div className="card p-4">
              <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-3">Export</h3>
              <div className="flex gap-3">
                <button className="btn-secondary text-sm">Export CSV</button>
                <button className="btn-secondary text-sm">Export GPX</button>
              </div>
            </div>
          )}
        </div>
      </main>
    </div>
  )
}