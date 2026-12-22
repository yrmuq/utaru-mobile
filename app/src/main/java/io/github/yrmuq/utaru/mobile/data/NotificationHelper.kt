package io.github.yrmuq.utaru.mobile.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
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
    @Volatile private var lastFirebaseSignature: String = ""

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

    fun showAlert(context: Context, title: String, body: String, project: String = "", chat: String = "", profile: String = "") {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("project", project)
            putExtra("chat", chat)
            putExtra("profile", profile)
        }
        val pi = PendingIntent.getActivity(
            context,
            (project + chat + title).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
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

    fun cacheFcmToken(context: Context, token: String) {
        context.getSharedPreferences("utaru_fcm", Context.MODE_PRIVATE).edit { putString("token", token) }
    }

    fun cachedFcmToken(context: Context): String? =
        context.getSharedPreferences("utaru_fcm", Context.MODE_PRIVATE).getString("token", null)

    suspend fun initFirebaseIfConfigured(context: Context, repo: UtaruRepository) {
        val status = repo.runAuthed { base, tok -> repo.api.mobileStatus(base, tok) } ?: return
        val n = status.second
        if (!n.firebaseConfigured || n.firebaseAppId.isBlank() || n.firebaseApiKey.isBlank() || n.firebaseProjectId.isBlank()) return
        val signature = "${n.firebaseProjectId}|${n.firebaseAppId}|${n.firebaseApiKey}|${n.firebaseSenderId}"
        runCatching {
            val existing = FirebaseApp.getApps(context).firstOrNull { it.name == "utaru_dynamic" }
            if (existing != null && lastFirebaseSignature.isNotEmpty() && lastFirebaseSignature != signature) {
                existing.delete()
            }
            val app = FirebaseApp.getApps(context).firstOrNull { it.name == "utaru_dynamic" }
                ?: FirebaseApp.initializeApp(
                    context,
                    FirebaseOptions.Builder()
                        .setProjectId(n.firebaseProjectId)
                        .setApplicationId(n.firebaseAppId)
                        .setApiKey(n.firebaseApiKey)
                        .setGcmSenderId(n.firebaseSenderId)
                        .build(),
                    "utaru_dynamic",
                )
            lastFirebaseSignature = signature
            app.get(FirebaseMessaging::class.java).token.addOnSuccessListener { token ->
                cacheFcmToken(context, token)
                notifScope.launch {
                    repo.runAuthed { base, authTok ->
                        repo.api.post(base, "auth/devices/push-token", authTok, JSONObject().put("fcmToken", token))
                    }
                }
            }
        }
    }
}
