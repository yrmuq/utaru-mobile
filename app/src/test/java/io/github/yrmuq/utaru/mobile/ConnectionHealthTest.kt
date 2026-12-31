package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.data.*
import okhttp3.Request
import okhttp3.WebSocket
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class ConnectionHealthTest {
    @Test fun selectedProxyMetricsComeFromTheMatchingServerProfile() {
        val profiles = JSONArray().put(JSONObject().put("id", "other").put("latency", 20))
            .put(JSONObject().put("id", "chosen").put("latency", 81).put("sub", JSONObject.NULL))
            .put(JSONObject().put("id", "failed").put("latency", 35).put("failed", true))
        val response = JSONObject().put("profiles", profiles).put("latency", 600)
        assertEquals(81, response.proxyTestLatency("chosen"))
        assertNull(response.proxyTestLatency("failed"))
        assertNull(response.proxyTestLatency("missing"))
    }

    @Test fun proxySaveCannotConnectAnUnrelatedConcurrentProfile() {
        val profiles = JSONArray().put(JSONObject().put("id", "one")).put(JSONObject().put("id", "two"))
        val response = JSONObject().put("profiles", profiles)
        assertEquals("two", response.savedProxyProfileId(null, setOf("one")))
        assertEquals("one", response.savedProxyProfileId("one", setOf("one", "two")))
        profiles.put(JSONObject().put("id", "other"))
        assertNull(response.savedProxyProfileId(null, setOf("one")))
        response.put("savedId", "two")
        assertEquals("two", response.savedProxyProfileId(null, setOf("one")))
        response.put("savedId", "missing")
        assertNull(response.savedProxyProfileId(null, setOf("one")))
    }

    @Test fun serverErrorCodesAreIndependentOfSettingsAndNetworkLabels() {
        assertEquals(1636, serverErrorLabel("UTR-636"))
        assertEquals(2455, serverErrorLabel("UTR-681"))
        assertEquals(2456, serverErrorLabel("UTR-682"))
        assertEquals(2457, serverErrorLabel("UTR-690"))
        assertNull(serverErrorLabel("UTM-636"))
        assertEquals((2444..2448).toList(), listOf("timeout", "dns", "tls", "response", "network").map(::proxyProblemLabel))
        assertNull(proxyProblemLabel("unknown"))
    }

    @Test fun startupResponseIsRetryableForReadsAndDefinitiveForSends() {
        assertTrue(retryRead(503, "UTR-690"))
        assertTrue(retryRead(429, null))
        assertFalse(retryRead(503, "UTR-681"))
        assertFalse(retryRead(401, null))
        assertEquals(5_000L, socketRetryMs("5", 1_400L))
        assertEquals(4_000L, socketRetryMs("invalid", 4_000L))
        assertEquals(60_000L, socketRetryMs(Long.MAX_VALUE.toString(), 4_000L))
        assertFalse(isAmbiguousSend(UtaruException("UTR-690", "Starting", 503)))
        assertTrue(isAmbiguousSend(UtaruException("HTTP-503", "Unknown", 503)))
        assertTrue(isAmbiguousSend(UtaruException("UTR-678", "Duplicate", 409)))
        assertTrue(isAmbiguousSend(IOException("Disconnected")))
    }

    @Test fun githubOutageDoesNotLookLikeAnEmptyOrCurrentReleaseList() {
        val release = JSONObject().put("tag_name", "v0.2.0").put("html_url", "https://github.com/yrmuq/utaru-mobile/releases/tag/v0.2.0")
        assertEquals("0.2.0", (mobileReleaseCheck(200, release.toString()) as MobileReleaseCheck.Published).version)
        assertSame(MobileReleaseCheck.NonePublished, mobileReleaseCheck(404, ""))
        for (code in listOf(401, 403, 429, 500, 503)) assertSame(MobileReleaseCheck.Unavailable, mobileReleaseCheck(code, ""))
        assertSame(MobileReleaseCheck.Unavailable, mobileReleaseCheck(200, "{}"))
        assertSame(MobileReleaseCheck.Unavailable, mobileReleaseCheck(200, release.put("html_url", "https://example.com").toString()))
    }

    @Test fun activeAndSplitServerClosuresKeepTheEditorButCannotTriggerAReopen() {
        val a = ActiveChatScope("owner", "project", "saved", "live")
        val b = ActiveChatScope("owner", "other", "saved2", "second")
        val state = AppUiState(activeChat = a, split = SplitChatState(scope = b))
        val closed = state.endChat("live", false, "end")
        assertNull(closed.activeChat?.sessionId)
        assertNull(state.endChat("live", false, null).error)
        assertEquals(a.editorKey, closed.activeChat?.editorKey)
        assertEquals("closed", closed.chatConnection)
        assertSame(state.split, closed.split)
        assertFalse(a.matches(closed.activeChat))
        assertFalse(a.matches(a.copy(sessionId = "reconnected")))
        assertFalse(a.matches(a.copy(editorKey = "another editor")))
        val split = state.endChat("second", true, "end")
        assertEquals("closed", split.split.connection)
        assertNull(split.split.scope?.sessionId)
        assertEquals(b.editorKey, split.split.scope?.editorKey)
        assertSame(a, split.activeChat)
        assertSame(state, state.endChat("previous", true, "late"))
    }

    @Test fun peerShutdownReceivesAWebSocketAcknowledgement() {
        var reply: Int? = null
        val socket = object : WebSocket {
            override fun request(): Request = error("unused")
            override fun queueSize() = 0L
            override fun send(text: String) = false
            override fun send(bytes: ByteString) = false
            override fun close(code: Int, reason: String?): Boolean { reply = code; return true }
            override fun cancel() = Unit
        }
        val listener = object : UtaruSocketListener() {}
        listener.onClosing(socket, 4001, "Session expired")
        assertEquals(1000, reply)
    }
}
