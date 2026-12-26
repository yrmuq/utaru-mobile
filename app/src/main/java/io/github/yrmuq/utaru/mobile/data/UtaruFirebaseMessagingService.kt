package io.github.yrmuq.utaru.mobile.data

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import io.github.yrmuq.utaru.mobile.UtaruApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

class UtaruFirebaseMessagingService : FirebaseMessagingService() {
    private val fcmScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        NotificationHelper.ensureFirebaseInitializedFromCache(this, ServerStore(this))
        NotificationHelper.cacheFcmToken(this, token)
        val app = application as? UtaruApplication ?: return
        fcmScope.launch {
            app.repository.runAuthed { base, authTok ->
                app.repository.api.post(base, "auth/devices/push-token", authTok, JSONObject().put("fcmToken", token))
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        NotificationHelper.ensureFirebaseInitializedFromCache(this, ServerStore(this))
        val data = message.data
        val title = data["title"] ?: message.notification?.title ?: "Utaru"
        val body = data["body"] ?: message.notification?.body ?: ""
        if (title.isBlank() && body.isBlank()) return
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
