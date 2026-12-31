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
        val store = ServerStore(this)
        val serverId = store.activeServerId() ?: return
        if (store.notificationChannel(serverId) != "firebase") return
        val config = store.loadFirebaseClientConfig(serverId) ?: return
        val options = runCatching { com.google.firebase.FirebaseApp.getInstance().options }.getOrNull() ?: return
        if (config.projectId != options.projectId || config.appId != options.applicationId) return
        val app = application as? UtaruApplication ?: return
        fcmScope.launch {
            app.repository.runAuthed { base, authTok ->
                if (store.activeServerId() != serverId) return@runAuthed
                app.repository.api.post(base, "auth/devices/push-token", authTok, JSONObject().put("fcmToken", token))
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        NotificationHelper.ensureFirebaseInitializedFromCache(this, ServerStore(this))
        val data = message.data
        val store = ServerStore(this)
        val source = store.listServers().singleOrNull { server ->
            if (!data["deviceId"].isNullOrBlank()) server.deviceId == data["deviceId"]
            else store.loadFirebaseClientConfig(server.id)?.let {
                it.senderId == message.from || it.projectId == data["fcmProjectId"]
            } == true
        }
        if (source != null && (!store.notificationsEnabled(source.id) || store.notificationChannel(source.id) != "firebase")) return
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
            source?.id.orEmpty(),
            data["botId"].orEmpty(),
            data["taskId"].orEmpty(),
        )
    }
}
