package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val AUTH_TAG = "DinuAuth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

private fun resolveServerClientId(context: Context): String {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId).trim() else ""
}

suspend fun signInWithGoogle(
    context: Context,
    credentialManager: CredentialManager,
    filterByAuthorizedAccounts: Boolean = false
): Result<FirebaseUser> {
    return try {
        val webClientId = resolveServerClientId(context)
        if (webClientId.isEmpty()) {
            return Result.failure(
                IllegalStateException("Google Sign-In client ID configured nahi hai (google-services.json check karein).")
            )
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val result = credentialManager.getCredential(request = request, context = context)
        val credential = result.credential

        val idToken = when (credential) {
            is GoogleIdTokenCredential -> credential.idToken
            else -> {
                val parsed = GoogleIdTokenCredential.createFrom(credential.data)
                parsed.idToken
            }
        }

        val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
        val firebaseUser = authResult.user
            ?: return Result.failure(IllegalStateException("Firebase user null aaya"))

        Result.success(firebaseUser)
    } catch (e: GetCredentialException) {
        Log.w(AUTH_TAG, "Google credential request cancelled/failed: ${e.message}")
        Result.failure(e)
    } catch (e: GoogleIdTokenParsingException) {
        Log.e(AUTH_TAG, "Google ID token parse error", e)
        Result.failure(e)
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Sign-in failed", e)
        Result.failure(e)
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val existingUser = Firebase.auth.currentUser
    if (existingUser != null) {
        onAuthSuccess(existingUser)
        return
    }

    val webClientId = resolveServerClientId(context)
    if (webClientId.isEmpty()) {
        onUnauthenticated()
        return
    }

    scope.launch {
        try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(request = request, context = context)
            val idToken = GoogleIdTokenCredential.createFrom(result.credential.data).idToken
            val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
            val signedInUser = authResult.user
            if (signedInUser != null) {
                onAuthSuccess(signedInUser)
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignedOut: () -> Unit = {}
) {
    scope.launch {
        try {
            Firebase.auth.signOut()
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "Sign out warning: ${e.message}")
        } finally {
            onSignedOut()
        }
    }
}
