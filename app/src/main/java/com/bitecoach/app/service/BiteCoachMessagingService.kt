package com.bitecoach.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bitecoach.app.MainActivity
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint

/**
 * Receives FCM push notifications from the Cloud Function price-scraper.
 *
 * Expected message data keys (sent by Cloud Function):
 *   - `type`    : "PRICE_DEAL" (used to route to the correct screen later)
 *   - `title`   : notification title, e.g. "New deals found!"
 *   - `body`    : notification body, e.g. "3 products are cheaper this week."
 *
 * Token refresh: the new FCM token is uploaded to the Cloud Function so the
 * server always has a valid address to push to.
 */
@AndroidEntryPoint
class BiteCoachMessagingService : FirebaseMessagingService() {

    // ── FCM token refresh ─────────────────────────────────────────────────────

    /**
     * Called when FCM rotates the registration token.
     * Sends the new token to the backend so push messages keep working.
     */
    override fun onNewToken(token: String) {
        // TODO (Phase 5.2): POST token to Cloud Function endpoint
        //   e.g. retrofit.updateFcmToken(userId, token)
        // Keeping this as a TODO intentionally — requires the Phase 5.3
        // REST endpoint to be deployed first.
        super.onNewToken(token)
    }

    // ── Incoming messages ─────────────────────────────────────────────────────

    override fun onMessageReceived(message: RemoteMessage) {
        // Handle both notification-only and data-only messages
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "BiteCoach"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "New price deals are available."

        ensureNotificationChannel()
        showNotification(title, body)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun ensureNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Price Deals",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Weekly price deal alerts from BiteCoach"
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private fun showNotification(title: String, body: String) {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // replace with app icon in production
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        with(NotificationManagerCompat.from(this)) {
            // POST_NOTIFICATIONS permission is declared in the manifest (Android 13+)
            try {
                notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                // Permission not granted — notification silently skipped
            }
        }
    }

    companion object {
        private const val CHANNEL_ID       = "price_deals"
        private const val NOTIFICATION_ID  = 1001

        /** Call once at app start to ensure the token is fresh. */
        fun refreshToken() {
            FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                // TODO: upload token to backend (see onNewToken above)
            }
        }
    }
}
