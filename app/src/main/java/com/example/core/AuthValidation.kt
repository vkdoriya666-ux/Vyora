package com.example.core

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import java.util.Calendar
import java.util.Locale

data class ValidationResult(
    val isValid: Boolean,
    val error: String? = null
)

object AuthValidation {
    const val MIN_AGE_YEARS = 13
    const val USERNAME_COOLDOWN_DAYS = 30L
    const val OTP_RESEND_COOLDOWN_SECONDS = 60

    val RESERVED_USERNAMES: Set<String> = setOf(
        "admin", "administrator", "superadmin", "vyora", "vyoraapp",
        "moderator", "mod", "support", "system", "root",
        "official", "staff", "founder", "security", "billing",
        "help", "null", "undefined", "api", "owner"
    )

    val INTEREST_OPTIONS: List<String> = listOf(
        "Mystery", "Social Gaming", "Virtual Life", "AI Creation",
        "Multiplayer", "Storytelling", "Music", "Art", "Adventure"
    )

    val COUNTRY_CODES: List<String> = listOf("+1", "+91", "+44", "+61", "+49", "+81", "+65", "+971")

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,24}$")
    private val E164_REGEX = Regex("^\\+[1-9][0-9]{7,14}$")
    private val DOB_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

    fun normalizeUsername(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "").take(24)

    fun validateUsername(raw: String): ValidationResult {
        val normalized = normalizeUsername(raw)
        return when {
            normalized.length < 3 -> ValidationResult(false, "Username must be at least 3 characters.")
            normalized.length > 24 -> ValidationResult(false, "Username must be 24 characters or fewer.")
            !USERNAME_REGEX.matches(normalized) -> ValidationResult(false, "Use only lowercase letters, numbers, and underscores.")
            normalized in RESERVED_USERNAMES -> ValidationResult(false, "That username is reserved by VYORA.")
            else -> ValidationResult(true)
        }
    }

    fun validateEmail(raw: String): ValidationResult {
        val email = raw.trim()
        return when {
            email.isEmpty() -> ValidationResult(false, "Email address is required.")
            email.length > 254 -> ValidationResult(false, "Email address is too long.")
            !EMAIL_REGEX.matches(email) -> ValidationResult(false, "Enter a valid email address.")
            else -> ValidationResult(true)
        }
    }

    fun passwordStrengthScore(password: String): Int {
        var score = 0
        if (password.length >= 8) score++
        if (password.any { it.isUpperCase() }) score++
        if (password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        return score
    }

    fun validatePassword(password: String): ValidationResult = when {
        password.length < 8 -> ValidationResult(false, "Password must be at least 8 characters.")
        !password.any { it.isUpperCase() } -> ValidationResult(false, "Include at least one uppercase letter.")
        !password.any { it.isLowerCase() } -> ValidationResult(false, "Include at least one lowercase letter.")
        !password.any { it.isDigit() } -> ValidationResult(false, "Include at least one number.")
        !password.any { !it.isLetterOrDigit() } -> ValidationResult(false, "Include at least one symbol (e.g. !@#\$).")
        else -> ValidationResult(true)
    }

    fun validatePasswordMatch(password: String, confirm: String): ValidationResult =
        if (password == confirm) ValidationResult(true)
        else ValidationResult(false, "Passwords do not match.")

    fun formatE164(countryCode: String, localDigits: String): String {
        val cc = if (countryCode.startsWith("+")) countryCode.trim() else "+${countryCode.trim()}"
        val digits = localDigits.filter { it.isDigit() }
        return "$cc$digits"
    }

    fun validatePhoneE164(e164: String): ValidationResult =
        if (E164_REGEX.matches(e164.trim())) ValidationResult(true)
        else ValidationResult(false, "Enter a valid phone number with country code (e.g. +15551234567).")

    fun validateAgeEligibility(dobIso: String, nowCalendar: Calendar = Calendar.getInstance()): Pair<ValidationResult, String?> {
        val match = DOB_REGEX.matchEntire(dobIso.trim())
            ?: return ValidationResult(false, "Use YYYY-MM-DD format for date of birth.") to null
        val year = match.groupValues[1].toIntOrNull() ?: return ValidationResult(false, "Invalid birth year.") to null
        val month = match.groupValues[2].toIntOrNull() ?: return ValidationResult(false, "Invalid birth month.") to null
        val day = match.groupValues[3].toIntOrNull() ?: return ValidationResult(false, "Invalid birth day.") to null
        if (month !in 1..12 || day !in 1..31 || year < 1900) {
            return ValidationResult(false, "Enter a valid calendar date of birth.") to null
        }

        val dob = Calendar.getInstance().apply {
            isLenient = false
            clear()
            set(year, month - 1, day)
        }
        try {
            dob.time // throws IllegalArgumentException on invalid date like 2020-02-31
        } catch (_: IllegalArgumentException) {
            return ValidationResult(false, "That date does not exist on the calendar.") to null
        }

        if (dob.after(nowCalendar)) {
            return ValidationResult(false, "Date of birth cannot be in the future.") to null
        }

        var age = nowCalendar.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        val currDayOfYear = nowCalendar.get(Calendar.DAY_OF_YEAR)
        val dobDayOfYear = dob.get(Calendar.DAY_OF_YEAR)
        if (currDayOfYear < dobDayOfYear) {
            age--
        }

        return if (age < MIN_AGE_YEARS) {
            ValidationResult(false, "You must be at least $MIN_AGE_YEARS years old to join VYORA.") to null
        } else {
            val ageGroup = if (age < 18) "13_17" else "18_PLUS"
            ValidationResult(true) to ageGroup
        }
    }

    fun canChangeUsername(lastChangedMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (lastChangedMillis == null || lastChangedMillis <= 0L) return true
        val cooldownMs = USERNAME_COOLDOWN_DAYS * 24L * 60L * 60L * 1000L
        return (nowMillis - lastChangedMillis) >= cooldownMs
    }

    fun daysUntilUsernameChange(lastChangedMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Int {
        if (lastChangedMillis == null || lastChangedMillis <= 0L) return 0
        val cooldownMs = USERNAME_COOLDOWN_DAYS * 24L * 60L * 60L * 1000L
        val remaining = (cooldownMs - (nowMillis - lastChangedMillis)).coerceAtLeast(0L)
        return ((remaining + 86_399_999L) / 86_400_000L).toInt()
    }

    fun mapAuthErrorMessage(error: Throwable): String = when (error) {
        is FirebaseTooManyRequestsException ->
            "Too many attempts. Please wait a few minutes before trying again."
        is FirebaseNetworkException ->
            "Network error. Check your internet connection and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For security, please sign out and sign back in before completing this action."
        is FirebaseAuthWeakPasswordException ->
            "Password is too weak. Use 8+ characters with uppercase, lowercase, number, and symbol."
        is FirebaseAuthUserCollisionException ->
            "An account already exists with those credentials. Try signing in instead."
        is FirebaseAuthInvalidCredentialsException ->
            when (error.errorCode) {
                "ERROR_INVALID_VERIFICATION_CODE" -> "Invalid OTP code. Double-check the 6-digit SMS code."
                "ERROR_SESSION_EXPIRED" -> "OTP code expired. Tap Resend Code to request a new one."
                "ERROR_INVALID_PHONE_NUMBER" -> "Invalid phone number format. Include your country code."
                "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" ->
                    "Incorrect email or password. Double-check your details or tap Forgot password?"
                else -> "Invalid credentials. Please check your entries and try again."
            }
        is FirebaseAuthException ->
            when (error.errorCode) {
                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "An account already exists with this email. Tap Login below to sign in."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled. Please contact support."
                "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND", "ERROR_INVALID_CREDENTIAL" ->
                    "Incorrect email or password. Double-check your details or tap Forgot password?"
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "This sign-in method is currently unavailable. Please sign in with Email/Password or Google."
                "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_APP_CREDENTIAL", "ERROR_MISSING_CLIENT_IDENTIFIER" ->
                    "SMS verification is not authorized for this app build yet. Please sign in with Email/Password."
                "ERROR_BILLING_NOT_ENABLED" ->
                    "Real SMS delivery is unavailable on the current plan. Please sign in with Email/Password."
                "ERROR_INVALID_VERIFICATION_CODE" -> "Invalid OTP code. Please verify and retry."
                "ERROR_SESSION_EXPIRED" -> "OTP session expired. Request a fresh verification code."
                "ERROR_TOO_MANY_REQUESTS" -> "Rate limit reached. Please wait a few minutes before trying again."
                "ERROR_QUOTA_EXCEEDED" -> "SMS verification quota reached. Please sign in with Email/Password instead."
                else -> error.localizedMessage ?: "Authentication failed. Please try again."
            }
        else -> error.localizedMessage ?: "Authentication error occurred."
    }
}
