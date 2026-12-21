package io.github.yrmuq.utaru.mobile.data

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.json.JSONObject

class UtaruFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        NotificationHelper.cacheFcmToken(this, token)
        val store = ServerStore(this)
        val server = store.activeServer() ?: return
        val auth = store.loadToken(server.id) ?: return
        Thread {
            runCatching {
                UtaruApi().post(server.baseUrl, "auth/devices/push-token", auth, JSONObject().put("fcmToken", token))
            }
        }.start()
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: "Utaru"
        val body = message.notification?.body ?: data["body"].orEmpty()
        NotificationHelper.showAlert(
            this,
            title,
            body,
            data["project"].orEmpty(),
            data["chat"].orEmpty(),
            data["profile"].orEmpty(),
        )
    }
}
