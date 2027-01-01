package com.example.core

import android.app.Activity
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

data class PendingSignupMetadata(
    val fullName: String = "",
    val username: String = "",
    val phoneE164: String = "",
    val ageGroup: String = "18_PLUS",
    val ageVerified: Boolean = false,
    val termsAccepted: Boolean = false
)

object FirebaseAuthService {
    private val auth: FirebaseAuth
        get() = Firebase.auth

    suspend fun signInWithEmail(
        email: String,
        password: String
    ): Result<String> = try {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val uid = result.user?.uid
            ?: return Result.failure(IllegalStateException("Sign-in did not return an account."))
        Result.success(uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
    }

    suspend fun createAccountWithEmail(
        email: String,
        password: String,
        fullName: String
    ): Result<String> = try {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Account creation did not return a user."))
        if (fullName.isNotBlank()) {
            user.updateProfile(
                UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName.trim().take(60))
                    .build()
            ).await()
        }
        try {
            user.sendEmailVerification().await()
        } catch (_: Exception) {
            // Verification email failure is surfaced cleanly in Profile/Settings without losing account creation
        }
        Result.success(user.uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
    }

    /**
     * Never reveals whether an arbitrary email exists in Firebase Auth.
     */
    suspend fun sendPasswordResetEmail(email: String): Result<String> {
        val validation = AuthValidation.validateEmail(email)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.error ?: "Enter a valid email address."))
        }
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success("If an account is registered for that email, a password reset link has been sent.")
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthInvalidUserException) {
            // Deliberately non-enumerating response
            Result.success("If an account is registered for that email, a password reset link has been sent.")
        } catch (e: Exception) {
            Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
        }
    }

    suspend fun sendEmailVerification(): Result<String> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (user.email.isNullOrBlank()) {
            return Result.failure(IllegalStateException("No email address is attached to this account."))
        }
        return try {
            user.sendEmailVerification().await()
            Result.success("Verification email sent to ${user.email}. Open the link, then tap Refresh Status.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
        }
    }

    suspend fun reloadAndCheckEmailVerified(): Result<Boolean> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        return try {
            user.reload().await()
            Result.success(auth.currentUser?.isEmailVerified == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
        }
    }

    fun sendPhoneOtp(
        activity: Activity,
        e164Phone: String,
        resendToken: PhoneAuthProvider.ForceResendingToken?,
        onAutoVerified: (PhoneAuthCredential) -> Unit,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onFailed: (message: String, rawCode: String?) -> Unit
    ) {
        val phoneCheck = AuthValidation.validatePhoneE164(e164Phone)
        if (!phoneCheck.isValid) {
            onFailed(phoneCheck.error ?: "Invalid phone number.", null)
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                onAutoVerified(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val code = (e as? com.google.firebase.auth.FirebaseAuthException)?.errorCode
                onFailed(AuthValidation.mapAuthErrorMessage(e), code)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeSent(verificationId, token)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164Phone.trim())
            .setTimeout(AuthValidation.OTP_RESEND_COOLDOWN_SECONDS.toLong(), TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): Result<String> = try {
        val result = auth.signInWithCredential(credential).await()
        val uid = result.user?.uid ?: return Result.failure(IllegalStateException("Phone verification returned no user."))
        Result.success(uid)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
    }

    suspend fun verifyOtpCode(verificationId: String, code: String): Result<String> {
        val cleanCode = code.filter { it.isDigit() }
        if (cleanCode.length != 6) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit SMS verification code."))
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
        return signInWithPhoneCredential(credential)
    }

    suspend fun deleteCurrentAuthUser(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No signed-in account found."))
        return try {
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(AuthValidation.mapAuthErrorMessage(e), e))
        }
    }
}
