'use client'

import { useEffect, useState } from 'react'
import Navbar from '@/components/Navbar'
import { onAuthStateChange } from '@/lib/firebase/client'
import { User } from 'firebase/auth'
import { subscribeToUserSettings, firestorePaths } from '@/lib/firebase/client'
import { db } from '@/lib/firebase/client'
import { doc, updateDoc } from 'firebase/firestore'
import { signOutUser } from '@/lib/firebase/client'

interface SettingsData {
  fuelPricePerLiter: number
  currency: string
  unitsMetric: boolean
  speedLimitWarningKmh: number
  lowFuelAlertBars: number
  autoStartRide: boolean
  autoEndRide: boolean
  syncEnabled: boolean
  navigationVoiceEnabled: boolean
  hapticsEnabled: boolean
  reduceMotion: boolean
  themeMode: number
}

const DEFAULT_SETTINGS: SettingsData = {
  fuelPricePerLiter: 100,
  currency: 'INR',
  unitsMetric: true,
  speedLimitWarningKmh: 80,
  lowFuelAlertBars: 2,
  autoStartRide: true,
  autoEndRide: true,
  syncEnabled: true,
  navigationVoiceEnabled: true,
  hapticsEnabled: true,
  reduceMotion: false,
  themeMode: 0,
}

