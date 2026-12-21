package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.UtaruException
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UtaruCoreTest {

    @Test
    fun normalizeHttpsOriginAcceptsHttpsAndStripsTrailingSlash() {
        assertEquals("https://utaru.example.com", UtaruUrls.normalizeHttpsOrigin("utaru.example.com/"))
        assertEquals("https://utaru.example.com:8443", UtaruUrls.normalizeHttpsOrigin("https://utaru.example.com:8443/"))
        assertEquals("wss://utaru.example.com", UtaruUrls.toWssOrigin("https://utaru.example.com"))
    }

    @Test(expected = UtaruException::class)
    fun normalizeHttpsOriginRejectsPlainHttp() {
        UtaruUrls.normalizeHttpsOrigin("http://utaru.example.com")
    }

    @Test
    fun fileUrlEncodesSegmentsAndPreservesSlashes() {
        val url = UtaruUrls.fileUrl("https://utaru.example.com", "/shared/public/отчет 2026/result.zip")
        assertNotNull(url)
        assertTrue(url!!.startsWith("https://utaru.example.com/api/v1/files/shared/public/"))
        assertTrue(url.contains("%202026/result.zip"))
        assertFalse(url.contains("+"))
        assertNull(UtaruUrls.fileUrl("https://utaru.example.com", "/shared/private/secret.key"))
    }

    @Test
    fun i18nParsesBomCommentsAndFallback() {
        val raw = "\uFEFF; comment\n1 = Utaru = Utaru\n2 = Hello {name} = Привет, {name}\n"
        val map = I18n.parseCatalog(raw)
        assertEquals("Utaru", map[1])
        assertEquals("Привет, {name}", map[2])
        assertEquals("ru", I18n.resolveLanguage("auto", java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals("en", I18n.resolveLanguage("auto", java.util.Locale.forLanguageTag("de-DE")))
    }

    @Test
    fun jsonParsersHandleCoreV1Payloads() {
        val auth = JsonParsers.parseAuthStatus(
            JSONObject().put("authenticated", false).put("setupRequired", true).put("setupCodeRequired", true),
        )
        assertTrue(auth.setupRequired)
        assertTrue(auth.setupCodeRequired)

        val grant = JsonParsers.parseDeviceGrant(
            JSONObject().put("username", "owner").put(
                "device",
                JSONObject()
                    .put("id", "dev-1")
                    .put("name", "Pixel")
                    .put("platform", "android")
                    .put("token", "utn_abc")
                    .put("expiresAt", 123456L),
            ),
        )
        assertEquals("owner", grant.username)
        assertEquals("utn_abc", grant.token)

        val changes = JsonParsers.parseChanges(
            JSONObject().put("cursor", "c-42").put("reset", false).put("domains", JSONArray().put("projects").put("usage")),
        )
        assertEquals("c-42", changes.cursor)
        assertEquals(listOf("projects", "usage"), changes.domains)

        val usage = JsonParsers.parseUsage(
            JSONObject().put(
                "windows",
                JSONArray().put(JSONObject().put("label", "5h").put("remaining", 82).put("resetAt", 999999L)),
            ).put("availableResets", 2),
        )
        assertEquals(1, usage.windows.size)
        assertEquals(82, usage.windows[0].remaining)
        assertEquals(2, usage.availableResets)

        val packet = JsonParsers.parseChatPacket(
            JSONObject()
                .put("full", true)
                .put("items", JSONArray().put(JSONObject().put("id", "m1").put("role", "assistant").put("text", "OK")))
                .put("scheduled", JSONObject().put("pending", 3).put("missed", 1)),
        )
        assertTrue(packet.full)
        assertEquals(1, packet.items.size)
        assertEquals(3, packet.scheduledPending)
        assertEquals(1, packet.scheduledMissed)
    }
}
