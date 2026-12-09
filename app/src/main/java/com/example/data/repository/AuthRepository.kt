package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.model.AccountStatus
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

object AuthHelper {
    private const val TAG = "Auth"
    const val BOOTSTRAP_ADMIN_EMAIL = "mylaptop9468@gmail.com"

    private fun findActivity(context: Context): Activity? =
        generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()

    @Suppress("DEPRECATION")
    private fun getAppSha1(context: Context): String? = runCatching {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        }
        val sig = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()
        } else {
            pkgInfo.signatures?.firstOrNull()
        } ?: return@runCatching null
        val digest = MessageDigest.getInstance("SHA-1").digest(sig.toByteArray())
        digest.joinToString(":") { "%02X".format(it) }
    }.getOrNull()

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val activity = findActivity(context) ?: context
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }

        val activityContext = findActivity(context)
        if (activityContext == null) {
            onAuthError("Activity context is required for interactive Google Sign-In")
            return
        }

        scope.launch {
            try {
                // 1. Primary: Credential Manager GetSignInWithGoogleOption
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val primaryRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()

                val credentialResult = try {
                    credentialManager.getCredential(activityContext, primaryRequest)
                } catch (cancel: GetCredentialCancellationException) {
                    throw cancel
                } catch (primaryErr: GetCredentialException) {
                    Log.w(TAG, "Primary GetSignInWithGoogleOption failed (${primaryErr::class.java.simpleName}), trying GetGoogleIdOption", primaryErr)
                    // 2. Fallback: GetGoogleIdOption showing all Google accounts on device
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activityContext, fallbackRequest)
                }

                val cred = credentialResult.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type received")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "CredentialManager NoCredentialException, trying Firebase Google OAuth browser flow", e)
                tryFirebaseWebOAuthFallback(activityContext, e, onAuthSuccess, onAuthError)
            } catch (e: GetCredentialException) {
                Log.w(TAG, "CredentialManager error (${e::class.java.simpleName}: ${e.message}), trying Firebase Google OAuth browser flow", e)
                tryFirebaseWebOAuthFallback(activityContext, e, onAuthSuccess, onAuthError)
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val sha1 = getAppSha1(activityContext)
                val baseMsg = e.localizedMessage ?: "Sign in failed"
                val detail = if (sha1 != null) "$baseMsg\n(App SHA-1: $sha1)" else baseMsg
                onAuthError(detail)
            }
        }
    }

    private suspend fun tryFirebaseWebOAuthFallback(
        activity: Activity,
        originalError: Exception,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        try {
            val provider = OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .build()
            val pending = Firebase.auth.pendingAuthResult
            if (pending != null) {
                pending.await()
            } else {
                Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            onAuthSuccess()
        } catch (fallbackErr: Exception) {
            Log.e(TAG, "Google OAuth fallback also failed", fallbackErr)
            val sha1 = getAppSha1(activity)
            val msg = fallbackErr.localizedMessage ?: originalError.localizedMessage ?: "Google Sign-In failed"
            val hint = if (sha1 != null) {
                "$msg\n\nPhone par Google account add karein ya Firebase me APK SHA-1 check karein: $sha1"
            } else {
                msg
            }
            onAuthError(hint)
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}

class SessionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    suspend fun resolveAndSyncSession(user: FirebaseUser): Result<UserSession> {
        val uid = user.uid
        val userDocPath = "users/$uid"
        return try {
            val email = (user.email ?: "").trim().lowercase()
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").ifBlank { "Resident" }).take(80)

            val isBootstrapAdmin = email == AuthHelper.BOOTSTRAP_ADMIN_EMAIL && user.isEmailVerified
            val adminDoc = try {
                db.collection("admins").document(uid).get().await()
            } catch (_: Exception) {
                null
            }
            val isAdmin = isBootstrapAdmin || (adminDoc != null && adminDoc.exists())

            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()

            val resolvedAccount = if (!snapshot.exists()) {
                val initialRole = if (isAdmin) UserRole.ADMIN.name else UserRole.STUDENT.name
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "role" to initialRole,
                    "accountStatus" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
                UserAccount(
                    id = uid,
                    userId = uid,
                    displayName = displayName,
                    email = email,
                    role = initialRole,
                    accountStatus = AccountStatus.ACTIVE.name
                )
            } else {
                val existing = snapshot.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserAccount(id = uid, userId = uid, displayName = displayName, email = email)

                // Keep bootstrap admin role synced if needed
                if (isBootstrapAdmin && existing.parsedRole() != UserRole.ADMIN) {
                    userRef.update(
                        mapOf(
                            "role" to UserRole.ADMIN.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    existing.copy(role = UserRole.ADMIN.name)
                } else {
                    existing
                }
            }

            // Ensure bootstrap admin entry exists in /admins if they signed in
            if (isBootstrapAdmin && (adminDoc == null || !adminDoc.exists())) {
                db.collection("admins").document(uid).set(
                    mapOf(
                        "adminUid" to uid,
                        "email" to email,
                        "displayName" to displayName,
                        "grantedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val finalRole = if (isAdmin || resolvedAccount.parsedRole() == UserRole.ADMIN) {
                UserRole.ADMIN
            } else {
                UserRole.STUDENT
            }

            Result.success(
                UserSession(
                    uid = uid,
                    email = email,
                    displayName = resolvedAccount.displayName.ifBlank { displayName },
                    role = finalRole,
                    accountStatus = resolvedAccount.parsedStatus()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userDocPath)
            Result.failure(e)
        }
    }
}
