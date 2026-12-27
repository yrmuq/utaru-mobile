package io.github.yrmuq.utaru.mobile.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import io.github.yrmuq.utaru.mobile.BuildConfig
import io.github.yrmuq.utaru.mobile.MainActivity
import io.github.yrmuq.utaru.mobile.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

object NotificationHelper {
    const val CHANNEL_ALERTS = "utaru_alerts"
    const val CHANNEL_SERVICE = "utaru_sync"
    private val notifScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val firebaseInitLock = Any()
    @Volatile private var lastFirebaseSignature: String = ""
    @Volatile private var firebaseInitGen: Long = 0L

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.notif_channel_tasks), NotificationManager.IMPORTANCE_HIGH),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SERVICE, context.getString(R.string.notif_channel_service), NotificationManager.IMPORTANCE_LOW),
        )
    }

    fun showAlert(context: Context, title: String, body: String, project: String = "", chat: String = "", profile: String = "",
                  serverId: String = "", botId: String = "", taskId: String = "") {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("project", project)
            putExtra("chat", chat)
            putExtra("profile", profile)
            putExtra("serverId", serverId)
            putExtra("botId", botId)
            putExtra("taskId", taskId)
            action = "io.github.yrmuq.utaru.mobile.OPEN_ALERT"
        }
        val pi = PendingIntent.getActivity(
            context,
            listOf(serverId, profile, project, chat, botId, taskId).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_utaru)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((System.currentTimeMillis() and 0x7fffffff).toInt(), notification)
    }

    fun selectFirebaseAppId(appId: String, devAppId: String, buildType: String = BuildConfig.BUILD_TYPE): String =
        devAppId.trim().takeIf { it.isNotEmpty() && buildType == "dev" } ?: appId.trim()

    fun shouldRunBackgroundService(
        authenticated: Boolean,
        bgNotifications: Boolean,
        notificationsEnabled: Boolean,
        channel: String,
    ): Boolean = authenticated && bgNotifications && notificationsEnabled && channel == "direct"

    fun shouldShowDirectSocketAlert(channel: String): Boolean = channel == "direct"

    fun syncBackgroundService(context: Context, authenticated: Boolean, store: ServerStore) {
        val server = store.activeServer()
        val token = server?.let { store.loadToken(it.id) }
        val channel = server?.let { store.notificationChannel(it.id) } ?: "direct"
        val enabled = server?.let { store.notificationsEnabled(it.id) } ?: true
        val shouldRun = shouldRunBackgroundService(
            authenticated = authenticated && server != null && !token.isNullOrBlank(),
            bgNotifications = store.bgNotifications,
            notificationsEnabled = enabled,
            channel = channel,
        )
        val intent = Intent(context, UtaruBackgroundService::class.java)
        if (shouldRun) {
            runCatching { ContextCompat.startForegroundService(context, intent) }
        } else {
            runCatching { context.stopService(intent) }
        }
    }

    fun ensureFirebaseInitializedFromCache(context: Context, store: ServerStore) {
        val server = store.activeServer() ?: return
        if (store.notificationChannel(server.id) != "firebase") return
        val cfg = store.loadFirebaseClientConfig(server.id) ?: return
        runCatching {
            val options = FirebaseOptions.Builder()
                .setProjectId(cfg.projectId)
                .setApplicationId(cfg.appId)
                .setApiKey(cfg.apiKey)
                .setGcmSenderId(cfg.senderId)
                .build()
            synchronized(firebaseInitLock) {
                val existingDefault = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                if (existingDefault == null) {
                    FirebaseApp.initializeApp(context.applicationContext, options)
                    lastFirebaseSignature = "${cfg.projectId}|${cfg.appId}|${cfg.apiKey}|${cfg.senderId}"
                }
            }
        }
    }

    suspend fun initFirebaseIfConfigured(
        context: Context,
        repo: UtaruRepository,
        prefetched: AppNotificationSettings? = null,
    ): Boolean {
        val serverId = repo.ui.value.activeServer?.id ?: return false
        val n = prefetched ?: repo.runAuthed { base, tok -> repo.api.mobileStatus(base, tok) }?.second ?: return false
        if (serverId != repo.ui.value.activeServer?.id) return false
        repo.applyNotificationSettings(n)
        val targetAppId = selectFirebaseAppId(n.firebaseAppId, n.firebaseDevAppId)
        if (n.channel != "firebase" || !n.firebaseConfigured || targetAppId.isBlank() || n.firebaseApiKey.isBlank() || n.firebaseProjectId.isBlank()) return true
        repo.store.saveFirebaseClientConfig(serverId, n.firebaseProjectId, targetAppId, n.firebaseApiKey, n.firebaseSenderId)
        val signature = "${n.firebaseProjectId}|$targetAppId|${n.firebaseApiKey}|${n.firebaseSenderId}"
        try {
            val options = FirebaseOptions.Builder()
                .setProjectId(n.firebaseProjectId)
                .setApplicationId(targetAppId)
                .setApiKey(n.firebaseApiKey)
                .setGcmSenderId(n.firebaseSenderId)
                .build()
            val (app, initGen) = synchronized(firebaseInitLock) {
                val existingDefault = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
                val sameOptions = existingDefault != null &&
                    existingDefault.options.projectId == n.firebaseProjectId &&
                    existingDefault.options.applicationId == targetAppId &&
                    existingDefault.options.apiKey == n.firebaseApiKey &&
                    existingDefault.options.gcmSenderId == n.firebaseSenderId
                val resolved = when {
                    existingDefault == null -> FirebaseApp.initializeApp(context.applicationContext, options)
                    sameOptions -> existingDefault
                    else -> {
                        firebaseInitGen += 1L
                        existingDefault.delete()
                        FirebaseApp.initializeApp(context.applicationContext, options)
                    }
                }
                lastFirebaseSignature = signature
                resolved to firebaseInitGen
            }
            app.get(FirebaseMessaging::class.java).token
                .addOnSuccessListener { token ->
                    if (initGen != firebaseInitGen || serverId != repo.ui.value.activeServer?.id) return@addOnSuccessListener
                    notifScope.launch {
                        repo.runAuthed { base, authTok ->
                            if (serverId != repo.ui.value.activeServer?.id) return@runAuthed
                            repo.api.post(base, "auth/devices/push-token", authTok, JSONObject().put("fcmToken", token))
                        }
                    }
                }
                .addOnFailureListener { err ->
                    if (initGen != firebaseInitGen || serverId != repo.ui.value.activeServer?.id) return@addOnFailureListener
                    repo.setError("UTM-016: ${err.message ?: "Firebase registration failed"}")
                }
            return true
        } catch (err: Throwable) {
            repo.setError("UTM-016: ${err.message ?: "Firebase initialization failed"}")
            return false
        }
    }
}
