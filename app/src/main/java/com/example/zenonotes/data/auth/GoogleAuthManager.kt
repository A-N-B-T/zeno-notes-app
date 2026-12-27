package com.example.zenonotes.data.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.size.Precision
import com.example.zenonotes.data.preferences.UserPreferencesRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean

data class AuthUser(
    val uid: String,
    val displayName: String?,
    val email: String?,
    val photoUrl: String?,
) {
    val resolvedName: String
        get() = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: "Google account"

    val initials: String
        get() {
            val source = displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?: email?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Z"
            val parts = source.split(Regex("\\s+")).filter { it.isNotBlank() }
            return when {
                parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
                else -> source.first().uppercaseChar().toString()
            }
        }
}

sealed class GoogleSignInResult {
    data class Success(val user: AuthUser) : GoogleSignInResult()
    data object Cancelled : GoogleSignInResult()
    data class Error(val message: String) : GoogleSignInResult()
}

class GoogleAuthManager(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
) {
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val firebaseAuthDeferred = CompletableDeferred<FirebaseAuth?>()
    private val liveFirebaseAuthResolved = AtomicBoolean(false)

    private val _currentUser = MutableStateFlow<AuthUser?>(null)
    val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    private val _verifiedAuthUser = MutableStateFlow<AuthUser?>(null)
    val verifiedAuthUser: StateFlow<AuthUser?> = _verifiedAuthUser.asStateFlow()

    private val _isInitialAuthReady = MutableStateFlow(false)
    val isInitialAuthReady: StateFlow<Boolean> = _isInitialAuthReady.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val liveUser = auth.currentUser?.toAuthUser()
        _currentUser.value = liveUser
        _verifiedAuthUser.value = liveUser
        preloadAvatarAsync(liveUser?.photoUrl)
        initScope.launch {
            runCatching { preferencesRepository.saveCachedAuthUser(liveUser) }
        }
    }

    init {
        // Fast path: hydrate cached signed-in user from DataStore off the main thread so the top-bar
        // avatar renders on the very first Home frame without flashing the 3-dots fallback icon.
        initScope.launch {
            val snapshot = runCatching { preferencesRepository.cachedAuthSnapshotFlow.first() }.getOrNull()
            if (snapshot != null && snapshot.hasSavedSnapshot && !liveFirebaseAuthResolved.get()) {
                _currentUser.value = snapshot.user
                preloadAvatarAsync(snapshot.user?.photoUrl)
                _isInitialAuthReady.value = true
            }
        }

        // Live FirebaseAuth verification off the main thread; also resolves first-run before cache exists.
        initScope.launch {
            val auth = runCatching { Firebase.auth }.getOrNull()
            val liveUser = auth?.currentUser?.toAuthUser()
            liveFirebaseAuthResolved.set(true)
            _currentUser.value = liveUser
            _verifiedAuthUser.value = liveUser
            preloadAvatarAsync(liveUser?.photoUrl)
            _isInitialAuthReady.value = true
            runCatching { preferencesRepository.saveCachedAuthUser(liveUser) }
            auth?.addAuthStateListener(authStateListener)
            firebaseAuthDeferred.complete(auth)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): GoogleSignInResult {
        val auth = firebaseAuthDeferred.await()
            ?: return GoogleSignInResult.Error("Firebase Auth is unavailable.")

        val webClientId = resolveDefaultWebClientId(activityContext)
            ?: return GoogleSignInResult.Error("Missing Google Sign-In configuration.")

        val credentialManager = CredentialManager.create(activityContext)

        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(
                GetSignInWithGoogleOption.Builder(webClientId).build(),
            )
            .build()

        val credentialResponse = try {
            credentialManager.getCredential(
                request = primaryRequest,
                context = activityContext,
            )
        } catch (e: GetCredentialCancellationException) {
            return GoogleSignInResult.Cancelled
        } catch (e: NoCredentialException) {
            // Fallback to GetGoogleIdOption if SignInWithGoogleOption returned no credential
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(
                    GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .setAutoSelectEnabled(false)
                        .build(),
                )
                .build()
            try {
                credentialManager.getCredential(
                    request = fallbackRequest,
                    context = activityContext,
                )
            } catch (cancel: GetCredentialCancellationException) {
                return GoogleSignInResult.Cancelled
            } catch (noCred: NoCredentialException) {
                Log.w(TAG, "No Google credentials found on device", noCred)
                return GoogleSignInResult.Error("No Google account found on this device. Add one in Android Settings.")
            } catch (fallbackErr: GetCredentialException) {
                Log.w(TAG, "Google Sign-In fallback failed", fallbackErr)
                return GoogleSignInResult.Error(
                    fallbackErr.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Google Sign-In could not be completed.",
                )
            }
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google Sign-In credential error", e)
            return GoogleSignInResult.Error(
                e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Google Sign-In failed.",
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Unexpected Google Sign-In error", t)
            return GoogleSignInResult.Error(t.localizedMessage ?: "Google Sign-In failed.")
        }

        val credential = credentialResponse.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleSignInResult.Error("Unsupported credential returned.")
        }

        val idToken = try {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Failed to parse Google ID token", e)
            return GoogleSignInResult.Error("Invalid Google ID token.")
        }

        return try {
            val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(firebaseCred).await()
            val signedInUser = result.user?.toAuthUser()
                ?: return GoogleSignInResult.Error("Sign-in succeeded but user profile was missing.")
            _currentUser.value = signedInUser
            _verifiedAuthUser.value = signedInUser
            preloadAvatarAsync(signedInUser.photoUrl)
            runCatching { preferencesRepository.saveCachedAuthUser(signedInUser) }
            GoogleSignInResult.Success(signedInUser)
        } catch (t: Throwable) {
            Log.w(TAG, "Firebase signInWithCredential failed", t)
            GoogleSignInResult.Error(t.localizedMessage ?: "Authentication with Firebase failed.")
        }
    }

    suspend fun signOut() {
        val auth = firebaseAuthDeferred.await()
        runCatching { auth?.signOut() }
        _currentUser.value = null
        _verifiedAuthUser.value = null
        runCatching { preferencesRepository.saveCachedAuthUser(null) }
        runCatching {
            CredentialManager.create(appContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun preloadAvatarAsync(photoUrl: String?) {
        if (photoUrl.isNullOrBlank()) return
        val cacheKey = "user_avatar_$photoUrl"
        runCatching {
            val request = ImageRequest.Builder(appContext)
                .data(photoUrl)
                .size(160, 160)
                .precision(Precision.INEXACT)
                .memoryCacheKey(cacheKey)
                .build()
            SingletonImageLoader.get(appContext).enqueue(request)
        }
    }

    private fun resolveDefaultWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        displayName = displayName,
        email = email,
        photoUrl = photoUrl?.toString(),
    )

    companion object {
        private const val TAG = "GoogleAuthManager"
    }
}
