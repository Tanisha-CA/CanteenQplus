package com.canteenqplus.firebase

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.canteenqplus.R
import com.canteenqplus.activities.HomeActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles incoming Firebase Cloud Messaging notifications.
 * Displays local notifications for queue updates.
 */
class CanteenQFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        const val CHANNEL_ID = "canteenq_channel"
        const val CHANNEL_NAME = "CanteenQ+ Alerts"
        const val NOTIFICATION_ID_NEAR = 1001
        const val NOTIFICATION_ID_NOW = 1002
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Update FCM token in Firebase when it refreshes
        val uid = FirebaseRepository.currentUserId
        if (uid != null) {
            CoroutineScope(Dispatchers.IO).launch {
                FirebaseRepository.updateFcmToken(uid, token)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "CanteenQ+ Alert"

        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "Queue update"

        val type = remoteMessage.data["type"] ?: "near"
        val notifId = if (type == "now") NOTIFICATION_ID_NOW else NOTIFICATION_ID_NEAR

        showNotification(title, body, notifId)
    }

    private fun showNotification(title: String, body: String, notifId: Int) {
        createNotificationChannel()

        val intent = Intent(this, HomeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notifId, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Queue alerts from CanteenQ+"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setSound(soundUri, audioAttributes)
            }

            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
