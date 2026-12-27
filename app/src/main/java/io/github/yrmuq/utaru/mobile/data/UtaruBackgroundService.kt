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
    @Volatile private var stopped = false
    @Volatile private var socket: WebSocket? = null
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
        try {
            startForeground(1, notification)
        } catch (_: IllegalStateException) {
            // Android can deny a dataSync service after its background budget expires.
            shutDown()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        connect()
        return START_STICKY
    }

    @Synchronized
    private fun connect() {
        if (stopped) return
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
        val wsUrl = runCatching { "${UtaruUrls.toWssOrigin(server.baseUrl)}/ws/v1/events" }.getOrNull() ?: return
        val req = Request.Builder().url(wsUrl).tag(String::class.java, server.id).header("Authorization", "Bearer $token").build()
        val previous = socket
        val last = previous?.request()
        if (last != null && last.tag(String::class.java) == server.id && last.url == req.url &&
            last.header("Authorization") == req.header("Authorization")) return
        socket = null
        previous?.close(1000, "Restart")
        socket = client.newWebSocket(
            req,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (socket === webSocket) backoffMs = 4_000L
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    // Avoid duplicate notifications when main UI events socket is already connected
                    if (socket !== webSocket || UtaruRepository.appEventsActive) return
                    val currentStore = ServerStore(this@UtaruBackgroundService)
                    if (currentStore.activeServerId() != server.id) return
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
                            server.id,
                            o.optString("botId"),
                            o.optString("taskId"),
                        )
                    }
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    disconnected(webSocket, code == 4001)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    disconnected(webSocket, response?.code == 401)
                }
            },
        )
    }

    @Synchronized
    private fun disconnected(webSocket: WebSocket, unauthorized: Boolean) {
        if (stopped || socket !== webSocket) return
        socket = null
        if (unauthorized) {
            shutDown()
            return
        }
        reconnectJob?.cancel()
        val wait = backoffMs
        backoffMs = (backoffMs * 2).coerceAtMost(60_000L)
        reconnectJob = serviceScope.launch {
            delay(wait)
            synchronized(this@UtaruBackgroundService) {
                if (socket == null && reconnectJob === coroutineContext[Job]) connect()
            }
        }
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        shutDown()
    }

    @Synchronized
    private fun shutDown() {
        if (stopped) return
        stopped = true
        reconnectJob?.cancel()
        serviceScope.cancel()
        val previous = socket
        socket = null
        previous?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        shutDown()
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
