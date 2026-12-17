export interface RideData {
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
  avgSpeedKmh?: number
  maxSpeedKmh?: number
  avgRpm?: number
}

export interface SettingsData {
  fuelPricePerLiter: number
  currency: string
  unitsMetric: boolean
}