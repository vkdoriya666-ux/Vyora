package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

/**
 * Manages Android notification channel creation, runtime permission checks,
 * local system-tray alert dispatch for arriving account notifications,
 * and owner-scoped device registration inside `user_devices`.
 */
object VyoraNotificationHelper {
    const val CHANNEL_ID = "vyora_alerts"
    private const val CHANNEL_NAME = "VYORA Alerts"
    private const val CHANNEL_DESC = "Real-time messages, friend requests, live events, and order updates."
    private const val PREFS_NAME = "vyora_secure_prefs"
    private const val KEY_PUSH_ENABLED = "push_alerts_enabled"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = CHANNEL_DESC
                    enableLights(true)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isPushPreferenceEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_PUSH_ENABLED, true)
    }

    fun setPushPreferenceEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PUSH_ENABLED, enabled)
            .apply()
    }

    fun showAlert(context: Context, alertKey: String, title: String, body: String) {
        if (!hasNotificationPermission(context) || !isPushPreferenceEnabled(context)) return
        createChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alertKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title.ifBlank { "VYORA" })
            .setContentText(body.ifBlank { "You have a new update inside VYORA." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alertKey.hashCode(), notification)
        }
    }

    private fun stableDeviceKey(context: Context): String {
        val raw = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "android_default" }
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
        return hash
    }

    suspend fun registerDeviceRecord(
        context: Context,
        db: FirebaseFirestore,
        uid: String,
        enabled: Boolean,
        fcmToken: String = ""
    ): Result<Unit> = runCatching {
        val deviceDocId = "${uid}_${stableDeviceKey(context)}"
        val payload = mutableMapOf<String, Any>(
            "userId" to uid,
            "notificationsEnabled" to enabled,
            "platform" to "ANDROID",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (fcmToken.isNotBlank()) {
            payload["fcmToken"] = fcmToken.take(512)
        }
        db.collection("user_devices").document(deviceDocId)
            .set(payload, SetOptions.merge())
            .await()
    }

    @Suppress("DEPRECATION")
    suspend fun syncFcmToken(
        context: Context,
        db: FirebaseFirestore,
        uid: String,
        enabled: Boolean
    ): Result<Unit> {
        val token = runCatching {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token.await()
        }.getOrNull().orEmpty()
        return registerDeviceRecord(context, db, uid, enabled, fcmToken = token)
    }
}
