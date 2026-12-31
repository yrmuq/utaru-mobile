package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class FirebaseClientCache(
    val projectId: String,
    val appId: String,
    val apiKey: String,
    val senderId: String,
)

class ServerStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("utaru_store_v1", Context.MODE_PRIVATE)
    private val lock = Any()

    fun listServers(): List<ServerProfile> = synchronized(lock) {
        val raw = prefs.getString("servers", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        List(arr.length()) { i ->
            val o = arr.optJSONObject(i) ?: return@List null
            ServerProfile(
                id = o.optString("id"),
                label = o.optString("label"),
                baseUrl = o.optString("baseUrl"),
                username = o.optString("username"),
                deviceId = o.optString("deviceId"),
                deviceName = o.optString("deviceName"),
                expiresAt = o.optLong("expiresAt"),
                lastCursor = o.optString("lastCursor"),
            )
        }.filterNotNull()
    }

    fun activeServerId(): String? = synchronized(lock) { prefs.getString("active_server", null) }

    fun activeServer(): ServerProfile? = synchronized(lock) {
        val servers = listServers()
        val id = activeServerId()
        servers.firstOrNull { it.id == id } ?: servers.firstOrNull()
    }

    fun setActiveServer(id: String?) = synchronized(lock) {
        prefs.edit { putString("active_server", id) }
    }

    private fun writeServersLocked(list: List<ServerProfile>, activeId: String? = activeServerId()) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("label", item.label)
                put("baseUrl", item.baseUrl)
                put("username", item.username)
                put("deviceId", item.deviceId)
                put("deviceName", item.deviceName)
                put("expiresAt", item.expiresAt)
                put("lastCursor", item.lastCursor)
            })
        }
        prefs.edit {
            putString("servers", arr.toString())
            if (activeId != null) putString("active_server", activeId)
            else remove("active_server")
        }
    }

    fun upsertServer(profile: ServerProfile) = synchronized(lock) {
        val existing = listServers()
        val idx = existing.indexOfFirst { it.id == profile.id }
        val next = if (idx >= 0) {
            existing.toMutableList().apply { set(idx, profile) }
        } else {
            existing + profile
        }
        writeServersLocked(next, activeServerId() ?: profile.id)
    }

    fun removeServer(id: String) = synchronized(lock) {
        val next = listServers().filterNot { it.id == id }
        val nextActive = if (activeServerId() == id) next.firstOrNull()?.id else activeServerId()
        writeServersLocked(next, nextActive)
        prefs.edit {
            remove("tok_$id")
            remove("notif_channel_$id")
            remove("notif_enabled_$id")
            remove("fcm_client_$id")
            remove("cached_appearance_$id")
        }
    }

    fun newServerId(): String = UUID.randomUUID().toString()

    fun saveToken(serverId: String, token: String) = synchronized(lock) {
        val encrypted = KeystoreCipher.encrypt(token)
        prefs.edit { putString("tok_$serverId", encrypted) }
    }

    fun loadToken(serverId: String): String? = synchronized(lock) {
        val encrypted = prefs.getString("tok_$serverId", null) ?: return null
        KeystoreCipher.decrypt(encrypted)
    }

    fun clearToken(serverId: String) = synchronized(lock) {
        prefs.edit { remove("tok_$serverId") }
    }

    fun updateCursor(serverId: String, cursor: String): Unit = synchronized(lock) {
        val existing = listServers()
        val idx = existing.indexOfFirst { it.id == serverId }
        if (idx < 0) return
        val updated = existing.toMutableList().apply { set(idx, existing[idx].copy(lastCursor = cursor)) }
        writeServersLocked(updated, activeServerId())
    }

    var language: String
        get() = prefs.getString("language", "auto") ?: "auto"
        set(value) = prefs.edit { putString("language", value) }

    var theme: String
        get() = prefs.getString("theme", "dark") ?: "dark"
        set(value) = prefs.edit { putString("theme", value) }

    var syncDeviceTheme: Boolean
        get() = prefs.getBoolean("sync_device_theme", false)
        set(value) = prefs.edit { putBoolean("sync_device_theme", value) }

    var themeLight: String
        get() = prefs.getString("theme_light", "light") ?: "light"
        set(value) = prefs.edit { putString("theme_light", value) }

    var themeDark: String
        get() = prefs.getString("theme_dark", "dark") ?: "dark"
        set(value) = prefs.edit { putString("theme_dark", value) }

    var materialYou: Boolean
        get() = prefs.getBoolean("material_you", false)
        set(value) = prefs.edit { putBoolean("material_you", value) }

    var subagentDays: Int
        get() = prefs.getInt("subagent_days", 2)
        set(value) = prefs.edit { putInt("subagent_days", value) }

    var soundNotificationsEnabled: Boolean
        get() = prefs.getBoolean("sound_notifications_enabled", true)
        set(value) = prefs.edit { putBoolean("sound_notifications_enabled", value) }

    var soundWorkDone: String
        get() = prefs.getString("sound_work_done", "notifications/done/chime.wav") ?: "notifications/done/chime.wav"
        set(value) = prefs.edit { putString("sound_work_done", value) }

    var soundWorkDoneVolume: Int
        get() = prefs.getInt("sound_work_done_volume", 70).coerceIn(0, 100)
        set(value) = prefs.edit { putInt("sound_work_done_volume", value.coerceIn(0, 100)) }

    var soundNeedsInput: String
        get() = prefs.getString("sound_needs_input", "notifications/attention/bell.wav") ?: "notifications/attention/bell.wav"
        set(value) = prefs.edit { putString("sound_needs_input", value) }

    var soundNeedsInputVolume: Int
        get() = prefs.getInt("sound_needs_input_volume", 70).coerceIn(0, 100)
        set(value) = prefs.edit { putInt("sound_needs_input_volume", value.coerceIn(0, 100)) }

    var soundTaskError: String
        get() = prefs.getString("sound_task_error", "notifications/error/error.wav") ?: "notifications/error/error.wav"
        set(value) = prefs.edit { putString("sound_task_error", value) }

    var soundTaskErrorVolume: Int
        get() = prefs.getInt("sound_task_error_volume", 70).coerceIn(0, 100)
        set(value) = prefs.edit { putInt("sound_task_error_volume", value.coerceIn(0, 100)) }

    var chatFont: String
        get() = prefs.getString("chat_font", "System") ?: "System"
        set(value) = prefs.edit { putString("chat_font", value) }

    var chatFontSize: Int
        get() = prefs.getInt("chat_font_size", 15).coerceIn(10, 26)
        set(value) = prefs.edit { putInt("chat_font_size", value.coerceIn(10, 26)) }

    var chatDensity: String
        get() = prefs.getString("density", "compact") ?: "compact"
        set(value) = prefs.edit { putString("density", value) }

    var botLayout: String
        get() = prefs.getString("bot_layout", "horizontal") ?: "horizontal"
        set(value) = prefs.edit { putString("bot_layout", value) }

    var sidebarWidthDp: Int
        get() = prefs.getInt("sidebar_width_dp", 300).coerceIn(220, 480)
        set(value) = prefs.edit { putInt("sidebar_width_dp", value.coerceIn(220, 480)) }

    var splitRatio: Float
        get() = prefs.getFloat("split_ratio", 0.44f).coerceIn(0.28f, 0.70f)
        set(value) = prefs.edit { putFloat("split_ratio", value.coerceIn(0.28f, 0.70f)) }

    var biometricLock: Boolean
        get() = prefs.getBoolean("biometric_lock", false)
        set(value) = prefs.edit { putBoolean("biometric_lock", value) }

    var showAllChats: Boolean
        get() = prefs.getBoolean("show_all_chats", false)
        set(value) = prefs.edit { putBoolean("show_all_chats", value) }

    var bgNotifications: Boolean
        get() = prefs.getBoolean("bg_notifications", true)
        set(value) = prefs.edit { putBoolean("bg_notifications", value) }

    fun notificationChannel(serverId: String): String = synchronized(lock) {
        prefs.getString("notif_channel_$serverId", "direct") ?: "direct"
    }

    fun setNotificationChannel(serverId: String, channel: String) = synchronized(lock) {
        prefs.edit { putString("notif_channel_$serverId", channel.ifBlank { "direct" }) }
    }

    fun notificationsEnabled(serverId: String): Boolean = synchronized(lock) {
        prefs.getBoolean("notif_enabled_$serverId", true)
    }

    fun setNotificationsEnabled(serverId: String, enabled: Boolean) = synchronized(lock) {
        prefs.edit { putBoolean("notif_enabled_$serverId", enabled) }
    }

    fun saveFirebaseClientConfig(serverId: String, projectId: String, appId: String, apiKey: String, senderId: String) = synchronized(lock) {
        val o = JSONObject()
            .put("projectId", projectId)
            .put("appId", appId)
            .put("apiKey", apiKey)
            .put("senderId", senderId)
        prefs.edit { putString("fcm_client_$serverId", o.toString()) }
    }

    fun loadFirebaseClientConfig(serverId: String): FirebaseClientCache? = synchronized(lock) {
        val raw = prefs.getString("fcm_client_$serverId", null) ?: return null
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val projectId = o.optString("projectId")
        val appId = o.optString("appId")
        val apiKey = o.optString("apiKey")
        val senderId = o.optString("senderId")
        if (projectId.isBlank() || appId.isBlank() || apiKey.isBlank()) null
        else FirebaseClientCache(projectId, appId, apiKey, senderId)
    }

    var collapsedAccounts: Set<String>
        get() = prefs.getStringSet("collapsed_accounts", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit { putStringSet("collapsed_accounts", value) }

    var collapsedLists: Set<String>
        get() = prefs.getStringSet("collapsed_lists", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit { putStringSet("collapsed_lists", value) }

    var expandedProjects: Set<String>
        get() = prefs.getStringSet("expanded_projects", emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit { putStringSet("expanded_projects", value) }

    var cachedAppearanceJson: String?
        get() = prefs.getString("cached_appearance_${activeServerId()}", null)
        set(value) = prefs.edit {
            if (value == null) remove("cached_appearance_${activeServerId()}") else putString("cached_appearance_${activeServerId()}", value)
        }

    var devMetricsJson: String?
        get() = prefs.getString("dev_metrics_v1", null)
        set(value) = prefs.edit {
            if (value == null) remove("dev_metrics_v1") else putString("dev_metrics_v1", value)
        }

    var devModeUnlocked: Boolean
        get() = prefs.getBoolean("dev_mode_unlocked", false)
        set(value) = prefs.edit { putBoolean("dev_mode_unlocked", value) }

    var showAccountProvider: Boolean
        get() = prefs.getBoolean("show_account_provider", false)
        set(value) = prefs.edit { putBoolean("show_account_provider", value) }

    var showAccountSideAccent: Boolean
        get() = prefs.getBoolean("dev_account_side_accent", true)
        set(value) = prefs.edit { putBoolean("dev_account_side_accent", value) }

    var botsCollapsed: Boolean
        get() = prefs.getBoolean("bots_collapsed", false)
        set(value) = prefs.edit { putBoolean("bots_collapsed", value) }
}
