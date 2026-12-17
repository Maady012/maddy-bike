'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { subscribeToUserRides } from '@/lib/firebase/client'
import { RideData } from '@/app/dashboard/page'
import { MapContainer, TileLayer, Marker, Popup, Polyline, CircleMarker } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'
import L from 'leaflet'

// Fix Leaflet marker icons
delete (L.Icon.Default.prototype as any)._getIconUrl
L.Icon.Default.mergeOptions({
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
})

interface RoutePoint {
  lat: number
  lng: number
  label?: string
}

export default function PlannerPage() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [rides, setRides] = useState<RideData[]>([])
  const [mapCenter, setMapCenter] = useState<[number, number]>([12.9716, 77.5946])
  const [zoom, setZoom] = useState(13)
  const [startPoint, setStartPoint] = useState<RoutePoint | null>(null)
  const [endPoint, setEndPoint] = useState<RoutePoint | null>(null)
  const [route, setRoute] = useState<RoutePoint[]>([])
  const [routing, setRouting] = useState(false)
  const [routeInfo, setRouteInfo] = useState<{ distance: number; duration: number; fuelCost: number } | null>(null)
  const [optimizationMode, setOptimizationMode] = useState<'fuel' | 'time' | 'balanced'>('balanced')
  const [reachableRadius, setReachableRadius] = useState<number | null>(null)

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
      // Set start point to last ride's end location
      if (ridesData.length > 0) {
        const lastRide = ridesData[0]
        if (lastRide.endLat && lastRide.endLng) {
          setStartPoint({ lat: lastRide.endLat, lng: lastRide.endLng, label: 'Current Location' })
          setMapCenter([lastRide.endLat, lastRide.endLng])
        }
      }
    })
    return () => unsubscribe()
  }, [user])

  // Calculate reachable radius based on current fuel
  useEffect(() => {
    if (rides.length > 0) {
      const latest = rides[0]
      const fuelL = latest.fuelUsedL || (latest.distanceKm / latest.fuelEconomyKmL)
      const economy = latest.fuelEconomyKmL
      // Assume 5L tank, calculate remaining range
      const remainingFuel = 5 - fuelL
      const radius = Math.max(0, remainingFuel * economy)
      setReachableRadius(radius)
    }
  }, [rides])

  const handleMapClick = (e: React.LeafMouseEvent) => {
    const { lat, lng } = e.latlng
    if (!startPoint) {
      setStartPoint({ lat, lng, label: 'Start' })
    } else if (!endPoint) {
      setEndPoint({ lat, lng, label: 'Destination' })
      calculateRoute()
    } else {
      setStartPoint({ lat, lng, label: 'Start' })
      setEndPoint(null)
      setRoute([])
      setRouteInfo(null)
    }
  }

  const calculateRoute = async () => {
    if (!startPoint || !endPoint) return
    setRouting(true)

    try {
      // Use OSRM for free routing
      const url = `https://router.project-osrm.org/route/v1/driving/${startPoint.lng},${startPoint.lat};${endPoint.lng},${endPoint.lat}?overview=full&geometries=geojson&steps=true`
      const response = await fetch(url)
      const data = await response.json()

      if (data.routes && data.routes.length > 0) {
        const route = data.routes[0]
        const coordinates = route.geometry.coordinates.map((c: number[]) => [c[1], c[0]]) as [number, number][]
        setRoute(coordinates)

        const distanceKm = route.distance / 1000
        const durationMin = route.duration / 60
        const fuelEconomy = rides[0]?.fuelEconomyKmL || 45
        const fuelPrice = 100 // INR per liter
        const fuelCost = (distanceKm / fuelEconomy) * fuelPrice

        setRouteInfo({ distance: distanceKm, duration: durationMin, fuelCost })
      }
    } catch (error) {
      console.error('Routing error:', error)
    } finally {
      setRouting(false)
    }
  }

  const clearRoute = () => {
    setEndPoint(null)
    setRoute([])
    setRouteInfo(null)
  }

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
        <Navbar />
        <div className="animate-pulse">Loading planner...</div>
      </div>
    )
  }

  if (!user) return null

  const latestRide = rides[0]
  const currentFuel = latestRide ? (5 - (latestRide.fuelUsedL || latestRide.distanceKm / latestRide.fuelEconomyKmL)) : 0
  const currentEconomy = latestRide?.fuelEconomyKmL || 45

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-7xl mx-auto space-y-6">
          <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
            <div>
              <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">Route Planner</h1>
              <p className="text-gray-500 dark:text-gray-400 mt-1">Plan efficient routes with multi-objective optimization</p>
            </div>
            <div className="flex items-center gap-3">
              <select
                value={optimizationMode}
                onChange={(e) => setOptimizationMode(e.target.value as typeof optimizationMode)}
                className="input-field py-2 px-3 text-sm"
              >
                <option value="balanced">Balanced</option>
                <option value="fuel">Fuel Efficient</option>
                <option value="time">Fastest</option>
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            {/* Map Panel */}
            <div className="lg:col-span-2 card overflow-hidden">
              <div className="relative h-[600px]">
                <MapContainer
                  center={mapCenter}
                  zoom={zoom}
                  scrollWheelZoom={true}
                  onClick={handleMapClick}
                  onMoveEnd={(e) => {
                    setMapCenter(e.target.getCenter())
                    setZoom(e.target.getZoom())
                  }}
                >
                  <TileLayer
                    attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                    url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
                  />

                  {/* Reachable radius circle */}
                  {reachableRadius && startPoint && (
                    <CircleMarker
                      center={[startPoint.lat, startPoint.lng]}
                      radius={reachableRadius * 1000} // meters
                      pathOptions={{
                        color: '#14b8a6',
                        fillColor: '#14b8a6',
                        fillOpacity: 0.1,
                        weight: 2,
                        dashArray: '5, 5',
                      }}
                    />
                  )}

                  {/* Route */}
                  {route.length > 0 && (
                    <Polyline
                      positions={route}
                      pathOptions={{ color: '#14b8a6', weight: 5, opacity: 0.8 }}
                    />
                  )}

                  {/* Start marker */}
                  {startPoint && (
                    <Marker position={[startPoint.lat, startPoint.lng]}>
                      <Popup>{startPoint.label}</Popup>
                    </Marker>
                  )}

                  {/* End marker */}
                  {endPoint && (
                    <Marker position={[endPoint.lat, endPoint.lng]}>
                      <Popup>{endPoint.label}</Popup>
                    </Marker>
                  )}

                  {/* Last ride trace */}
                  {rides.length > 0 && rides[0].startLat && rides[0].startLng && rides[0].endLat && rides[0].endLng && (
                    <Polyline
                      positions={[
                        [rides[0].startLat, rides[0].startLng],
                        [rides[0].endLat, rides[0].endLng],
                      ]}
                      pathOptions={{ color: '#9ca3af', weight: 3, opacity: 0.5, dashArray: '5, 5' }}
                    />
                  )}
                </MapContainer>

                {/* Map instructions overlay */}
                <div className="absolute bottom-4 left-4 right-4 md:left-4 md:right-auto md:w-72">
                  <div className="card p-3 text-xs text-gray-600 dark:text-gray-400">
                    <p className="font-medium mb-1">Instructions:</p>
                    <ul className="space-y-1 list-disc list-inside">
                      <li>Click to set start point</li>
                      <li>Click again for destination</li>
                      <li>Route calculates automatically</li>
                      <li>Green circle = reachable range</li>
                    </ul>
                  </div>
                </div>
              </div>
            </div>

            {/* Control Panel */}
            <div className="space-y-4">
              {/* Current Status */}
              <div className="card p-4">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-3">Current Status</h3>
                <div className="space-y-3">
                  <div className="flex justify-between text-sm">
                    <span className="text-gray-600 dark:text-gray-400">Fuel Remaining</span>
                    <span className="font-mono font-semibold text-amber-600 dark:text-amber-400">{currentFuel.toFixed(1)} L</span>
                  </div>
                  <div className="flex justify-between text-sm">
                    <span className="text-gray-600 dark:text-gray-400">Current Economy</span>
                    <span className="font-mono font-semibold text-maddy-600 dark:text-maddy-400">{currentEconomy.toFixed(1)} km/L</span>
                  </div>
                  <div className="flex justify-between text-sm">
                    <span className="text-gray-600 dark:text-gray-400">Est. Range</span>
                    <span className="font-mono font-semibold text-green-600 dark:text-green-400">{reachableRadius?.toFixed(0) || '—'} km</span>
                  </div>
                  <div className="h-2 bg-gray-100 dark:bg-gray-800 rounded-full overflow-hidden">
                    <div
                      className="h-full bg-maddy-500 rounded-full transition-all duration-1000"
                      style={{ width: `${Math.min((currentFuel / 5) * 100, 100)}%` }}
                    />
                  </div>
                </div>
              </div>

              {/* Route Info */}
              {routeInfo && (
                <div className="card p-4">
                  <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-3">Route Summary</h3>
                  <div className="space-y-3">
                    <RouteInfoRow label="Distance" value={`${routeInfo.distance.toFixed(1)} km`} icon={<DistanceIcon />} color="maddy" />
                    <RouteInfoRow label="Duration" value={`${Math.round(routeInfo.duration)} min`} icon={<TimeIcon />} color="blue" />
                    <RouteInfoRow label="Fuel Cost" value={`₹${routeInfo.fuelCost.toFixed(0)}`} icon={<CostIcon />} color="amber" />
                    <RouteInfoRow label="Fuel Needed" value={`${(routeInfo.distance / currentEconomy).toFixed(2)} L`} icon={<FuelIcon />} color="orange" />
                  </div>

                  {(routeInfo.distance / currentEconomy) > currentFuel && (
                    <div className="mt-3 p-3 bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-800 rounded-lg">
                      <p className="text-sm text-red-700 dark:text-red-300">
                        ⚠️ Insufficient fuel for this route. Refuel before departure.
                      </p>
                    </div>
                  )}

                  <div className="mt-4 flex gap-2">
                    <button onClick={clearRoute} className="btn-secondary text-sm flex-1">Clear Route</button>
                    <button className="btn-primary text-sm flex-1">Send to Bike</button>
                  </div>
                </div>
              )}

              {!routeInfo && !endPoint && startPoint && (
                <div className="card p-4 text-center">
                  <p className="text-gray-500 dark:text-gray-400 mb-3">Click on map to set destination</p>
                  <button onClick={() => setStartPoint(null)} className="btn-secondary text-sm">Change Start Point</button>
                </div>
              )}

              {!startPoint && (
                <div className="card p-4 text-center">
                  <p className="text-gray-500 dark:text-gray-400 mb-3">Click on map to set start point</p>
                </div>
              )}

              {/* Quick Actions */}
              <div className="card p-4">
                <h3 className="text-sm font-semibold text-gray-900 dark:text-white mb-3">Quick Actions</h3>
                <div className="space-y-2">
                  <QuickActionButton
                    label="Home → Work"
                    description="Calculate commute route"
                    onClick={() => {}}
                  />
                  <QuickActionButton
                    label="Find Petrol Pump"
                    description="Nearest fuel stations"
                    onClick={() => {}}
                  />
                  <QuickActionButton
                    label="Round Trip"
                    description="Plan return journey"
                    onClick={() => {}}
                    disabled={!endPoint}
                  />
                  <QuickActionButton
                    label="Export GPX"
                    description="Save route for navigation"
                    onClick={() => {}}
                    disabled={!routeInfo}
                  />
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>
    </div>
  )
}

