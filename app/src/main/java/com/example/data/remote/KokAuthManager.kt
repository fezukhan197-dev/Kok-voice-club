package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

sealed interface PhoneStartResult {
    data class CodeSent(val verificationId: String, val resendToken: PhoneAuthProvider.ForceResendingToken) : PhoneStartResult
    data class AutoVerified(val user: FirebaseUser) : PhoneStartResult
}

class KokAuthManager(private val context: Context) {
    val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val credentialManager: CredentialManager by lazy { CredentialManager.create(context) }

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    fun currentUser(): FirebaseUser? = firebaseAuth.currentUser

    suspend fun signInWithGoogle(activity: Activity, autoSelectOnly: Boolean = false): Result<FirebaseUser> {
        return runCatching {
            val webClientId = context.getString(R.string.default_web_client_id).trim()
            require(webClientId.isNotEmpty()) {
                "Missing default_web_client_id resource. Ensure app/google-services.json includes OAuth Web Client ID."
            }

            val response = if (autoSelectOnly) {
                val silentOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(true)
                    .build()
                val silentRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(silentOption)
                    .build()
                credentialManager.getCredential(request = silentRequest, context = activity)
            } else {
                val interactiveOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                val interactiveRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(interactiveOption)
                    .build()
                try {
                    credentialManager.getCredential(request = interactiveRequest, context = activity)
                } catch (noCred: NoCredentialException) {
                    Log.w("Auth", "GetSignInWithGoogleOption returned NoCredentialException; retrying GetGoogleIdOption", noCred)
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(request = fallbackRequest, context = activity)
                }
            }

            val credential = response.credential
            if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                throw IllegalStateException("Unexpected credential type returned by Google Sign-In.")
            }
            val googleIdCred = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdCred.idToken, null)
            val authResult = firebaseAuth.signInWithCredential(firebaseCred).await()
            val user = authResult.user
                ?: throw IllegalStateException("Google Sign-In completed without a valid account.")
            user
        }.recoverCatching { err ->
            when (err) {
                is GetCredentialCancellationException -> {
                    Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${err.message}", err)
                    throw IllegalStateException("Google Sign-In was cancelled.")
                }
                is NoCredentialException -> {
                    Log.w("Auth", "No Google credential available: ${err.message}", err)
                    throw IllegalStateException(
                        "No Google account found on this device/emulator. Add a Google account in Android Settings -> Accounts, or update Google Play Services."
                    )
                }
                is GetCredentialProviderConfigurationException -> {
                    Log.e("Auth", "Google Credential provider configuration error: ${err.message}", err)
                    throw IllegalStateException(
                        "Google Sign-In provider is unavailable or Play Services needs updating on this device."
                    )
                }
                else -> {
                    Log.e("Auth", "Google Sign-In failed: ${err.message}", err)
                    throw IllegalStateException(
                        FirestoreErrorHandler.toUserMessage(err, "Google Sign-In failed.", isPhoneAuth = false)
                    )
                }
            }
        }
    }

    suspend fun startPhoneVerification(
        activity: Activity,
        phoneE164: String,
        forceResendToken: PhoneAuthProvider.ForceResendingToken? = null
    ): Result<PhoneStartResult> = suspendCancellableCoroutine { cont ->
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                firebaseAuth.signInWithCredential(credential)
                    .addOnSuccessListener { result ->
                        val user = result.user
                        if (cont.isActive) {
                            if (user != null) {
                                cont.resume(Result.success(PhoneStartResult.AutoVerified(user)))
                            } else {
                                cont.resume(Result.failure(IllegalStateException("Phone verification failed.")))
                            }
                        }
                    }
                    .addOnFailureListener { err ->
                        if (cont.isActive) {
                            cont.resume(
                                Result.failure(
                                    IllegalStateException(
                                        FirestoreErrorHandler.toUserMessage(err, "Phone verification failed.", isPhoneAuth = true)
                                    )
                                )
                            )
                        }
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                if (cont.isActive) {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                FirestoreErrorHandler.toUserMessage(e, "Could not send SMS verification code.", isPhoneAuth = true)
                            )
                        )
                    )
                }
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                if (cont.isActive) {
                    cont.resume(Result.success(PhoneStartResult.CodeSent(verificationId, token)))
                }
            }
        }

        try {
            val builder = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(phoneE164)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)

            if (forceResendToken != null) {
                builder.setForceResendingToken(forceResendToken)
            }

            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (t: Throwable) {
            if (cont.isActive) {
                cont.resume(
                    Result.failure(
                        IllegalStateException(
                            FirestoreErrorHandler.toUserMessage(t, "Phone verification could not start.", isPhoneAuth = true)
                        )
                    )
                )
            }
        }
    }

    suspend fun verifyPhoneSmsCode(verificationId: String, smsCode: String): Result<FirebaseUser> {
        return runCatching {
            val cleaned = smsCode.filter { it.isDigit() }
            if (cleaned.length != 6) {
                throw IllegalArgumentException("Please enter the 6-digit SMS code.")
            }
            val credential = PhoneAuthProvider.getCredential(verificationId, cleaned)
            val result = firebaseAuth.signInWithCredential(credential).await()
            result.user ?: throw IllegalStateException("Phone sign-in failed.")
        }.recoverCatching { err ->
            throw IllegalStateException(
                FirestoreErrorHandler.toUserMessage(err, "Invalid SMS verification code.", isPhoneAuth = true)
            )
        }
    }

    suspend fun signOut() {
        runCatching { firebaseAuth.signOut() }
        runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
    }

    suspend fun deleteAuthAccount(): Result<Unit> {
        return runCatching {
            firebaseAuth.currentUser?.delete()?.await()
            Unit
        }
    }
}
