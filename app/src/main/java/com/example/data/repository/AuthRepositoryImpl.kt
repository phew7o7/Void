package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.domain.model.AuthState
import com.example.domain.model.GuestAccountUtil
import com.example.domain.model.PublicProfile
import com.example.domain.model.User
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AuthRepositoryImpl(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : AuthRepository {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()
    private val guestProfileMutex = Mutex()

    companion object {
        private const val TAG = "AuthRepositoryImpl"
        private const val DEFAULT_WEB_CLIENT_ID = "993130716214-rugvpfocdlv2bsslqop77m9eubr9asj5.apps.googleusercontent.com"
        private const val USERS_COLLECTION = "users"
        private const val PUBLIC_PROFILES_COLLECTION = "publicProfiles"

        // No single Firestore call is allowed to block the UI forever. If the backend can't be
        // reached within this window, we fall back to whatever the local cache knows instead of
        // spinning indefinitely.
        private const val FIRESTORE_TIMEOUT_MS = 10_000L
    }

    private fun syncPublicProfileIfNeeded(user: User) {
        scope.launch {
            try {
                val publicDocRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(user.uid)
                val publicSnap = publicDocRef.get().await()
                if (!publicSnap.exists() || publicSnap.getString("displayName") != user.displayName) {
                    val publicProfile = PublicProfile(
                        uid = user.uid,
                        displayName = user.displayName,
                        displayNameLowercase = user.displayName.lowercase(Locale.ROOT),
                        followersCount = publicSnap.getLong("followersCount") ?: 0L,
                        followingCount = publicSnap.getLong("followingCount") ?: 0L
                    )
                    publicDocRef.set(publicProfile.toMap(), SetOptions.merge()).await()
                    Log.d(TAG, "Synchronized public profile for ${user.uid}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync public profile for ${user.uid}: ${e.message}")
            }
        }
    }

    init {
        // Single source of truth for reacting to auth changes (sign-in, sign-out, cold start
        // with a persisted session). signInWithGoogle() does NOT also call checkUserProfile()
        // itself anymore, so there is only ever one profile check in flight per auth change.
        firebaseAuth.addAuthStateListener { auth ->
            val currentUser = auth.currentUser
            if (currentUser == null) {
                _authState.value = AuthState.Unauthenticated
            } else if (currentUser.isAnonymous) {
                scope.launch {
                    try {
                        val guestUser = ensureGuestProfile(currentUser.uid)
                        _authState.value = AuthState.Authenticated(guestUser)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to load/ensure guest profile", e)
                        _authState.value = AuthState.Unauthenticated
                    }
                }
            } else {
                scope.launch {
                    checkUserProfile(currentUser.uid, currentUser.email ?: "")
                }
            }
        }
    }

    override suspend fun checkUserProfile(uid: String, email: String) {
        val docRef = firestore.collection(USERS_COLLECTION).document(uid)

        // Try the local cache first: it's instant and needs no network at all. This is what
        // lets a returning user land on their existing profile even with a flaky connection.
        val cachedUser = try {
            val cached = docRef.get(Source.CACHE).await()
            if (cached.exists() && cached.data != null) User.fromMap(cached.data!!) else null
        } catch (e: Exception) {
            null
        }

        if (cachedUser != null) {
            _authState.value = AuthState.Authenticated(cachedUser)
            syncPublicProfileIfNeeded(cachedUser)
            return
        }

        // Nothing cached locally — this is a genuinely new sign-in on this device, so we do
        // need to ask the server. Bounded by a timeout so a stalled connection can't hang the UI.
        try {
            val snapshot = withTimeout(FIRESTORE_TIMEOUT_MS) { docRef.get(Source.SERVER).await() }
            if (snapshot.exists() && snapshot.data != null) {
                val user = User.fromMap(snapshot.data!!)
                _authState.value = AuthState.Authenticated(user)
                syncPublicProfileIfNeeded(user)
            } else {
                _authState.value = AuthState.AuthenticatedNeedsProfile(uid = uid, email = email)
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Timed out checking profile for $uid; treating as needs-profile for now")
            _authState.value = AuthState.AuthenticatedNeedsProfile(uid = uid, email = email)
        } catch (e: Exception) {
            Log.w(TAG, "Error checking user profile for $uid: ${e.message}")
            _authState.value = AuthState.AuthenticatedNeedsProfile(uid = uid, email = email)
        }
    }

    override suspend fun signInWithGoogle(context: Context): Result<Unit> {
        val credentialManager = CredentialManager.create(context)
        val webClientId = getWebClientId(context)

        // Step 1: Attempt to sign in with an already authorized Google account (1-tap flow)
        val authorizedGoogleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()

        val authorizedRequest = GetCredentialRequest.Builder()
            .addCredentialOption(authorizedGoogleIdOption)
            .build()

        val credentialResult = try {
            credentialManager.getCredential(request = authorizedRequest, context = context)
        } catch (e: GetCredentialCancellationException) {
            Log.i(TAG, "Google Sign-In was cancelled by user during authorized flow")
            return Result.failure(e)
        } catch (e: NoCredentialException) {
            Log.i(TAG, "No previously authorized Google account found; attempting full Google account selection flow")
            // Step 2: Fallback to full Google Sign-In account selection (unauthorized accounts / account chooser)
            val fallbackGoogleIdOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(fallbackGoogleIdOption)
                .build()

            try {
                credentialManager.getCredential(request = fallbackRequest, context = context)
            } catch (e: GetCredentialCancellationException) {
                Log.i(TAG, "Google Sign-In was cancelled by user during fallback flow")
                return Result.failure(e)
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google accounts present on device during fallback request: ${e.message}")
                return Result.failure(e)
            } catch (e: Exception) {
                Log.e(TAG, "Error during fallback Google Sign-In request", e)
                return Result.failure(e)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during authorized Google Sign-In request", e)
            return Result.failure(e)
        }

        return try {
            val credential = credentialResult.credential
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val idToken = googleIdTokenCredential.idToken

            val authCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = firebaseAuth.signInWithCredential(authCredential).await()

            val firebaseUser = authResult.user
            if (firebaseUser != null) {
                // Deliberately not calling checkUserProfile() here: firebaseAuth's
                // addAuthStateListener (see init block) already reacts to this sign-in and
                // performs exactly one profile check. Calling it again here would just race
                // a second, redundant Firestore read against the first.
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to obtain authenticated Firebase user."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Firebase authentication failed with Google ID token", e)
            Result.failure(e)
        }
    }

    override suspend fun createProfile(displayName: String): Result<User> {
        val currentUser = firebaseAuth.currentUser
            ?: return Result.failure(IllegalStateException("No authenticated user found."))

        val now = System.currentTimeMillis()
        val user = User(
            uid = currentUser.uid,
            displayName = displayName,
            originalName = displayName,
            email = currentUser.email ?: "",
            createdAt = now
        )
        val publicProfile = PublicProfile(
            uid = currentUser.uid,
            displayName = displayName,
            displayNameLowercase = displayName.lowercase(Locale.ROOT),
            followersCount = 0L,
            followingCount = 0L
        )

        val docRef = firestore.collection(USERS_COLLECTION).document(currentUser.uid)
        val publicDocRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(currentUser.uid)

        return try {
            withTimeout(FIRESTORE_TIMEOUT_MS) {
                val batch = firestore.batch()
                batch.set(docRef, user.toMap())
                batch.set(publicDocRef, publicProfile.toMap())
                batch.commit().await()

                Log.d(TAG, "Profile and publicProfile created for ${currentUser.uid}")
                _authState.value = AuthState.Authenticated(user)
                Result.success(user)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error creating profile in Firestore", e)
            Result.failure(e)
        }
    }

    override fun updateCachedUser(user: User) {
        if (_authState.value is AuthState.Authenticated) {
            _authState.value = AuthState.Authenticated(user)
        }
    }

    override suspend fun signInAnonymously(): Result<Unit> {
        return try {
            withTimeout(FIRESTORE_TIMEOUT_MS) {
                val authResult = firebaseAuth.signInAnonymously().await()
                val firebaseUser = authResult.user
                    ?: throw IllegalStateException("FirebaseUser is null after anonymous sign in.")
                val guestUser = ensureGuestProfile(firebaseUser.uid)
                _authState.value = AuthState.Authenticated(guestUser)
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed anonymous authentication", e)
            Result.failure(e)
        }
    }

    private suspend fun ensureGuestProfile(uid: String): User = guestProfileMutex.withLock {
        withTimeout(FIRESTORE_TIMEOUT_MS) {
            val docRef = firestore.collection(USERS_COLLECTION).document(uid)

            val cachedUser = try {
                val cached = docRef.get(Source.CACHE).await()
                if (cached.exists() && cached.data != null) {
                    User.fromMap(cached.data!!).copy(isAnonymous = true)
                } else null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            if (cachedUser != null) {
                syncPublicProfileIfNeeded(cachedUser)
                return@withTimeout cachedUser
            }

            val snapshot = try {
                docRef.get(Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            if (snapshot != null && snapshot.exists() && snapshot.data != null) {
                val user = User.fromMap(snapshot.data!!).copy(isAnonymous = true)
                syncPublicProfileIfNeeded(user)
                return@withTimeout user
            }

            val guestName = GuestAccountUtil.generateGuestDisplayName(uid)
            val now = System.currentTimeMillis()
            val guestUser = User(
                uid = uid,
                displayName = guestName,
                originalName = guestName,
                email = null,
                isAnonymous = true,
                createdAt = now
            )
            val publicProfile = PublicProfile(
                uid = uid,
                displayName = guestName,
                displayNameLowercase = guestName.lowercase(Locale.ROOT),
                followersCount = 0L,
                followingCount = 0L
            )

            val publicDocRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(uid)
            val publicExists = try {
                publicDocRef.get().await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }

            val batch = firestore.batch()
            batch.set(docRef, guestUser.toMap())
            if (!publicExists) {
                batch.set(publicDocRef, publicProfile.toMap())
            }
            batch.commit().await()

            Log.d(TAG, "Created initial guest user profile and publicProfile for $uid: $guestName")
            guestUser
        }
    }

    override suspend fun signOut() {
        try {
            firebaseAuth.signOut()
            _authState.value = AuthState.Unauthenticated
        } catch (e: Exception) {
            Log.e(TAG, "Error signing out", e)
            _authState.value = AuthState.Unauthenticated
        }
    }

    private fun getWebClientId(context: Context): String {
        return try {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) {
                context.getString(resId)
            } else {
                DEFAULT_WEB_CLIENT_ID
            }
        } catch (e: Exception) {
            DEFAULT_WEB_CLIENT_ID
        }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { result ->
        if (continuation.isActive) {
            continuation.resume(result)
        }
    }
    addOnFailureListener { exception ->
        if (continuation.isActive) {
            continuation.resumeWithException(exception)
        }
    }
    addOnCanceledListener {
        if (continuation.isActive) {
            continuation.cancel()
        }
    }
}
