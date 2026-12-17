# Maddy Bike

Personal ride analytics for TVS Jupiter 125 SmartXonnect — Android app + Web dashboard.

## Architecture

```
Android (Kotlin + Compose)          Web (React + Next.js)
├── protocol/        ← REUSED BLE      ├── app/              ← Pages
├── transport/       ← REUSED BLE      ├── components/       ← Charts, Maps, UI
├── session/         ← REUSED state    ├── lib/firebase/     ← Auth, Firestore
├── analytics/       ← REUSED + NEW    └── middleware.ts     ← Auth guard
├── nav/             ← REUSED maps     └── vercel.json
├── log/             ← REUSED logging
├── firebase/        ← NEW sync
├── algorithms/      ← NEW (EMA, HMM, Kalman, Isolation Forest, CUSUM)
├── pipeline/        ← NEW stream processing
├── automation/      ← NEW rule engine
└── ui/              ← NEW animated Compose
```

## Features

- **BLE Protocol**: Full TVS SmartXonnect reverse-engineered protocol (20-byte frames, big-endian, checksum)
- **Google Sign-In**: Mandatory auth (no anonymous), Firebase Auth + Firestore
- **Real-time Dashboard**: Animated hero tiles, eco-score gauge (0-100), range predictions
- **Advanced Algorithms**:
  - Fuel Economy: EMA (α=0.3) + HMM city/highway/idle segmentation
  - Range: Kalman filter on fuel level + consumption
  - Eco-score: Smoothness (30%) + Speed efficiency (25%) + Idle (20%) + Gear (15%) + Warmup (10%)
  - Anomalies: Isolation Forest + CUSUM on fuel consumption
  - Wear: Engine hours (RPM×time), Brakes (decel events), Tires (distance+lean)
- **Automation**: Geo-fence, low fuel, speed limit, anomaly rules → notifications
- **Free Maps**: OSM tiles + OSRM routing, reachable radius from fuel
- **Web Dashboard**: Real-time Firestore sync, 7 protected pages, Recharts + Leaflet
- **CI/CD**: GitHub Codespaces only (no local builds)

## Implementation Status

| Phase | Component | Status | Notes |
|-------|-----------|--------|-------|
| 1 | Protocol & Transport (BLE) | ✅ Complete | 13 protocol files, 20 transport files, 20+ unit tests |
| 2 | Firebase Sync (Google Sign-In) | ✅ Complete | FirebaseManager, AuthRepository, RideSync, SettingsSync, FirestorePaths |
| 3 | UI Rewrite (Maddy Bike) | ✅ Complete | HomeScreen, RideHistoryScreen, HeroTile, Theme (M3 dynamic colors) |
| 4 | Offline Maps & Navigation | ✅ Complete | OSM tiles, OSRM routing, GPX recording, cluster HUD mirroring |
| 5 | Advanced Analytics Algorithms | ✅ Complete | 6 algorithms: FuelEconomyModel, RideSegmenter, RangePredictor, PerformanceScorer, AnomalyDetector, RouteOptimizer |
| 6 | Automation Engine + Pipeline | ✅ Complete | RuleEngine, Rule/Actions, TelemetryPipeline, Processor interface |
| 7 | Web Dashboard (Next.js) | ✅ Complete | 7 pages, 10 components, Firebase client, middleware auth guard |
| - | CI/CD (GitHub Actions) | ✅ Complete | Android + Web workflows, Codespaces config |
| - | Firebase Setup | ⏳ Pending | Needs Firebase project, secrets, rules deploy |
| - | First Build & Test | ⏳ Pending | Push to main triggers Codespaces CI |

## Project Structure

```
maddy-bike/
├── app/                          # Android app
│   ├── src/main/java/dev/tvsopen/
│   │   ├── protocol/             # BLE frames, drivers, codecs (13 files)
│   │   ├── transport/            # BLE GATT, services, scanning (20 files)
│   │   ├── session/              # Ride state, preferences, logging
│   │   ├── analytics/            # Trackers, calculators, cloud sync
│   │   │   ├── algorithms/       # FuelEconomyModel, RideSegmenter, RangePredictor, PerformanceScorer, AnomalyDetector, RouteOptimizer
│   │   │   └── pipeline/         # TelemetryPipeline, Processor
│   │   ├── nav/                  # Navigation, OSRM, cluster HUD
│   │   ├── log/                  # Ring buffer, rotating files
│   │   ├── firebase/             # Auth, Firestore sync (5 files)
│   │   ├── automation/           # RuleEngine, Rules, Actions
│   │   ├── ui/                   # Compose screens, components, theme
│   │   └── prefs/                # RidePrefs
│   └── src/test/                 # Protocol tests (20+ test files)
├── web/                          # Next.js dashboard
│   ├── app/                      # Pages (dashboard, history, details, analytics, wear, planner, settings, auth)
│   ├── components/               # Reusable UI (Navbar, charts, gauges)
│   ├── lib/firebase/             # Client SDK, auth, queries
│   └── middleware.ts             # Auth protection
├── .github/workflows/            # CI/CD (android.yml, web.yml)
├── .devcontainer/                # Codespaces config
├── firestore.rules               # Security rules
└── gradle/libs.versions.toml     # Pinned dependencies
```

