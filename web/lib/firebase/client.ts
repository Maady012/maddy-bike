import { initializeApp, getApps, FirebaseApp } from 'firebase/app'
import { getAuth, Auth, GoogleAuthProvider, signInWithPopup, signInWithRedirect, getRedirectResult, signOut, onAuthStateChanged, User } from 'firebase/auth'
import { getFirestore, Firestore, collection, query, orderBy, limit, onSnapshot, DocumentData, QuerySnapshot } from 'firebase/firestore'

const firebaseConfig = {
  apiKey: process.env.NEXT_PUBLIC_FIREBASE_API_KEY,
  authDomain: process.env.NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN,
  projectId: process.env.NEXT_PUBLIC_FIREBASE_PROJECT_ID,
  storageBucket: process.env.NEXT_PUBLIC_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: process.env.NEXT_PUBLIC_FIREBASE_MESSAGING_SENDER_ID,
  appId: process.env.NEXT_PUBLIC_FIREBASE_APP_ID,
}

// Initialize Firebase
let app: FirebaseApp
if (!getApps().length) {
  app = initializeApp(firebaseConfig)
} else {
  app = getApps()[0]
}

export const auth = getAuth(app)
export const db = getFirestore(app)
export const googleProvider = new GoogleAuthProvider()

// Configure Google provider
googleProvider.setCustomParameters({
  prompt: 'select_account',
})

/** Sign in with Google popup (desktop). */
export async function signInWithGooglePopup(): Promise<User> {
  const result = await signInWithPopup(auth, googleProvider)
  return result.user
}

/** Sign in with Google redirect (mobile). */
export async function signInWithGoogleRedirect(): Promise<void> {
  await signInWithRedirect(auth, googleProvider)
}

/** Get redirect result after redirect flow. */
export async function getGoogleRedirectResult(): Promise<User | null> {
  const result = await getRedirectResult(auth)
  return result?.user ?? null
}

/** Sign out. */
export async function signOutUser(): Promise<void> {
  await signOut(auth)
}

/** Subscribe to auth state changes. */
export function onAuthStateChange(callback: (user: User | null) => void): () => void {
  return onAuthStateChanged(auth, callback)
}

/** Firestore path helpers (mirrors Android FirestorePaths). */
export const firestorePaths = {
  users: () => collection(db, 'users'),
  user: (uid: string) => collection(db, 'users', uid),
  rides: (uid: string) => collection(db, 'users', uid, 'rides'),
  ride: (uid: string, rideId: string) => collection(db, 'users', uid, 'rides', rideId),
  settings: (uid: string) => collection(db, 'users', uid, 'settings'),
  publicConfig: () => collection(db, 'public'),
}

/** Query rides for a user (latest first). */
export function queryUserRides(uid: string, count = 50) {
  return query(
    firestorePaths.rides(uid),
    orderBy('startMs', 'desc'),
    limit(count)
  )
}

/** Real-time listener for user rides. */
export function subscribeToUserRides(uid: string, callback: (rides: DocumentData[]) => void, count = 50): () => void {
  const q = queryUserRides(uid, count)
  return onSnapshot(q, (snapshot: QuerySnapshot) => {
    const rides = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }))
    callback(rides)
  })
}

/** Real-time listener for user settings. */
export function subscribeToUserSettings(uid: string, callback: (settings: DocumentData | null) => void): () => void {
  return onSnapshot(firestorePaths.settings(uid), (snapshot) => {
    if (snapshot.empty) {
      callback(null)
    } else {
      callback(snapshot.docs[0].data())
    }
  })
}