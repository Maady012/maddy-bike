package dev.tvsopen.firebase

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Type-safe Firestore path builders.
 * All user data is scoped under users/{uid}/... for security rules enforcement.
 */
object FirestorePaths {

    private const val USERS = "users"
    private const val RIDES = "rides"
    private const val SETTINGS = "settings"
    private const val PUBLIC = "public"

    /** Root users collection. */
    fun users(): CollectionReference = FirebaseFirestore.getInstance().collection(USERS)

    /** Specific user document. */
    fun user(uid: String): DocumentReference = users().document(uid)

    /** User's rides subcollection. */
    fun rides(uid: String): CollectionReference = user(uid).collection(RIDES)

    /** Specific ride document. */
    fun ride(uid: String, rideId: String): DocumentReference = rides(uid).document(rideId)

    /** User's settings document. */
    fun settings(uid: String): DocumentReference = user(uid).collection(SETTINGS).document("settings")

    /** Public config collection (app version, etc.). */
    fun publicConfig(): CollectionReference = FirebaseFirestore.getInstance().collection(PUBLIC)

    /** Public config document. */
    fun publicConfig(key: String): DocumentReference = publicConfig().document(key)

    /** Build a ride document ID from timestamp (descending sort friendly). */
    fun rideId(startMs: Long): String = "${Long.MAX_VALUE - startMs}_${startMs}"
}