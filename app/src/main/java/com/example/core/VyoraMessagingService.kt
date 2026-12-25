package com.example.core

import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Firebase Cloud Messaging client service.
 * Receives background push payloads once a server-side sender (e.g. Cloud Function)
 * dispatches messages to tokens stored in `user_devices.fcmToken`, and syncs refreshed tokens.
 */
class VyoraMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        val dbId = runCatching { getString(R.string.firestore_database_id) }.getOrNull() ?: return
        serviceScope.launch {
            runCatching {
                val db = FirebaseFirestore.getInstance(dbId)
                val enabled = VyoraNotificationHelper.isPushPreferenceEnabled(applicationContext) &&
                    VyoraNotificationHelper.hasNotificationPermission(applicationContext)
                VyoraNotificationHelper.registerDeviceRecord(
                    context = applicationContext,
                    db = db,
                    uid = uid,
                    enabled = enabled,
                    fcmToken = token
                )
            }.onFailure { err ->
                Log.w("VyoraMessaging", "Token sync skipped: ${err.localizedMessage}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "VYORA"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return
        val alertKey = message.messageId ?: "${System.currentTimeMillis()}"
        VyoraNotificationHelper.showAlert(
            context = applicationContext,
            alertKey = alertKey,
            title = title,
            body = body
        )
    }
}