function RouteInfoRow({ label, value, icon, color }: { label: string; value: string; icon: React.ReactNode; color: string }) {
  const colorMap: Record<string, string> = {
    maddy: 'bg-maddy-100 dark:bg-maddy-900/30 text-maddy-700 dark:text-maddy-300',
    blue: 'bg-blue-100 dark:bg-blue-900/30 text-blue-700 dark:text-blue-300',
    amber: 'bg-amber-100 dark:bg-amber-900/30 text-amber-700 dark:text-amber-300',
    orange: 'bg-orange-100 dark:bg-orange-900/30 text-orange-700 dark:text-orange-300',
    green: 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-300',
  }

  return (
    <div className="flex items-center gap-3">
      <div className={`p-2 rounded-lg ${colorMap[color]}`}>{icon}</div>
      <div className="flex-1">
        <p className="text-xs text-gray-500 dark:text-gray-400">{label}</p>
        <p className="font-mono font-semibold text-gray-900 dark:text-white">{value}</p>
      </div>
    </div>
  )
}

function QuickActionButton({ label, description, onClick, disabled }: { label: string; description: string; onClick: () => void; disabled?: boolean }) {
  return (
    <button
      onClick={onClick}
      disabled={disabled}
      className={`w-full text-left p-3 rounded-lg border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800/50 transition-colors flex items-center gap-3 ${disabled ? 'opacity-50 cursor-not-allowed' : ''}`}
    >
      <div className="p-2 bg-gray-100 dark:bg-gray-800 rounded-lg">
        <svg className="w-5 h-5 text-gray-600 dark:text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
          <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
        </svg>
      </div>
      <div>
        <p className="font-medium text-gray-900 dark:text-white text-sm">{label}</p>
        <p className="text-xs text-gray-500 dark:text-gray-400">{description}</p>
      </div>
    </button>
  )
}

function DistanceIcon() {
  return <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 18.657A8 8 0 016.343 7.343S7 9 9 10c0-2 .5-5 2.986-7C14 5 16.09 5.777 17.656 7.343A7.975 7.975 0 0120 13a7.975 7.975 0 01-2.343 5.657z" /></svg>
}

function TimeIcon() {
  return <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
}

function CostIcon() {
  return <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
}

function FuelIcon() {
  return <svg className="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M3.055 11H5a2 2 0 012 2v1a2 2 0 002 2 2 2 0 012 2v2.945M8 3.935V5.5A2.5 2.5 0 0010.5 8h.5a2 2 0 012 2 2 2 0 104 0 2 2 0 012-2h1.064M15 20.488V18a2 2 0 012-2h3.064M21 12a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>
}