export default function SettingsPage() {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(true)
  const [settings, setSettings] = useState<SettingsData>(DEFAULT_SETTINGS)
  const [saving, setSaving] = useState(false)
  const [saved, setSaved] = useState(false)

  useEffect(() => {
    const unsubscribeAuth = onAuthStateChange((user) => {
      setUser(user)
      setLoading(false)
    })
    return () => unsubscribeAuth()
  }, [])

  useEffect(() => {
    if (!user) return

    const unsubscribe = subscribeToUserSettings(user.uid, (settingsData) => {
      if (settingsData) {
        setSettings({ ...DEFAULT_SETTINGS, ...settingsData })
      }
    })

    return () => unsubscribe()
  }, [user])

  const handleChange = (key: keyof SettingsData, value: any) => {
    setSettings(prev => ({ ...prev, [key]: value }))
    setSaved(false)
  }

  const handleSave = async () => {
    if (!user) return
    setSaving(true)
    try {
      const settingsRef = doc(db, firestorePaths.settings(user.uid).path)
      await updateDoc(settingsRef, {
        ...settings,
        lastUpdated: Date.now(),
      })
      setSaved(true)
      setTimeout(() => setSaved(false), 3000)
    } catch (error) {
      console.error('Error saving settings:', error)
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-gray-50 dark:bg-gray-950">
        <Navbar />
        <div className="animate-pulse">Loading settings...</div>
      </div>
    )
  }

  if (!user) return null

  return (
    <div className="min-h-screen bg-gray-50 dark:bg-gray-950">
      <Navbar />
      <main className="lg:pt-8 pb-20 px-4 lg:px-8">
        <div className="max-w-3xl mx-auto space-y-6">
          <div className="flex items-center justify-between">
            <div>
              <h1 className="text-2xl lg:text-3xl font-bold text-gray-900 dark:text-white">Settings</h1>
              <p className="text-gray-500 dark:text-gray-400 mt-1">Customize your Maddy Bike experience</p>
            </div>
            <button
              onClick={handleSave}
              disabled={saving}
              className="btn-primary"
            >
              {saving ? 'Saving...' : saved ? 'Saved!' : 'Save Changes'}
            </button>
          </div>

          {/* Connection Settings */}
          <SettingsSection title="Connection" icon={<ConnectionIcon />}>
            <SettingRow
              label="Auto-start Ride"
              description="Automatically start tracking when speed > 3 km/h"
              type="toggle"
              checked={settings.autoStartRide}
              onChange={(checked) => handleChange('autoStartRide', checked)}
            />
            <SettingRow
              label="Auto-end Ride"
              description="Automatically stop tracking after 3 minutes of inactivity"
              type="toggle"
              checked={settings.autoEndRide}
              onChange={(checked) => handleChange('autoEndRide', checked)}
            />
            <SettingRow
              label="Low Fuel Alert"
              description="Alert when fuel drops below this many bars"
              type="select"
              value={settings.lowFuelAlertBars}
              options={[
                { value: 1, label: '1 bar' },
                { value: 2, label: '2 bars' },
                { value: 3, label: '3 bars' },
              ]}
              onChange={(value) => handleChange('lowFuelAlertBars', value)}
            />
          </SettingsSection>

          {/* Navigation Settings */}
          <SettingsSection title="Navigation" icon={<NavigationIcon />}>
            <SettingRow
              label="Voice Guidance"
              description="Enable turn-by-turn voice instructions"
              type="toggle"
              checked={settings.navigationVoiceEnabled}
              onChange={(checked) => handleChange('navigationVoiceEnabled', checked)}
            />
            <SettingRow
              label="Speed Limit Warning"
              description="Alert when exceeding this speed"
              type="number"
              value={settings.speedLimitWarningKmh}
              min={30}
              max={150}
              step={5}
              unit="km/h"
              onChange={(value) => handleChange('speedLimitWarningKmh', value)}
            />
          </SettingsSection>

          {/* Units & Display */}
          <SettingsSection title="Units & Display" icon={<DisplayIcon />}>
            <SettingRow
              label="Metric Units"
              description="Use km, km/L, °C (vs miles, MPG, °F)"
              type="toggle"
              checked={settings.unitsMetric}
              onChange={(checked) => handleChange('unitsMetric', checked)}
            />
            <SettingRow
              label="Fuel Price"
              description="Price per liter for cost calculations"
              type="number"
              value={settings.fuelPricePerLiter}
              min={0}
              max={500}
              step={1}
              unit={` ${settings.currency}/L`}
              onChange={(value) => handleChange('fuelPricePerLiter', value)}
            />
            <SettingRow
              label="Currency"
              description="Currency for cost display"
              type="select"
              value={settings.currency}
              options={[
                { value: 'INR', label: 'Indian Rupee (₹)' },
                { value: 'USD', label: 'US Dollar ($)' },
                { value: 'EUR', label: 'Euro (€)' },
              ]}
              onChange={(value) => handleChange('currency', value)}
            />
            <SettingRow
              label="Reduce Motion"
              description="Minimize animations for accessibility"
              type="toggle"
              checked={settings.reduceMotion}
              onChange={(checked) => handleChange('reduceMotion', checked)}
            />
            <SettingRow
              label="Theme"
              description="Color theme preference"
              type="select"
              value={settings.themeMode}
              options={[
                { value: 0, label: 'System Default' },
                { value: 1, label: 'Light' },
                { value: 2, label: 'Dark' },
              ]}
              onChange={(value) => handleChange('themeMode', value)}
            />
          </SettingsSection>

          {/* Sync Settings */}
          <SettingsSection title="Data Sync" icon={<SyncIcon />}>
            <SettingRow
              label="Cloud Sync"
              description="Sync rides and settings to Firebase"
              type="toggle"
              checked={settings.syncEnabled}
              onChange={(checked) => handleChange('syncEnabled', checked)}
            />
            <SettingRow
              label="Haptic Feedback"
              description="Vibration feedback for interactions"
              type="toggle"
              checked={settings.hapticsEnabled}
              onChange={(checked) => handleChange('hapticsEnabled', checked)}
            />
          </SettingsSection>

          {/* Advanced */}
          <SettingsSection title="Advanced" icon={<AdvancedIcon />}>
            <div className="space-y-3">
              <button
                onClick={() => {}}
                className="w-full text-left p-4 rounded-lg border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800/50 transition-colors flex items-center justify-between"
              >
                <div>
                  <p className="font-medium text-gray-900 dark:text-white">Export All Data</p>
                  <p className="text-sm text-gray-500 dark:text-gray-400">Download complete ride history as CSV/GPX</p>
                </div>
                <svg className="w-5 h-5 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4" />
                </svg>
              </button>
              <button
                onClick={() => {}}
                className="w-full text-left p-4 rounded-lg border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800/50 transition-colors flex items-center justify-between"
              >
                <div>
                  <p className="font-medium text-gray-900 dark:text-white">Clear Local Cache</p>
                  <p className="text-sm text-gray-500 dark:text-gray-400">Remove cached map tiles and offline data</p>
                </div>
                <svg className="w-5 h-5 text-gray-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v10m4-10v10M10 7v4m10-4v4m1-10v4a1 1 0 01-1 1h-4a1 1 0 01-1-1v-4a1 1 0 011-1h4a1 1 0 011 1z" />
                </svg>
              </button>
              <button
                onClick={async () => { await signOutUser(); window.location.href = '/auth/signin'; }}
                className="w-full text-left p-4 rounded-lg border border-red-200 dark:border-red-800 hover:bg-red-50 dark:hover:bg-red-900/20 transition-colors flex items-center justify-between"
              >
                <div>
                  <p className="font-medium text-red-700 dark:text-red-300">Sign Out</p>
                  <p className="text-sm text-gray-500 dark:text-gray-400">Sign out of your Google account</p>
                </div>
                <svg className="w-5 h-5 text-red-400" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
                </svg>
              </button>
            </div>
          </SettingsSection>

          {/* App Info */}
          <div className="card p-4 text-center text-sm text-gray-500 dark:text-gray-400">
            <p>Maddy Bike v1.0.0</p>
            <p className="mt-1">Built for TVS Jupiter 125 SmartXonnect</p>
            <p className="mt-2">
              <a href="#" className="text-maddy-600 hover:underline">Privacy Policy</a> ·{' '}
              <a href="#" className="text-maddy-600 hover:underline">Terms of Service</a> ·{' '}
              <a href="#" className="text-maddy-600 hover:underline">GitHub</a>
            </p>
          </div>
        </div>
      </main>
    </div>
  )
}

