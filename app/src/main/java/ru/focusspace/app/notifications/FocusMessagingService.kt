package ru.focusspace.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import ru.focusspace.app.R

/** Firebase Cloud Messaging receiver. Requires a Firebase project and app/google-services.json. */
class FocusMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        // Token can be sent to the authenticated user's backend when cloud sync is configured.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val channelId = "focus_push"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Push-уведомления", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val title = message.notification?.title ?: message.data["title"] ?: "Focus Space"
        val body = message.notification?.body ?: message.data["body"] ?: "Пора вернуться к своим целям"
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title).setContentText(body).setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
