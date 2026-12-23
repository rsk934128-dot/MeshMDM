package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return runCatching { context.getString(resId) }.getOrNull()?.takeIf { it.isNotBlank() }
}

private fun formatSignInError(context: Context, error: Throwable): String {
    val raw = error.localizedMessage ?: error.message ?: "Sign in failed"
    val looksLikeShaMismatch = raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
        raw.contains("28444") ||
        raw.contains("10:") ||
        raw.contains("16:") ||
        raw.contains("reauth", ignoreCase = true)
    return if (looksLikeShaMismatch) {
        val sha1 = AppSignatureHelper.readSigningFingerprints(context)?.sha1
        if (sha1 != null) {
            "$raw\n\nVerify this APK's SHA-1 fingerprint is added in Firebase Console:\n$sha1"
        } else {
            "$raw\n\nVerify this APK's SHA-1 fingerprint is added in Firebase Console."
        }
    } else {
        raw
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    serverClientId: String? = null,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = serverClientId?.takeIf { it.isNotBlank() }
        ?: resolveDefaultWebClientId(context)
        ?: run {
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                withContext(Dispatchers.Main) {
                    if (Firebase.auth.currentUser != null) {
                        onAuthSuccess()
                    } else {
                        Log.w(TAG, "Auto sign-in completed but Firebase currentUser is null")
                        onUnauthenticated()
                    }
                }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Auto sign-in skipped: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    serverClientId: String? = null,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: (String?) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = serverClientId?.takeIf { it.isNotBlank() }
        ?: resolveDefaultWebClientId(context)
        ?: run {
            onAuthError("Google Sign-In configuration missing: google-services.json not configured")
            return
        }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        suspend fun completeFirebaseSignIn(cred: androidx.credentials.Credential) {
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                withContext(Dispatchers.Main) {
                    if (Firebase.auth.currentUser != null) {
                        onAuthSuccess()
                    } else {
                        onAuthError("Firebase session did not persist after sign-in. Verify google-services.json & SHA-1 fingerprint.")
                    }
                }
            } else {
                withContext(Dispatchers.Main) {
                    onAuthError("Unexpected credential type received")
                }
            }
        }

        try {
            val cred = credentialManager.getCredential(activity, request).credential
            completeFirebaseSignIn(cred)
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available: ${e.message}", e)
            withContext(Dispatchers.Main) {
                onAuthError(formatSignInError(context, e))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or rejected: ${e.message}", e)
            val detail = e.message?.takeIf { it.isNotBlank() }
            val isReauthFailure = detail != null && (
                detail.contains("reauth", ignoreCase = true) ||
                    detail.contains("16:") ||
                    detail.contains("[16]")
                )
            val shaWarning = isReauthFailure || (
                detail != null && (
                    detail.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                        detail.contains("28444")
                    )
                )

            if (isReauthFailure) {
                // Clear stale Credential Manager state and try the Google ID fallback once
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    val fallbackCred = credentialManager.getCredential(activity, fallbackRequest).credential
                    completeFirebaseSignIn(fallbackCred)
                    return@launch
                } catch (ce: CancellationException) {
                    throw ce
                } catch (fallbackError: Exception) {
                    Log.w(TAG, "Fallback Google ID sign-in also failed: ${fallbackError.message}", fallbackError)
                    withContext(Dispatchers.Main) {
                        onAuthError(formatSignInError(context, fallbackError))
                    }
                    return@launch
                }
            }

            withContext(Dispatchers.Main) {
                if (shaWarning) {
                    onAuthError(formatSignInError(context, e))
                } else {
                    onAuthCancelled(detail)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            withContext(Dispatchers.Main) {
                onAuthError(formatSignInError(context, e))
            }
        }
    }
}

fun signOutUser(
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
