package io.github.yrmuq.utaru.mobile.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class ServerStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("utaru_store_v1", Context.MODE_PRIVATE)

    fun listServers(): List<ServerProfile> {
        val raw = prefs.getString("servers", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return List(arr.length()) { i ->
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

    fun activeServerId(): String? = prefs.getString("active_server", null)

    fun activeServer(): ServerProfile? {
        val servers = listServers()
        val id = activeServerId()
        return servers.firstOrNull { it.id == id } ?: servers.firstOrNull()
    }

    fun setActiveServer(id: String?) {
        prefs.edit { putString("active_server", id) }
    }

    fun upsertServer(profile: ServerProfile) {
        val next = listServers().filterNot { it.id == profile.id } + profile
        val arr = JSONArray()
        for (item in next) {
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
            if (activeServerId() == null) putString("active_server", profile.id)
        }
    }

    fun removeServer(id: String) {
        val next = listServers().filterNot { it.id == id }
        val arr = JSONArray()
        for (item in next) {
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
            remove("tok_$id")
            if (activeServerId() == id) putString("active_server", next.firstOrNull()?.id)
        }
    }

    fun newServerId(): String = UUID.randomUUID().toString()

    fun saveToken(serverId: String, token: String) {
        val encrypted = KeystoreCipher.encrypt(token)
        prefs.edit { putString("tok_$serverId", encrypted) }
    }

    fun loadToken(serverId: String): String? {
        val encrypted = prefs.getString("tok_$serverId", null) ?: return null
        return KeystoreCipher.decrypt(encrypted)
    }

    fun clearToken(serverId: String) {
        prefs.edit { remove("tok_$serverId") }
    }

    fun updateCursor(serverId: String, cursor: String) {
        val current = listServers().firstOrNull { it.id == serverId } ?: return
        upsertServer(current.copy(lastCursor = cursor))
    }

    var language: String
        get() = prefs.getString("language", "auto") ?: "auto"
        set(value) = prefs.edit { putString("language", value) }

    var theme: String
        get() = prefs.getString("theme", "auto") ?: "auto"
        set(value) = prefs.edit { putString("theme", value) }

    var chatDensity: String
        get() = prefs.getString("density", "full") ?: "full"
        set(value) = prefs.edit { putString("density", value) }

    var biometricLock: Boolean
        get() = prefs.getBoolean("biometric_lock", false)
        set(value) = prefs.edit { putBoolean("biometric_lock", value) }

    var showAllChats: Boolean
        get() = prefs.getBoolean("show_all_chats", false)
        set(value) = prefs.edit { putBoolean("show_all_chats", value) }

    var bgNotifications: Boolean
        get() = prefs.getBoolean("bg_notifications", true)
        set(value) = prefs.edit { putBoolean("bg_notifications", value) }
}
