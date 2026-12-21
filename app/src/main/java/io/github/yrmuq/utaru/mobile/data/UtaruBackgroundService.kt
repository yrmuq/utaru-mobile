package io.github.yrmuq.utaru.mobile.data

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.github.yrmuq.utaru.mobile.R
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class UtaruBackgroundService : Service() {
    private var socket: WebSocket? = null
    private val client = OkHttpClient.Builder().pingInterval(25, TimeUnit.SECONDS).build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_SERVICE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notif_service_text))
            .setOngoing(true)
            .build()
        startForeground(1, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val store = ServerStore(this)
        val server = store.activeServer()
        val token = server?.let { store.loadToken(it.id) }
        if (server == null || token.isNullOrBlank() || !store.bgNotifications) {
            stopSelf()
            return START_NOT_STICKY
        }
        socket?.close(1000, "Restart")
        val wsUrl = runCatching { "${UtaruUrls.toWssOrigin(server.baseUrl)}/ws/v1/events" }.getOrNull() ?: return START_NOT_STICKY
        val req = Request.Builder().url(wsUrl).header("Authorization", "Bearer $token").build()
        socket = client.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                    if (o.optString("type") == "notification") {
                        NotificationHelper.showAlert(
                            this@UtaruBackgroundService,
                            o.optString("title").ifBlank { "Utaru" },
                            o.optString("body"),
                            o.optString("project"),
                            o.optString("chat"),
                            o.optString("profile"),
                        )
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (code == 4001) stopSelf()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    // Service stays alive and OS/app reconnect handles backoff.
                }
            },
        )
        return START_STICKY
    }

    override fun onDestroy() {
        socket?.close(1000, "Destroyed")
        socket = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