function SettingsSection({ title, icon, children }: { title: string; icon: React.ReactNode; children: React.ReactNode }) {
  return (
    <div className="card">
      <div className="px-4 py-3 border-b border-gray-200 dark:border-gray-800">
        <h2 className="flex items-center gap-2 text-sm font-semibold text-gray-900 dark:text-white">
          <span className="p-1.5 bg-gray-100 dark:bg-gray-800 rounded-lg">{icon}</span>
          {title}
        </h2>
      </div>
      <div className="p-4 space-y-4">{children}</div>
    </div>
  )
}

function SettingRow({
  label,
  description,
  type,
  checked,
  value,
  options,
  onChange,
  min,
  max,
  step,
  unit,
}: {
  label: string
  description: string
  type: 'toggle' | 'select' | 'number'
  checked?: boolean
  value?: number | string
  options?: Array<{ value: number | string; label: string }>
  onChange: (value: any) => void
  min?: number
  max?: number
  step?: number
  unit?: string
}) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 p-3 rounded-lg bg-gray-50 dark:bg-gray-800/50">
      <div className="flex-1 min-w-0">
        <p className="font-medium text-gray-900 dark:text-white">{label}</p>
        <p className="text-sm text-gray-500 dark:text-gray-400">{description}</p>
      </div>
      <div className="flex items-center gap-3">
        {type === 'toggle' && (
          <label className="relative inline-flex items-center cursor-pointer">
            <input
              type="checkbox"
              checked={checked}
              onChange={(e) => onChange(e.target.checked)}
              className="sr-only peer"
            />
            <div className="w-11 h-6 bg-gray-200 peer-focus:outline-none peer-focus:ring-4 peer-focus:ring-maddy-500 rounded-full peer dark:bg-gray-700 peer-checked:after:translate-x-full rtl:peer-checked:after:-translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:start-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all dark:border-gray-600 peer-checked:bg-maddy-600"></div>
          </label>
        )}
        {type === 'select' && options && (
          <select
            value={value}
            onChange={(e) => onChange(e.target.value)}
            className="input-field py-1.5 px-3 text-sm w-auto min-w-[140px]"
          >
            {options.map(opt => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        )}
        {type === 'number' && (
          <div className="flex items-center gap-2">
            <input
              type="number"
              value={value}
              onChange={(e) => onChange(Number(e.target.value))}
              min={min}
              max={max}
              step={step}
              className="input-field py-1.5 px-3 text-sm w-24 text-center font-mono"
            />
            {unit && <span className="text-sm text-gray-500 dark:text-gray-400">{unit}</span>}
          </div>
        )}
      </div>
    </div>
  )
}

function ConnectionIcon() {
  return <svg className="w-5 h-5 text-maddy-600 dark:text-maddy-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" /></svg>
}

function NavigationIcon() {
  return <svg className="w-5 h-5 text-blue-600 dark:text-blue-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" /></svg>
}

function DisplayIcon() {
  return <svg className="w-5 h-5 text-purple-600 dark:text-purple-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" /><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M2.458 12C3.732 7.943 7.523 5 12 5c4.478 0 8.268 2.943 9.542 7-1.274 4.057-5.064 7-9.542 7-4.477 0-8.268-2.943-9.542-7z" /></svg>
}

function SyncIcon() {
  return <svg className="w-5 h-5 text-green-600 dark:text-green-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" /></svg>
}

function AdvancedIcon() {
  return <svg className="w-5 h-5 text-orange-600 dark:text-orange-400" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10.325 4.317c.426-1.756 2.924-1.756 3.35 0a1.724 1.724 0 002.573 1.066c1.543-.94 3.31.826 2.37 2.37a1.724 1.724 0 001.065 2.572c1.756.426 1.756 2.924 0 3.35a1.724 1.724 0 00-1.066 2.573c.94 1.543-.826 3.31-2.37 2.37a1.724 1.724 0 00-2.572 1.065c-.426 1.756-2.924 1.756-3.35 0a1.724 1.724 0 00-2.573-1.066c-1.543.94-3.31-.826-2.37-2.37a1.724 1.724 0 00-1.065-2.572c-1.756-.426-1.756-2.924 0-3.35a1.724 1.724 0 001.066-2.573c-.94-1.543.826-3.31 2.37-2.37.996.608 2.296.07 2.572-1.065z" /></svg>
}