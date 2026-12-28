package com.example.data.fcm

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.core.util.FcmTokenRepositoryProvider
import com.example.core.util.NotificationChannelHelper
import com.example.domain.model.NotificationPayload
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class VoidFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "VoidFcmService"
        const val EXTRA_DESTINATION = "EXTRA_DESTINATION"
        const val EXTRA_NOTIFICATION_ID = "EXTRA_NOTIFICATION_ID"
        const val EXTRA_TARGET_ID = "EXTRA_TARGET_ID"
        const val EXTRA_TYPE = "EXTRA_TYPE"
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token generated: $token")
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid
        if (!currentUid.isNullOrBlank()) {
            serviceScope.launch {
                FcmTokenRepositoryProvider.instance.registerToken(currentUid, token)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM message received from: ${remoteMessage.from}")

        // Check user's push notification preference in VOID settings
        val pushEnabled = com.example.data.settings.NotificationPreferences.getInstance(this).arePushNotificationsEnabled
        if (!pushEnabled) {
            Log.d(TAG, "Push notifications disabled in VOID settings; suppressing display.")
            return
        }

        // Ensure notification channel exists
        NotificationChannelHelper.createNotificationChannel(this)

        val payload = NotificationPayload.fromData(remoteMessage.data)
        val title = payload.title?.ifBlank { null }
            ?: remoteMessage.notification?.title?.ifBlank { null }
            ?: "VOID"

        val body = remoteMessage.notification?.body?.ifBlank { null }
            ?: payload.getDisplayText()

        val destination = payload.getDeepLinkDestination()

        showAndroidNotification(
            title = title,
            body = body,
            destination = destination,
            payload = payload
        )
    }

    private fun showAndroidNotification(
        title: String,
        body: String,
        destination: String?,
        payload: NotificationPayload
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!destination.isNullOrBlank()) {
                putExtra(EXTRA_DESTINATION, destination)
            }
            putExtra(EXTRA_NOTIFICATION_ID, payload.notificationId)
            putExtra(EXTRA_TARGET_ID, payload.targetId)
            putExtra(EXTRA_TYPE, payload.type?.name)
        }

        val uniqueKey = payload.notificationId
            ?: payload.targetId
            ?: System.currentTimeMillis().toString()
        val requestCode = uniqueKey.hashCode()

        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, NotificationChannelHelper.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU
        ) {
            NotificationManagerCompat.from(this).notify(requestCode, notification)
        } else {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted. Notification suppressed.")
        }
    }
}
