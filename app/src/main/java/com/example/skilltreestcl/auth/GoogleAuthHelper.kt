package com.example.skilltreestcl.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.skilltreestcl.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

sealed interface AuthResult {
    data class Success(val user: FirebaseUser) : AuthResult
    data object Cancelled : AuthResult
    data class Error(val message: String) : AuthResult
}

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
        val existing = Firebase.auth.currentUser
        if (existing != null) return existing
        val activity = context.findActivity() ?: return null
        return try {
            val webClientId = context.getString(R.string.default_web_client_id)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val manager = CredentialManager.create(context)
            val response = manager.getCredential(request = request, context = activity)
            handleCredential(response.credential)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Auto sign-in cancelled: ${e.message}")
            null
        } catch (e: GetCredentialException) {
            Log.d(TAG, "No authorized credential for auto sign-in: ${e.message}")
            null
        } catch (e: Exception) {
            Log.w(TAG, "Auto sign-in failed: ${e.message}")
            null
        }
    }

    suspend fun onGoogleSignInClicked(context: Context): AuthResult {
        val activity = context.findActivity()
            ?: return AuthResult.Error("Unable to open sign-in screen from current context.")
        return try {
            val webClientId = context.getString(R.string.default_web_client_id)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            val manager = CredentialManager.create(context)
            val response = manager.getCredential(request = request, context = activity)
            val user = handleCredential(response.credential)
            if (user != null) {
                AuthResult.Success(user)
            } else {
                AuthResult.Error("Google sign-in returned an unexpected credential.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google sign-in cancelled by user: ${e.message}")
            AuthResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error: ${e.message}", e)
            AuthResult.Error(e.message ?: "Google sign-in failed. Please try again.")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Google sign-in error: ${e.message}", e)
            AuthResult.Error(e.message ?: "Authentication failed.")
        }
    }

    private suspend fun handleCredential(credential: androidx.credentials.Credential): FirebaseUser? {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            return Firebase.auth.signInWithCredential(firebaseCred).await().user
        }
        return null
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "clearCredentialState warning: ${e.message}")
            }
            Firebase.auth.signOut()
        }
    }
}