## Key Classes

| Component | File | Purpose |
|-----------|------|---------|
| BLE Protocol | `protocol/NtorqDriver.kt` | Jupiter 125 shares Ntorq protocol |
| Frame Decoding | `protocol/FrameCodec.kt` | 20-byte frames, checksum, big-endian |
| Handshake | `protocol/Handshake.kt` | Rider name → mobile data → location → climate |
| Ride Tracking | `analytics/RideTrackerManager.kt` | Auto start/stop, segment detection |
| Fuel Jumps | `analytics/FuelJumpDetector.kt` | Refill detection, tank calibration |
| Eco Score | `algorithms/PerformanceScorer.kt` | 0-100 weighted scoring |
| Range | `algorithms/RangePredictor.kt` | Kalman filter, multi-scenario |
| Anomalies | `algorithms/AnomalyDetector.kt` | Isolation Forest + CUSUM |
| Segmentation | `algorithms/RideSegmenter.kt` | HMM city/highway/idle |
| Pipeline | `pipeline/TelemetryPipeline.kt` | Orchestrates all processors |
| Automation | `automation/RuleEngine.kt` | Trigger → Condition → Action |
| Firebase | `firebase/FirebaseManager.kt` | Google Sign-In + AuthState |
| Sync | `firebase/RideSync.kt` | Push rides to `users/{uid}/rides/` |
| Web Auth | `web/middleware.ts` | Protects all routes |
| Web Charts | `web/components/*.tsx` | Recharts + Canvas gauges |

## Quick Start (GitHub Codespaces)

1. **Fork/Clone** this repo
2. **Open in Codespaces**: `Code → Codespaces → Create codespace on main`
3. **Wait for postCreateCommand** (installs Firebase CLI, Vercel CLI, accepts SDK licenses, caches Gradle)
4. **Configure Secrets** (GitHub repo Settings → Secrets → Actions):
   - `GOOGLE_SERVICES_JSON` — base64 encoded `google-services.json` from Firebase Console
   - `NEXT_PUBLIC_FIREBASE_API_KEY`, `NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN`, `NEXT_PUBLIC_FIREBASE_PROJECT_ID`, `NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET`, `NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID`, `NEXT_PUBLIC_FIREBASE_APP_ID`
   - `FIREBASE_ADMIN_PROJECT_ID`, `FIREBASE_ADMIN_CLIENT_EMAIL`, `FIREBASE_ADMIN_PRIVATE_KEY` (from Service Account)
   - `VERCEL_TOKEN`, `VERCEL_ORG_ID`, `VERCEL_PROJECT_ID`
5. **Push to main** → triggers both workflows

## Firebase Setup

1. Create Firebase project → Enable **Google Sign-In** (Authentication → Sign-in method)
2. Create **Firestore** database → Rules: use `firestore.rules` from repo root
3. **Android app**: Package `dev.tvsopen.maddybike` → Download `google-services.json` → base64 encode → add as `GOOGLE_SERVICES_JSON` secret
4. **Web app**: Add Firebase config to Vercel env vars (same as GitHub secrets for web)
5. **Service Account**: Project Settings → Service Accounts → Generate private key → add as `FIREBASE_ADMIN_PRIVATE_KEY` secret (with newlines)

## Local Development (if needed)

```bash
# Android
./gradlew :app:assembleDebug --no-daemon --max-workers=2 --no-parallel
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2 --no-parallel

# Web
cd web && npm install && npm run dev
```

## Testing

```bash
# Unit tests (protocol layer)
./gradlew :app:testDebugUnitTest

# Instrumented tests (needs emulator)
./gradlew :app:connectedDebugAndroidTest

# Web lint + build
cd web && npm run lint && npm run build
```

## Deployment

- **Android**: Debug APK from GitHub Actions artifacts
- **Web**: Auto-deploys to Vercel on push to main
- **Firestore Rules**: Deploy via `firebase deploy --only firestore:rules`

## License

Personal use only. No warranty.

## Quick Start (GitHub Codespaces)

1. **Fork/Clone** this repo
2. **Open in Codespaces**: `Code → Codespaces → Create codespace on main`
3. **Wait for postCreateCommand** (installs Firebase CLI, Vercel CLI, accepts SDK licenses, caches Gradle)
4. **Configure Secrets** (GitHub repo Settings → Secrets → Actions):
   - `GOOGLE_SERVICES_JSON` — base64 encoded `google-services.json` from Firebase Console
   - `NEXT_PUBLIC_FIREBASE_API_KEY`, `NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN`, `NEXT_PUBLIC_FIREBASE_PROJECT_ID`, `NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET`, `NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID`, `NEXT_PUBLIC_FIREBASE_APP_ID`
   - `FIREBASE_ADMIN_PROJECT_ID`, `FIREBASE_ADMIN_CLIENT_EMAIL`, `FIREBASE_ADMIN_PRIVATE_KEY` (from Service Account)
   - `VERCEL_TOKEN`, `VERCEL_ORG_ID`, `VERCEL_PROJECT_ID`
