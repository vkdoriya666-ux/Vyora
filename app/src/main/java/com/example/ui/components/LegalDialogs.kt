package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanHighlight

@Composable
fun VyoraLegalDialog(
    isPrivacyPolicy: Boolean,
    onDismiss: () -> Unit
) {
    val title = if (isPrivacyPolicy) "Privacy Policy" else "Terms of Service"
    val sections = if (isPrivacyPolicy) {
        listOf(
            "Information You Provide" to "We store your display name, username, age-eligibility confirmation, profile interests, worlds, posts, messages, and optional uploaded images or voice notes solely to operate VYORA.",
            "Private Account Data" to "Your email address, phone number, date of birth, and private creations are never displayed on public profiles or shared with other players.",
            "Media & Permissions" to "Image uploads use the system Photo Picker without requesting broad gallery access. Microphone permission is requested only when recording voice notes. Notification permission is optional and controlled in Settings.",
            "Safety & Moderation" to "Reports are reviewed privately by our safety team. You can block users, manage visibility, or permanently delete your account from Settings at any time.",
            "Device Backup Protection" to "Authentication tokens and sensitive local session data are excluded from automated device backups and transfers."
        )
    } else {
        listOf(
            "Eligibility" to "You must meet the minimum age requirement (13+) to create an account and interact inside VYORA social spaces.",
            "Community Conduct" to "Harassment, hate speech, spam, impersonation, scams, and unsafe content are prohibited across profiles, chat, live events, and published worlds.",
            "Virtual Items & Orders" to "Digital credits, memberships, and marketplace items have no real-world cash value. Checkout requests remain pending until verified before any balance or tier update is granted.",
            "User Content" to "You retain ownership of content you create, while granting VYORA a license to display public content you choose to publish inside the app.",
            "Account Termination" to "Violating community safety standards may result in temporary suspension or permanent removal. You may also delete your account directly from Settings."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title, color = Color.White) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                sections.forEach { (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall, color = CyanHighlight)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = CyanHighlight)
            }
        }
    )
}
