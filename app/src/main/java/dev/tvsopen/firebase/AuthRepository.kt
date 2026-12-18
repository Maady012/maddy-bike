package dev.tvsopen.firebase

import android.app.Activity
import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthRepository private constructor(private val context: Context) {

    private val firebaseManager = FirebaseManager.getInstance(context)
    private val auth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Expose auth state as StateFlow
    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser = _currentUser.asStateFlow()

    private val _isSignedIn = MutableStateFlow(auth.currentUser != null)
    val isSignedIn = _isSignedIn.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            _currentUser.value = user
            _isSignedIn.value = user != null
        }
    }

    companion object {
        private const val RC_SIGN_IN = 9001

        @Volatile private var INSTANCE: AuthRepository? = null
        fun getInstance(context: Context): AuthRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthRepository(context.applicationContext).also { INSTANCE = it }
            }
        fun init(application: android.app.Application) = getInstance(application)
    }

    /** Starts Google Sign-In flow. Call from Activity/Fragment with startActivityForResult. */
    fun getSignInIntent() = firebaseManager.getSignInIntent()

    /** Handles the Google Sign-In result from onActivityResult. */
    fun handleSignInResult(requestCode: Int, resultCode: Int, data: android.content.Intent?): Boolean {
        if (requestCode != RC_SIGN_IN) return false
        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        return firebaseManager.handleSignInResult(task)
    }

    /** Signs out the current user from both Firebase and Google. */
    fun signOut() {
        firebaseManager.signOut()
    }

    /** Links the current user with Google credentials (for account linking). */
    fun linkWithGoogle(account: GoogleSignInAccount): com.google.android.gms.tasks.Task<com.google.firebase.auth.AuthResult> {
        return firebaseManager.linkWithGoogle(account)
    }

    /** Gets the current Firebase user. */
    fun getCurrentUser(): FirebaseUser? = auth.currentUser

    /** Gets the current user's UID. */
    fun getCurrentUid(): String? = firebaseManager.getCurrentUid()

    /** Checks if user is currently signed in. */
    fun isUserSignedIn(): Boolean = auth.currentUser != null
}