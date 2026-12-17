# Maddy Bike — Progress Tracker

**Repo**: https://github.com/Maady012/maddy-bike
**Last Updated**: 2026-12-17

---

## ✅ Completed Phases (All Code Written)

| Phase | Component | Files | Status |
|-------|-----------|-------|--------|
| 1 | Protocol & Transport (BLE) | 33 files + 20 tests | ✅ Done |
| 2 | Firebase Sync (Google Sign-In) | 5 files | ✅ Done |
| 3 | UI Rewrite (Maddy Bike) | 4 UI files + theme | ✅ Done |
| 4 | Offline Maps & Navigation | 10+ files | ✅ Done |
| 5 | Advanced Analytics Algorithms | 6 algorithm files | ✅ Done |
| 6 | Automation Engine + Pipeline | 5 files | ✅ Done |
| 7 | Web Dashboard (Next.js) | 7 pages + 10 components | ✅ Done |
| - | CI/CD (GitHub Actions) | 2 workflows + devcontainer | ✅ Done |

**Total**: 112 Kotlin files + 20 TypeScript/React files + configs

---

## ⏳ Remaining: Firebase Setup & First Build

### Required Manual Steps (Browser - ~10 mins)

- [ ] **Create Firebase Project** at console.firebase.google.com
- [ ] **Enable Google Sign-In** (Authentication → Sign-in method → Google)
- [ ] **Create Firestore Database** (test mode)
- [ ] **Add Android App** (package: `dev.tvsopen.maddybike`) → Download `google-services.json`
- [ ] **Add Web App** → Copy config values
- [ ] **Create Service Account** → Download JSON key
- [ ] **Create Vercel Project** → Import `Maady012/maddy-bike` → Get tokens

### Required GitHub Secrets (13 total)

| Secret | Source | Status |
|--------|--------|--------|
| `GOOGLE_SERVICES_JSON` | base64(google-services.json) | ⏳ |
| `NEXT_PUBLIC_FIREBASE_API_KEY` | Web app config | ⏳ |
| `NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN` | Web app config | ⏳ |
| `NEXT_PUBLIC_FIREBASE_PROJECT_ID` | Firebase project | ⏳ |
| `NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET` | Web app config | ⏳ |
| `NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID` | Web app config | ⏳ |
| `NEXT_PUBLIC_FIREBASE_APP_ID` | Web app config | ⏳ |
| `FIREBASE_ADMIN_PROJECT_ID` | Service account | ⏳ |
| `FIREBASE_ADMIN_CLIENT_EMAIL` | Service account | ⏳ |
| `FIREBASE_ADMIN_PRIVATE_KEY` | Service account (with newlines) | ⏳ |
| `VERCEL_TOKEN` | Vercel account settings | ⏳ |
| `VERCEL_ORG_ID` | Vercel project settings | ⏳ |
| `VERCEL_PROJECT_ID` | Vercel project settings | ⏳ |

### Automated Steps (After Secrets Added)

- [ ] Deploy firestore rules: `firebase deploy --only firestore:rules`
- [ ] Push to main → triggers Android + Web CI
- [ ] Verify Android build passes (unit tests + APK artifact)
- [ ] Verify Web build passes + deploys to Vercel
- [ ] Open Codespaces → test Google Sign-In on Android emulator
- [ ] Test BLE connection to Jupiter 125 (MAC: `74:02:E1:5D:6A:65`)
- [ ] Verify ride sync: Android → Firestore → Web real-time

---

## Next Actions

1. **User creates Firebase project & gets credentials** (browser)
2. **User provides base64 google-services.json + web config + service account JSON**
3. **I run `gh secret set` for all 13 secrets**
4. **I deploy firestore rules**
5. **Push to main → watch Codespaces build**
6. **Test end-to-end**

---

## Verification Checklist (End-to-End)

- [ ] BLE connect: Auto-connects to Jupiter 125 (MAC `74:02:E1:5D:6A:65`) on launch
- [ ] Telemetry: Speed, RPM, fuel, battery, temp, odo, DTE populate on Home
- [ ] Handshake: Rider name → mobile data → location → climate frames sent
- [ ] Ride capture: Auto start/stop based on speed > 3 km/h
- [ ] Firebase sync: Ride summary appears on web within 30s of ride end
- [ ] Offline maps: Map renders without network; route calculates via OSRM
- [ ] Navigation mirroring: Turn-by-turn sent to cluster HUD
- [ ] Advanced Analytics: Eco-score, fuel breakdown, range prediction, anomalies, wear
- [ ] Automation: Geo-fence, low fuel, speed, anomaly rules fire < 100ms
- [ ] Data Pipeline: Processes 10Hz telemetry without dropping frames
- [ ] Web: All pages load, real-time updates, charts match Android, export works
- [ ] Google Sign-In (Android): Works, account links if web-first, sign out revokes
- [ ] Google Sign-In (Web): Popup/redirect works, middleware blocks unauthenticated
- [ ] Security Rules: Cross-user access blocked (tested with two accounts)
- [ ] Offline-first: Rides queue locally, sync when online, no data loss