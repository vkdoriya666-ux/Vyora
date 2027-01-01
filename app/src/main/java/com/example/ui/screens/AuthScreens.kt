package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AuthValidation
import com.example.core.FirebaseAuthService
import com.example.core.GoogleSignInButton
import com.example.core.PendingSignupMetadata
import com.example.ui.components.CosmicBackground
import com.example.ui.components.VyoraBadge
import com.example.ui.components.VyoraErrorState
import com.example.ui.components.VyoraGlassCard
import com.example.ui.components.VyoraPrimaryButton
import com.example.ui.theme.AmberFlare
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.GlassOutline
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AuthMode {
    LOGIN, SIGNUP, RECOVERY
}

private enum class LoginMethod {
    EMAIL, PHONE_OTP
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    initialMode: AuthMode = AuthMode.LOGIN,
    onSignupMetaReady: (PendingSignupMetadata) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var loginMethod by remember { mutableStateOf(LoginMethod.EMAIL) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var configChecklistVisible by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    // Login Email fields
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPassword by remember { mutableStateOf(false) }
    var rememberSession by remember { mutableStateOf(true) }

    // Phone OTP fields
    var countryCode by remember { mutableStateOf("+1") }
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    // Signup fields
    var signupName by remember { mutableStateOf("") }
    var signupUsername by remember { mutableStateOf("") }
    var signupEmail by remember { mutableStateOf("") }
    var signupCountryCode by remember { mutableStateOf("+1") }
    var signupPhone by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var signupConfirm by remember { mutableStateOf("") }
    var showSignupPassword by remember { mutableStateOf(false) }
    var signupDob by remember { mutableStateOf("") }
    var termsAccepted by remember { mutableStateOf(false) }
    var legalDialogPrivacy by remember { mutableStateOf<Boolean?>(null) }

    // Recovery field
    var recoveryEmail by remember { mutableStateOf("") }
    var recoveryCooldown by remember { mutableIntStateOf(0) }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown--
        }
    }

    LaunchedEffect(recoveryCooldown) {
        if (recoveryCooldown > 0) {
            delay(1000L)
            recoveryCooldown--
        }
    }

    BackHandler(enabled = mode != AuthMode.LOGIN) {
        errorMessage = null
        infoMessage = null
        configChecklistVisible = false
        mode = AuthMode.LOGIN
    }

    fun triggerSendOtp(isResend: Boolean) {
        if (activity == null) {
            errorMessage = "Phone verification requires an Android Activity context."
            return
        }
        val e164 = AuthValidation.formatE164(countryCode, phoneDigits)
        val check = AuthValidation.validatePhoneE164(e164)
        if (!check.isValid) {
            errorMessage = check.error
            return
        }
        errorMessage = null
        infoMessage = null
        configChecklistVisible = false
        isBusy = true
        FirebaseAuthService.sendPhoneOtp(
            activity = activity,
            e164Phone = e164,
            resendToken = if (isResend) resendToken else null,
            onAutoVerified = { credential ->
                scope.launch {
                    val res = FirebaseAuthService.signInWithPhoneCredential(credential)
                    isBusy = false
                    res.onSuccess {
                        onSignupMetaReady(
                            PendingSignupMetadata(phoneE164 = e164)
                        )
                        onAuthSuccess()
                    }.onFailure { err ->
                        errorMessage = err.localizedMessage ?: "Automatic phone verification failed."
                    }
                }
            },
            onCodeSent = { verId, token ->
                isBusy = false
                verificationId = verId
                resendToken = token
                resendCooldown = AuthValidation.OTP_RESEND_COOLDOWN_SECONDS
                infoMessage = "Verification SMS sent to $e164. Enter the 6-digit code below."
            },
            onFailed = { message, rawCode ->
                isBusy = false
                errorMessage = message
                if (rawCode == "ERROR_OPERATION_NOT_ALLOWED" ||
                    rawCode == "ERROR_MISSING_CLIENT_IDENTIFIER" ||
                    rawCode == "ERROR_APP_NOT_AUTHORIZED" ||
                    rawCode == "ERROR_INVALID_APP_CREDENTIAL" ||
                    rawCode == "ERROR_BILLING_NOT_ENABLED" ||
                    rawCode == "ERROR_QUOTA_EXCEEDED"
                ) {
                    configChecklistVisible = true
                }
            }
        )
    }

    CosmicBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(ElectricViolet, CyanHighlight)),
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyora_icon_v2),
                    contentDescription = "VYORA Logo",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "VYORA",
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 6.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (mode) {
                    AuthMode.LOGIN -> "Sign in to sync your social universe"
                    AuthMode.SIGNUP -> "Create your verified explorer identity"
                    AuthMode.RECOVERY -> "Password & Account Recovery"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            VyoraGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VyoraBadge(
                        label = when (mode) {
                            AuthMode.LOGIN -> "LOGIN"
                            AuthMode.SIGNUP -> "SIGN UP"
                            AuthMode.RECOVERY -> "RECOVERY"
                        },
                        color = CyanHighlight
                    )
                    VyoraBadge(label = "FIREBASE AUTH", color = ElectricViolet)
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (mode) {
                    AuthMode.LOGIN -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = loginMethod == LoginMethod.EMAIL,
                                onClick = {
                                    loginMethod = LoginMethod.EMAIL
                                    errorMessage = null
                                    infoMessage = null
                                },
                                label = { Text("Email & Password") },
                                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = CyanHighlight
                                ),
                                modifier = Modifier.testTag("login_tab_email")
                            )
                            FilterChip(
                                selected = loginMethod == LoginMethod.PHONE_OTP,
                                onClick = {
                                    loginMethod = LoginMethod.PHONE_OTP
                                    errorMessage = null
                                    infoMessage = null
                                },
                                label = { Text("Phone OTP") },
                                leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                    selectedLabelColor = CyanHighlight
                                ),
                                modifier = Modifier.testTag("login_tab_phone")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (loginMethod == LoginMethod.EMAIL) {
                            OutlinedTextField(
                                value = loginEmail,
                                onValueChange = { loginEmail = it.trim().take(254) },
                                label = { Text("Email Address") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input"),
                                colors = vyoraTextFieldColors()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = loginPassword,
                                onValueChange = { loginPassword = it.take(128) },
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = if (showLoginPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showLoginPassword = !showLoginPassword }) {
                                        Icon(
                                            imageVector = if (showLoginPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (showLoginPassword) "Hide password" else "Show password",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input"),
                                colors = vyoraTextFieldColors()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = rememberSession,
                                        onCheckedChange = { rememberSession = it },
                                        colors = CheckboxDefaults.colors(checkedColor = CyanHighlight)
                                    )
                                    Text(
                                        text = "Remember session",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        errorMessage = null
                                        infoMessage = null
                                        recoveryEmail = loginEmail
                                        mode = AuthMode.RECOVERY
                                    },
                                    modifier = Modifier.testTag("forgot_password_button")
                                ) {
                                    Text("Forgot password?", color = CyanHighlight)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            VyoraPrimaryButton(
                                text = "Login",
                                loading = isBusy,
                                enabled = !isBusy,
                                onClick = {
                                    val emailCheck = AuthValidation.validateEmail(loginEmail)
                                    if (!emailCheck.isValid) {
                                        errorMessage = emailCheck.error
                                        infoMessage = null
                                    } else if (loginPassword.isBlank()) {
                                        errorMessage = "Enter your password."
                                        infoMessage = null
                                    } else {
                                        errorMessage = null
                                        infoMessage = null
                                        isBusy = true
                                        scope.launch {
                                            val res = FirebaseAuthService.signInWithEmail(
                                                email = loginEmail,
                                                password = loginPassword
                                            )
                                            isBusy = false
                                            res.onSuccess {
                                                onAuthSuccess()
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Sign-in failed. Please try again."
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("login_submit_button")
                            )
                        } else {
                            Text(
                                text = "Country Code",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthValidation.COUNTRY_CODES.forEach { cc ->
                                    FilterChip(
                                        selected = countryCode == cc,
                                        onClick = { countryCode = cc },
                                        label = { Text(cc) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricViolet.copy(alpha = 0.35f),
                                            selectedLabelColor = CyanHighlight
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { phoneDigits = it.filter { ch -> ch.isDigit() }.take(15) },
                                label = { Text("Phone Number ($countryCode)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_phone_input"),
                                colors = vyoraTextFieldColors()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            VyoraPrimaryButton(
                                text = when {
                                    verificationId == null -> "Send Real SMS OTP"
                                    resendCooldown > 0 -> "Resend OTP (${resendCooldown}s)"
                                    else -> "Resend OTP"
                                },
                                icon = Icons.Rounded.Sms,
                                loading = isBusy && verificationId == null,
                                enabled = !isBusy && (verificationId == null || resendCooldown == 0),
                                onClick = { triggerSendOtp(isResend = verificationId != null) },
                                modifier = Modifier.testTag("send_otp_button")
                            )

                            if (verificationId != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6) },
                                    label = { Text("6-Digit Verification Code") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("otp_code_input"),
                                    colors = vyoraTextFieldColors()
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                VyoraPrimaryButton(
                                    text = "Verify OTP & Sign In",
                                    loading = isBusy,
                                    enabled = !isBusy && otpCode.length == 6,
                                    onClick = {
                                        val vid = verificationId ?: return@VyoraPrimaryButton
                                        errorMessage = null
                                        isBusy = true
                                        scope.launch {
                                            val res = FirebaseAuthService.verifyOtpCode(vid, otpCode)
                                            isBusy = false
                                            res.onSuccess {
                                                onSignupMetaReady(
                                                    PendingSignupMetadata(
                                                        phoneE164 = AuthValidation.formatE164(countryCode, phoneDigits)
                                                    )
                                                )
                                                onAuthSuccess()
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "OTP verification failed."
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("verify_otp_button")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).height(1.dp).background(GlassOutline))
                            Text(
                                text = "  OR  ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(modifier = Modifier.weight(1f).height(1.dp).background(GlassOutline))
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        GoogleSignInButton(
                            label = "Continue with Google",
                            onAuthSuccess = {
                                errorMessage = null
                                onAuthSuccess()
                            },
                            onAuthError = { errorMessage = it },
                            testTag = "login_google_button"
                        )
                    }

                    AuthMode.SIGNUP -> {
                        val strength = AuthValidation.passwordStrengthScore(signupPassword)
                        val ageCheck = if (signupDob.length == 10) AuthValidation.validateAgeEligibility(signupDob) else null

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create Explorer Account", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = signupName,
                            onValueChange = { signupName = it.take(60) },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("signup_name_input"),
                            colors = vyoraTextFieldColors()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = signupUsername,
                            onValueChange = { signupUsername = AuthValidation.normalizeUsername(it) },
                            label = { Text("Unique Username") },
                            prefix = { Text("@", color = CyanHighlight) },
                            singleLine = true,
                            supportingText = { Text("Lowercase letters, numbers, underscores (3–24 chars)") },
                            modifier = Modifier.fillMaxWidth().testTag("signup_username_input"),
                            colors = vyoraTextFieldColors()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = signupEmail,
                            onValueChange = { signupEmail = it.trim().take(254) },
                            label = { Text("Email Address") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("signup_email_input"),
                            colors = vyoraTextFieldColors()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = signupCountryCode,
                                onValueChange = { signupCountryCode = it.take(5) },
                                label = { Text("Code") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.width(86.dp),
                                colors = vyoraTextFieldColors()
                            )
                            OutlinedTextField(
                                value = signupPhone,
                                onValueChange = { signupPhone = it.filter { ch -> ch.isDigit() }.take(15) },
                                label = { Text("Phone Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f).testTag("signup_phone_input"),
                                colors = vyoraTextFieldColors()
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = signupPassword,
                            onValueChange = { signupPassword = it.take(128) },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = if (showSignupPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSignupPassword = !showSignupPassword }) {
                                    Icon(
                                        imageVector = if (showSignupPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showSignupPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("signup_password_input"),
                            colors = vyoraTextFieldColors()
                        )
                        if (signupPassword.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { strength / 5f },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(99.dp)),
                                color = when {
                                    strength <= 2 -> MaterialTheme.colorScheme.error
                                    strength <= 4 -> AmberFlare
                                    else -> EmeraldPulse
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Text(
                                text = when {
                                    strength <= 2 -> "Strength: Weak (need 8+, upper, lower, digit, symbol)"
                                    strength <= 4 -> "Strength: Almost there"
                                    else -> "Strength: Strong"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = signupConfirm,
                            onValueChange = { signupConfirm = it.take(128) },
                            label = { Text("Confirm Password") },
                            singleLine = true,
                            visualTransformation = if (showSignupPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input"),
                            colors = vyoraTextFieldColors()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = signupDob,
                            onValueChange = { signupDob = it.filter { ch -> ch.isDigit() || ch == '-' }.take(10) },
                            label = { Text("Date of Birth (YYYY-MM-DD)") },
                            placeholder = { Text("2004-05-20") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            supportingText = {
                                if (ageCheck != null) {
                                    Text(
                                        text = if (ageCheck.first.isValid) {
                                            "Age eligible (${ageCheck.second?.replace('_', ' ')})"
                                        } else {
                                            ageCheck.first.error ?: "Age ineligible"
                                        },
                                        color = if (ageCheck.first.isValid) EmeraldPulse else MaterialTheme.colorScheme.error
                                    )
                                } else {
                                    Text("Must be 13+ years old. Your date of birth is kept private.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("signup_dob_input"),
                            colors = vyoraTextFieldColors()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = termsAccepted,
                                onCheckedChange = { termsAccepted = it },
                                colors = CheckboxDefaults.colors(checkedColor = CyanHighlight),
                                modifier = Modifier.testTag("signup_terms_checkbox")
                            )
                            Text(
                                text = "I accept the VYORA Terms of Service and Privacy Policy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            TextButton(onClick = { legalDialogPrivacy = false }) {
                                Text("View Terms", color = CyanHighlight, style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { legalDialogPrivacy = true }) {
                                Text("View Privacy Policy", color = CyanHighlight, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        VyoraPrimaryButton(
                            text = "Create Account",
                            loading = isBusy,
                            enabled = !isBusy,
                            icon = Icons.Rounded.CheckCircle,
                            onClick = {
                                val userCheck = AuthValidation.validateUsername(signupUsername)
                                val emailCheck = AuthValidation.validateEmail(signupEmail)
                                val e164 = AuthValidation.formatE164(signupCountryCode, signupPhone)
                                val phoneCheck = if (signupPhone.isNotBlank()) AuthValidation.validatePhoneE164(e164) else null
                                val pwCheck = AuthValidation.validatePassword(signupPassword)
                                val matchCheck = AuthValidation.validatePasswordMatch(signupPassword, signupConfirm)
                                val dobCheck = AuthValidation.validateAgeEligibility(signupDob)

                                when {
                                    signupName.trim().length < 2 -> errorMessage = "Enter your full name."
                                    !userCheck.isValid -> errorMessage = userCheck.error
                                    !emailCheck.isValid -> errorMessage = emailCheck.error
                                    phoneCheck != null && !phoneCheck.isValid -> errorMessage = phoneCheck.error
                                    !pwCheck.isValid -> errorMessage = pwCheck.error
                                    !matchCheck.isValid -> errorMessage = matchCheck.error
                                    !dobCheck.first.isValid -> errorMessage = dobCheck.first.error
                                    !termsAccepted -> errorMessage = "Accept the Terms and Privacy Policy to continue."
                                    else -> {
                                        errorMessage = null
                                        infoMessage = null
                                        isBusy = true
                                        scope.launch {
                                            val res = FirebaseAuthService.createAccountWithEmail(
                                                email = signupEmail,
                                                password = signupPassword,
                                                fullName = signupName
                                            )
                                            isBusy = false
                                            res.onSuccess {
                                                onSignupMetaReady(
                                                    PendingSignupMetadata(
                                                        fullName = signupName.trim(),
                                                        username = AuthValidation.normalizeUsername(signupUsername),
                                                        phoneE164 = if (signupPhone.isNotBlank()) e164 else "",
                                                        ageGroup = dobCheck.second ?: "18_PLUS",
                                                        ageVerified = true,
                                                        termsAccepted = true
                                                    )
                                                )
                                                onAuthSuccess()
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Account creation failed."
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("signup_submit_button")
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GoogleSignInButton(
                            label = "Or Create Account with Google",
                            onAuthSuccess = {
                                errorMessage = null
                                onAuthSuccess()
                            },
                            onAuthError = { errorMessage = it },
                            testTag = "signup_google_button"
                        )
                    }

                    AuthMode.RECOVERY -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, tint = CyanHighlight, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Password Recovery", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Enter your email address. If an account is registered, we'll send you a secure password reset link.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = recoveryEmail,
                            onValueChange = { recoveryEmail = it.trim().take(254) },
                            label = { Text("Registered Email") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("recovery_email_input"),
                            colors = vyoraTextFieldColors()
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        VyoraPrimaryButton(
                            text = if (recoveryCooldown > 0) "Resend in ${recoveryCooldown}s" else "Send Reset Link",
                            loading = isBusy,
                            enabled = !isBusy && recoveryCooldown == 0,
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                isBusy = true
                                scope.launch {
                                    val res = FirebaseAuthService.sendPasswordResetEmail(recoveryEmail)
                                    isBusy = false
                                    res.onSuccess { msg ->
                                        recoveryCooldown = AuthValidation.OTP_RESEND_COOLDOWN_SECONDS
                                        infoMessage = "$msg Open only the newest email directly in your browser—older reset links expire automatically."
                                    }.onFailure { err ->
                                        errorMessage = err.localizedMessage
                                    }
                                }
                            },
                            modifier = Modifier.testTag("recovery_submit_button")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                mode = AuthMode.LOGIN
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Back to Login")
                        }
                    }
                }

                infoMessage?.let { message ->
                    Spacer(modifier = Modifier.height(12.dp))
                    VyoraGlassCard(borderColor = CyanHighlight.copy(alpha = 0.5f)) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanHighlight
                        )
                    }
                }

                errorMessage?.let { message ->
                    Spacer(modifier = Modifier.height(12.dp))
                    VyoraErrorState(message = message, title = "Sign-In Notice")
                }

                if (configChecklistVisible) {
                    Spacer(modifier = Modifier.height(12.dp))
                    VyoraGlassCard(borderColor = AmberFlare.copy(alpha = 0.6f)) {
                        Text(
                            text = "SMS Verification Unavailable",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberFlare
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Real SMS codes require SMS authorization and active delivery quota for this app build. Use Email & Password to sign in immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = {
                                configChecklistVisible = false
                                errorMessage = null
                                loginMethod = LoginMethod.EMAIL
                                mode = AuthMode.LOGIN
                            }
                        ) {
                            Text("Switch to Email Login", color = CyanHighlight)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = {
                            errorMessage = null
                            infoMessage = null
                            configChecklistVisible = false
                            if (mode == AuthMode.SIGNUP && signupEmail.isNotBlank()) {
                                loginEmail = signupEmail
                            }
                            mode = if (mode == AuthMode.SIGNUP) AuthMode.LOGIN else AuthMode.SIGNUP
                        },
                        modifier = Modifier.testTag("toggle_auth_mode_button")
                    ) {
                        Text(
                            text = if (mode == AuthMode.SIGNUP) "Have an account? Login" else "New here? Sign Up",
                            color = CyanHighlight
                        )
                    }
                    if (mode != AuthMode.RECOVERY) {
                        TextButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                mode = AuthMode.RECOVERY
                            },
                            modifier = Modifier.testTag("recovery_button")
                        ) {
                            Text(text = "Recover", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    legalDialogPrivacy?.let { isPrivacy ->
        com.example.ui.components.VyoraLegalDialog(
            isPrivacyPolicy = isPrivacy,
            onDismiss = { legalDialogPrivacy = null }
        )
    }
}

@Composable
fun vyoraTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = CyanHighlight,
    unfocusedBorderColor = GlassOutline,
    focusedLabelColor = CyanHighlight,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = CyanHighlight,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
)
