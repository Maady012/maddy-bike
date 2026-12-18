package dev.tvsopen.firebase

import android.app.Application
import android.content.Context
import dev.tvsopen.R
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FirebaseManager private constructor(private val context: Context) {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Google Sign-In client
    private val googleSignInClient: GoogleSignInClient by lazy {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        GoogleSignIn.getClient(context, gso)
    }

    // Auth state exposed as StateFlow for UI observation
    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser = _currentUser.asStateFlow()

    private val _isSignedIn = MutableStateFlow(false)
    val isSignedIn = _isSignedIn.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            _currentUser.value = user
            _isSignedIn.value = user != null
        }
        // Apply Firestore settings for offline persistence
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
    }

    companion object {
        @Volatile private var INSTANCE: FirebaseManager? = null
        fun getInstance(context: Context): FirebaseManager =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: FirebaseManager(context.applicationContext).also { INSTANCE = it }
            }
        fun init(application: Application) = getInstance(application)
    }

    /** Returns the Google Sign-In intent to start the OAuth flow. */
    fun getSignInIntent(): android.content.Intent = googleSignInClient.signInIntent

    /** Handles the result from Google Sign-In activity. */
    fun handleSignInResult(task: Task<GoogleSignInAccount>): Boolean {
        return try {
            val account = task.getResult(ApiException::class.java)
            account?.idToken?.let { idToken ->
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { _currentUser.value = it.user }
                    .addOnFailureListener { e -> throw e }
            }
            true
        } catch (e: ApiException) {
            false
        }
    }

    /** Signs out from both Firebase and Google Sign-In. */
    fun signOut() {
        auth.signOut()
        googleSignInClient.signOut()
    }

    /** Links the current anonymous user (if any) with Google credentials. */
    fun linkWithGoogle(account: GoogleSignInAccount): com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult> {
        val credential = GoogleAuthProvider.getCredential(account.idToken, null)
        return auth.currentUser!!.linkWithCredential(credential)
    }

    /** Gets the Firestore instance for direct access. */
    fun getFirestore(): FirebaseFirestore = firestore

    /** Gets the current user's UID, or null if not signed in. */
    fun getCurrentUid(): String? = auth.currentUser?.uid

    /** Shuts down the manager (for testing). */
    fun shutdown() {
        scope.coroutineContext.cancel()
    }
}