package com.bitecoach.app.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives FCM push notifications (e.g. "new price deals found").
 * Extend this to show a notification when deals are discovered by the Cloud Function.
 */
class BiteCoachMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        // TODO: send token to Cloud Function to associate with current user
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // TODO: show local notification for deal alerts
    }
}
