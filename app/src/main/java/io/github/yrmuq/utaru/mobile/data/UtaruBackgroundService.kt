package io.github.yrmuq.utaru.mobile.data

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import io.github.yrmuq.utaru.mobile.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class UtaruBackgroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var socket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var backoffMs = 4_000L
    private val client = OkHttpClient.Builder()
        .pingInterval(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_stat_utaru)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notif_service_text))
            .setOngoing(true)
            .build()
        startForeground(1, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        connect()
        return START_STICKY
    }

    private fun connect() {
        reconnectJob?.cancel()
        val store = ServerStore(this)
        val server = store.activeServer()
        val token = server?.let { store.loadToken(it.id) }
        val channel = server?.let { store.notificationChannel(it.id) } ?: "direct"
        val enabled = server?.let { store.notificationsEnabled(it.id) } ?: true
        if (server == null || token.isNullOrBlank() || !NotificationHelper.shouldRunBackgroundService(
                authenticated = true,
                bgNotifications = store.bgNotifications,
                notificationsEnabled = enabled,
                channel = channel,
            )
        ) {
            stopSelf()
            return
        }
        socket?.close(1000, "Restart")
        val wsUrl = runCatching { "${UtaruUrls.toWssOrigin(server.baseUrl)}/ws/v1/events" }.getOrNull() ?: return
        val req = Request.Builder().url(wsUrl).header("Authorization", "Bearer $token").build()
        socket = client.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    backoffMs = 4_000L
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    // Avoid duplicate notifications when main UI events socket is already connected
                    if (UtaruRepository.appEventsActive) return
                    val currentStore = ServerStore(this@UtaruBackgroundService)
                    val currentChannel = currentStore.notificationChannel(server.id)
                    val currentEnabled = currentStore.notificationsEnabled(server.id)
                    if (!NotificationHelper.shouldRunBackgroundService(
                            authenticated = true,
                            bgNotifications = currentStore.bgNotifications,
                            notificationsEnabled = currentEnabled,
                            channel = currentChannel,
                        )
                    ) {
                        stopSelf()
                        return
                    }
                    val o = runCatching { JSONObject(text) }.getOrNull() ?: return
                    if (o.optString("type") == "notification" && NotificationHelper.shouldShowDirectSocketAlert(currentChannel)) {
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
                    else scheduleReconnect()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (response?.code == 401) stopSelf()
                    else scheduleReconnect()
                }
            },
        )
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        val wait = backoffMs
        backoffMs = (backoffMs * 2).coerceAtMost(60_000L)
        reconnectJob = serviceScope.launch {
            delay(wait)
            connect()
        }
    }

    override fun onDestroy() {
        reconnectJob?.cancel()
        socket?.close(1000, "Destroyed")
        socket = null
        serviceScope.cancel()
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