5. **Push to main** → triggers both workflows

## Firebase Setup

1. Create Firebase project → Enable **Google Sign-In** (Authentication → Sign-in method)
2. Create **Firestore** database → Rules: use `firestore.rules` from repo root
3. **Android app**: Package `dev.tvsopen.maddybike` → Download `google-services.json` → base64 encode → add as `GOOGLE_SERVICES_JSON` secret
4. **Web app**: Add Firebase config to Vercel env vars (same as GitHub secrets for web)
5. **Service Account**: Project Settings → Service Accounts → Generate private key → add as `FIREBASE_ADMIN_PRIVATE_KEY` secret (with newlines)

## Local Development (if needed)

```bash
# Android
./gradlew :app:assembleDebug --no-daemon --max-workers=2 --no-parallel
./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2 --no-parallel

# Web
cd web && npm install && npm run dev
```

## Project Structure

```
maddy-bike/
├── app/                          # Android app
│   ├── src/main/java/dev/tvsopen/
│   │   ├── protocol/             # BLE frames, drivers, codecs
│   │   ├── transport/            # BLE GATT, services, scanning
│   │   ├── session/              # Ride state, preferences, logging
│   │   ├── analytics/            # Trackers, calculators, cloud sync
│   │   │   ├── algorithms/       # FuelEconomyModel, RideSegmenter, RangePredictor, PerformanceScorer, AnomalyDetector, RouteOptimizer
│   │   │   └── pipeline/         # TelemetryPipeline, Processor
│   │   ├── nav/                  # Navigation, OSRM, cluster HUD
│   │   ├── log/                  # Ring buffer, rotating files
│   │   ├── firebase/             # Auth, Firestore sync
│   │   ├── automation/           # RuleEngine, Rules, Actions
│   │   ├── ui/                   # Compose screens, components, theme
│   │   └── prefs/                # RidePrefs
│   └── src/test/                 # Protocol tests (20+ test files)
├── web/                          # Next.js dashboard
│   ├── app/                      # Pages (dashboard, history, details, analytics, wear, planner, settings, auth)
│   ├── components/               # Reusable UI (Navbar, charts, gauges)
│   ├── lib/firebase/             # Client SDK, auth, queries
│   └── middleware.ts             # Auth protection
├── .github/workflows/            # CI/CD
├── .devcontainer/                # Codespaces config
├── firestore.rules               # Security rules
└── gradle/libs.versions.toml     # Pinned dependencies
```

## Key Classes

| Component | File | Purpose |
|-----------|------|---------|
| BLE Protocol | `protocol/NtorqDriver.kt` | Jupiter 125 shares Ntorq protocol |
| Frame Decoding | `protocol/FrameCodec.kt` | 20-byte frames, checksum, big-endian |
| Handshake | `protocol/Handshake.kt` | Rider name → mobile data → location → climate |
| Ride Tracking | `analytics/RideTrackerManager.kt` | Auto start/stop, segment detection |
| Fuel Jumps | `analytics/FuelJumpDetector.kt` | Refill detection, tank calibration |
| Eco Score | `algorithms/PerformanceScorer.kt` | 0-100 weighted scoring |
| Range | `algorithms/RangePredictor.kt` | Kalman filter, multi-scenario |
| Anomalies | `algorithms/AnomalyDetector.kt` | Isolation Forest + CUSUM |
| Segmentation | `algorithms/RideSegmenter.kt` | HMM city/highway/idle |
| Pipeline | `pipeline/TelemetryPipeline.kt` | Orchestrates all processors |
| Automation | `automation/RuleEngine.kt` | Trigger → Condition → Action |
| Firebase | `firebase/FirebaseManager.kt` | Google Sign-In + AuthState |
| Sync | `firebase/RideSync.kt` | Push rides to `users/{uid}/rides/` |
| Web Auth | `web/middleware.ts` | Protects all routes |
| Web Charts | `web/components/*.tsx` | Recharts + Canvas gauges |

## Testing

```bash
# Unit tests (protocol layer)
./gradlew :app:testDebugUnitTest

# Instrumented tests (needs emulator)
./gradlew :app:connectedDebugAndroidTest

# Web lint + build
cd web && npm run lint && npm run build
```

## Deployment

- **Android**: Debug APK from GitHub Actions artifacts
- **Web**: Auto-deploys to Vercel on push to main
- **Firestore Rules**: Deploy via `firebase deploy --only firestore:rules`

## License

Personal use only. No warranty.