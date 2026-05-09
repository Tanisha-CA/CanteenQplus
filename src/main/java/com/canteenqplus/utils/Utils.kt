package com.canteenqplus.utils

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

// ─── Constants ───────────────────────────────────────────────────────────────

object Constants {
    const val PREF_KEY_USER_ID = "user_id"
    const val PREF_KEY_USER_NAME = "user_name"
    const val PREF_KEY_IS_ADMIN = "is_admin"
    const val PREF_KEY_DARK_MODE = "dark_mode"

    // Firebase paths
    const val FB_SHOPS = "shops"
    const val FB_USERS = "users"
    const val FB_ACTIVE_TOKENS = "activeTokens"
    const val FB_FCM_MAPPINGS = "fcmMappings"

    // Notification thresholds
    const val NOTIFY_AHEAD_COUNT = 3
}

// ─── Time Formatting ─────────────────────────────────────────────────────────

fun Int.formatWaitTime(): String {
    return when {
        this <= 0 -> "Now!"
        this < 60 -> "$this sec"
        else -> {
            val mins = this / 60
            val secs = this % 60
            if (secs == 0) "$mins min" else "$mins min $secs sec"
        }
    }
}

// ─── Context Extensions ──────────────────────────────────────────────────────

fun Context.toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun Context.toastLong(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}

// ─── Local Notification Helper ───────────────────────────────────────────────

object LocalNotificationHelper {

    fun triggerNearNotification(context: Context, tokensAhead: Int) {
        val title = "Almost your turn! 🔔"
        val body = "Only $tokensAhead tokens ahead. Get ready!"
        showLocalNotification(context, title, body, 1001)
    }

    fun triggerNowNotification(context: Context, tokenId: String) {
        val title = "Your turn NOW! 🍔"
        val body = "Token $tokenId — please proceed to the counter."
        showLocalNotification(context, title, body, 1002)
    }

    private fun showLocalNotification(context: Context, title: String, body: String, id: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val notification = android.app.Notification.Builder(
            context,
            com.canteenqplus.firebase.CanteenQFirebaseMessagingService.CHANNEL_ID
        )
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }
}
