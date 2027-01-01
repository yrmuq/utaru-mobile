package io.github.yrmuq.utaru.mobile.data

import io.github.yrmuq.utaru.mobile.data.JsonParsers.optStringOrNull
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

// OkHttp needs the receiving peer to acknowledge the close before onClosed fires.
internal abstract class UtaruSocketListener : WebSocketListener() {
    final override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        webSocket.close(1000, null)
    }
}

internal fun ActiveChatScope.matches(open: ActiveChatScope?) =
    open != null && open.editorKey == editorKey && open.sessionId == sessionId

internal fun serverErrorLabel(code: String): Int? = when (code) {
    "UTR-681" -> 2455
    "UTR-682" -> 2456
    "UTR-690" -> 2457
    "UTR-700" -> 2487
    "UTR-701" -> 2488
    "UTR-702" -> 2477
    "UTR-703" -> 2478
    "UTR-704" -> 2479
    "UTR-705" -> 2480
    "UTR-706" -> 2481
    "UTR-707" -> 2482
    "UTR-708" -> 2483
    "UTR-709" -> 2486
    "UTR-710" -> 2489
    "UTR-711" -> 2490
    "UTR-712" -> 2491
    "UTR-713" -> 2492
    else -> code.takeIf { it.startsWith("UTR-") }?.removePrefix("UTR-")?.toIntOrNull()?.takeIf { it in 630..641 }?.plus(1000)
}

internal fun isAmbiguousSend(error: Exception): Boolean {
    if (error !is UtaruException) return true
    if (error.code == "UTR-690" || error.code == "UTM-009") return false
    return error.code == "UTR-678" || error.status !in 400..499
}

internal fun socketRetryMs(header: String?, fallbackMs: Long): Long =
    maxOf(fallbackMs, (header?.toLongOrNull() ?: 0L).coerceIn(0L, 60L) * 1000L)

internal fun retryRead(status: Int, code: String?): Boolean =
    status == 429 || (status == 503 && code == "UTR-690")

internal fun proxyProblemLabel(kind: String?): Int? = when (kind) {
    "timeout" -> 2444
    "dns" -> 2445
    "tls" -> 2446
    "response" -> 2447
    "network" -> 2448
    else -> null
}

internal fun JSONObject.proxyTestLatency(id: String): Int? {
    val profile = optJSONArray("profiles").toObjectList().firstOrNull { it.optString("id") == id } ?: return null
    if (profile.optBoolean("failed")) return null
    return profile.optInt("latency", -1).takeIf { it >= 0 }
}

internal fun JSONObject.savedProxyProfileId(editingId: String?, previousIds: Set<String>): String? {
    val ids = optJSONArray("profiles").toObjectList().mapNotNull { it.optStringOrNull("id") }.toSet()
    val saved = optStringOrNull("savedId") ?: editingId ?: (ids - previousIds).singleOrNull()
    return saved?.takeIf { it.isNotBlank() && it in ids }
}

internal sealed interface MobileReleaseCheck {
    data object NonePublished : MobileReleaseCheck
    data object Unavailable : MobileReleaseCheck
    data class Published(val version: String, val url: String) : MobileReleaseCheck
}

internal fun mobileReleaseCheck(status: Int, body: String): MobileReleaseCheck {
    if (status == 404) return MobileReleaseCheck.NonePublished
    if (status != 200) return MobileReleaseCheck.Unavailable
    val data = runCatching { JSONObject(body) }.getOrNull() ?: return MobileReleaseCheck.Unavailable
    val tag = data.optStringOrNull("tag_name")?.trim()?.removePrefix("v").orEmpty()
    val url = data.optStringOrNull("html_url")?.trim().orEmpty()
    return if (tag.isNotBlank() && url.startsWith("https://github.com/yrmuq/utaru-mobile/releases/")) {
        MobileReleaseCheck.Published(tag, url)
    } else MobileReleaseCheck.Unavailable
}

// A web-chat-closed packet ends the session. A transport failure alone only disconnects it.
internal fun AppUiState.endChat(sessionId: String, splitPane: Boolean, reason: String?): AppUiState {
    val target = (if (splitPane) split.scope else activeChat)?.takeIf { it.sessionId == sessionId } ?: return this
    val closed = target.copy(sessionId = null)
    return if (splitPane) copy(
        split = split.copy(scope = closed, info = null, connection = "closed", approvals = emptyList(), phase = null),
        error = reason ?: error,
    ) else copy(
        activeChat = closed, chatInfo = null, chatConnection = "closed", chatPhase = null,
        chatApprovals = emptyList(), chatElapsedMs = null, chatTurnId = null, error = reason ?: error,
    )
}
