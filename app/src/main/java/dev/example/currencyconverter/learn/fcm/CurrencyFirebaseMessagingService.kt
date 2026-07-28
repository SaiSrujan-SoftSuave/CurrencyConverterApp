package dev.example.currencyconverter.learn.fcm

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Entry point for Firebase Cloud Messaging.
 *
 * The system starts this service (registered in AndroidManifest.xml) to deliver:
 *  - [onNewToken]: the device's registration token — send it to YOUR backend so the server can
 *    target this device. It rotates, so never cache it permanently.
 *  - [onMessageReceived]: an incoming push. Called for **data** messages always, and for
 *    **notification** messages only while the app is in the foreground. (When the app is
 *    backgrounded, notification messages are drawn by the system tray, not this callback.)
 */
class CurrencyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")
        // TODO in a real app: POST this token to your server (associate with the logged-in user).
        // sendTokenToServer(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        // A message can carry a notification payload, a data payload, or both.
        val title = message.notification?.title
            ?: message.data["title"]
            ?: "Currency update"
        val body = message.notification?.body
            ?: message.data["body"]
            ?: "You have a new rate alert."

        Log.d(TAG, "Message received. data=${message.data}, notification=${message.notification}")
        NotificationHelper.showNotification(this, title, body)
    }

    companion object {
        private const val TAG = "CurrencyFCM"
    }
}
