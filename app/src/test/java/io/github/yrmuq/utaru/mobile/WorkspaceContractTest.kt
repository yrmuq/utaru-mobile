package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.ui.shouldRetryAutomatically
import io.github.yrmuq.utaru.mobile.ui.isChatSearchPull
import io.github.yrmuq.utaru.mobile.ui.recentBotChecks
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.ui.BotDraft
import io.github.yrmuq.utaru.mobile.ui.botWorkspaceRequest
import io.github.yrmuq.utaru.mobile.ui.BotGitHubSource
import io.github.yrmuq.utaru.mobile.ui.MonitoredRepository
import io.github.yrmuq.utaru.mobile.ui.clearTaskRequest
import io.github.yrmuq.utaru.mobile.ui.botFlag
import io.github.yrmuq.utaru.mobile.ui.botTaskConfig
import io.github.yrmuq.utaru.mobile.ui.canMessageTask
import io.github.yrmuq.utaru.mobile.ui.canRefreshAt
import io.github.yrmuq.utaru.mobile.ui.notificationTestError
import io.github.yrmuq.utaru.mobile.ui.packageSaveRequest
import io.github.yrmuq.utaru.mobile.ui.packageText
import io.github.yrmuq.utaru.mobile.ui.packageTextEdit
import io.github.yrmuq.utaru.mobile.ui.persistResetConfirmation
import io.github.yrmuq.utaru.mobile.ui.remoteStatusFor
import io.github.yrmuq.utaru.mobile.ui.resetOutcomeLabel
import io.github.yrmuq.utaru.mobile.ui.usageResetSlot
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.nio.charset.Charset
import java.util.Base64

class WorkspaceContractTest {
    private fun file(data: ByteArray) = JSONObject()
        .put("path", "file.txt")
        .put("executable", true)
        .put("data", Base64.getEncoder().encodeToString(data))

    @Test fun legacyFileSurvivesNavigationAndConvertsOnlyAfterOptInAndEdit() {
        val raw = "Привет".toByteArray(Charset.forName("windows-1251"))
        val source = file(raw)
        assertNull(packageText(source))
        assertSame(source, packageTextEdit(source, null, ""))
        val preview = packageText(source, "windows-1251")
        assertEquals("Привет", preview)
        assertSame(source, packageTextEdit(source, preview, "Привет"))
        val edited = packageTextEdit(source, preview, "Привет!")
        assertEquals("Привет!", packageText(edited))
        assertTrue(edited.getBoolean("executable"))
        assertArrayEquals(raw, Base64.getDecoder().decode(source.getString("data")))
    }

    @Test fun packageTextValidatesTheEntireFileAndLeavesOtherEntriesAlone() {
        val header = "a".repeat(9000).toByteArray()
        assertNull(packageText(file(header + 0.toByte())))
        assertNull(packageText(file(header + 0xC0.toByte())))
        assertNull(packageText(JSONObject().put("path", "folder")))
        assertNull(packageText(JSONObject().put("data", "!")))
        val text = "\uFEFFА\r\nБ\r\n"
        val source = file(text.toByteArray())
        assertEquals(text, packageText(source))
        assertSame(source, packageTextEdit(source, packageText(source), text))
    }

    @Test fun packageCopyCannotReplaceAnExistingRevision() {
        val files = listOf(file("edited".toByteArray()))
        val normal = packageSaveRequest("skills", "original", "v1", files)
        val copy = packageSaveRequest("skills", "copy", null, files)
        assertEquals("v1", normal.getString("version"))
        assertFalse(copy.has("version"))
        assertEquals("copy", copy.getString("id"))
        assertEquals("edited", packageText(copy.getJSONArray("files").getJSONObject(0)))
    }

    @Test fun searchRequiresAFirmDownwardPullFromTheTop() {
        for (scale in listOf(1f, 2.75f, 3f)) {
            val threshold = 195f * scale
            assertFalse(isChatSearchPull(false, 0f, threshold * 2, threshold))
            assertFalse(isChatSearchPull(true, 0f, threshold - 1f, threshold))
            assertFalse(isChatSearchPull(true, 0f, -threshold, threshold))
            assertFalse(isChatSearchPull(true, -threshold * 2, threshold, threshold))
            assertTrue(isChatSearchPull(true, 4f, threshold, threshold))
        }
    }

    @Test fun taskListDoesNotAcknowledgeAConversation() {
        val list = botWorkspaceRequest("bot", "old", listing = true)
        assertEquals("settings", list.getString("action"))
        assertFalse(list.has("taskId"))
        val chat = botWorkspaceRequest("bot", "chosen", listing = false)
        assertEquals("read", chat.getString("action"))
        assertEquals("chosen", chat.getString("taskId"))
    }
@Test fun recentBotChecksSkipMissingResultsAndSortNewestFirst() {
    val tasks = (1..5).map { JSONObject().put("checked", it).put("result", "sent") }
    val unchecked = JSONObject().put("checked", 6).put("result", JSONObject.NULL)
    assertEquals(listOf(5L, 4L, 3L), recentBotChecks(tasks + unchecked).map { it.getLong("checked") })
}
    @Test fun taskActionsKeepTheirScopeAndRetryIdentity() {
        val clear = clearTaskRequest("bot", "target")
        assertEquals("clearTask", clear.getString("action"))
        assertEquals("target", clear.getString("taskId"))
        val attempt = BotDraft(" hello ").beginSend()
        val failed = attempt.copy(sending = false, error = "timeout")
        assertEquals(" hello ", failed.text)
        val retry = failed.beginSend().sendRequest("bot", "target")
        assertEquals(attempt.requestId, retry.getString("idempotencyKey"))
        assertEquals("target", retry.getString("taskId"))
        assertEquals("hello", retry.getString("message"))
        assertNotEquals(attempt.requestId, BotDraft("new message").beginSend().requestId)
    }

    @Test fun taskSchedulesCarryExplicitSourceAndNumericDays() {
        for (trigger in listOf("interval", "delay", "schedule", "once")) {
            val task = botTaskConfig(null, trigger, 45, "12:15", "2027-01-03", setOf(6, 0, 3))
            assertEquals("none", task.getString("service"))
            when (trigger) {
                "interval", "delay" -> assertEquals(45, task.getInt("every"))
                "schedule" -> assertEquals("[0,3,6]", task.getJSONArray("days").toString())
                "once" -> assertEquals("2027-01-03", task.getString("date"))
            }
        }
    }

    @Test fun taskRenameRetainsGitHubSettingsAndExcludesServerOwnedFields() {
        val source = JSONObject("""{
            "service":"github","kind":"pulls","events":["opened","merged"],
            "repos":[{"name":"test/repo","comment":"keep"}],"author":"a","branch":"main",
            "filter":"v","ignore":"x","labels":"bug","omitDraft":true,"omitBots":true,
            "prerelease":false,"combine":true,"latest":false,"overrides":{"skills":["review"]}
        }""")
        val existing = JSONObject(source.toString()).put("token", "secret").put("id", "old").put("archived", 0)
        val task = botTaskConfig(existing, "interval", 60, "", "", emptySet())
        source.keys().forEach { key -> assertEquals(key, source.get(key).toString(), task.get(key).toString()) }
        assertFalse(task.has("token") || task.has("id") || task.has("archived"))
    }

    @Test fun editingGitHubSourcePreservesOtherKindsAndTaskOverrides() {
        val existing = JSONObject("""{
            "service":"github","kind":"releases","events":["published"],"filter":"stable",
            "repos":[{"name":"old/project","comment":"was"}],"prerelease":true,
            "overrides":{"instructions":"preserve"},"token":"not a setting"
        }""")
        val initial = BotGitHubSource.read(existing)!!
        assertTrue(initial.valid)
        val pulls = initial.copy(kind = "pulls",
            repositories = listOf(MonitoredRepository("new/project", "updated"), MonitoredRepository("org/second")),
            flags = initial.flags + mapOf("omitDraft" to true, "latest" to true),
            filters = initial.filters + mapOf("branch" to "main", "author" to "ann"),
        ).toggleEvent("opened").toggleEvent("merged")
        val issues = pulls.copy(kind = "issues").toggleEvent("reopened")
        assertEquals(listOf("opened", "reopened"), issues.events)
        assertEquals(listOf("published"), issues.copy(kind = "releases").events)
        val edited = issues.copy(kind = "pulls")
        assertTrue(edited.valid)
        val task = botTaskConfig(existing, "interval", 30, "", "", emptySet(), edited)
        assertEquals("pulls", task.getString("kind"))
        assertEquals("merged", task.getJSONArray("events").getString(0))
        assertEquals(1, task.getJSONArray("events").length())
        val repos = task.getJSONArray("repos")
        assertEquals("updated", repos.getJSONObject(0).getString("comment"))
        assertEquals("org/second", repos.getJSONObject(1).getString("name"))
        assertEquals("main", task.getString("branch"))
        assertEquals("ann", task.getString("author"))
        assertEquals("stable", task.getString("filter"))
        assertTrue(task.getBoolean("omitDraft") && task.getBoolean("latest") && task.getBoolean("prerelease"))
        assertEquals("preserve", task.getJSONObject("overrides").getString("instructions"))
        assertFalse(task.has("token"))
    }

    @Test fun invalidGitHubMonitorChangesCannotBeSubmitted() {
        val source = BotGitHubSource.read(JSONObject("""{
          "service":"github","kind":"issues","events":["opened"],"repos":[{"name":"owner/project"}]
        }"""))!!
        assertTrue(source.valid)
        assertFalse(source.toggleEvent("opened").valid)
        assertFalse(source.toggleEvent("merged").valid)
        assertFalse(source.copy(repositories = emptyList()).valid)
        assertFalse(source.copy(repositories = source.repositories + MonitoredRepository("OWNER/Project")).valid)
        assertFalse(source.copy(repositories = listOf(MonitoredRepository("owner/.."))).valid)
        assertFalse(source.copy(repositories = listOf(MonitoredRepository("owner/a", "x".repeat(2001)))).valid)
        assertFalse(source.copy(filters = mapOf("labels" to "x".repeat(513))).valid)
        assertFalse(source.copy(repositories = List(101) { MonitoredRepository("org/r$it") }).valid)
    }

    @Test fun taskFlagsTreatNumericAndBooleanStatusesConsistently() {
        val active = JSONObject("""{"project":"a","suspended":0,"archived":false,"paused":1}""")
        assertTrue(active.canMessageTask())
        assertTrue(active.botFlag("paused"))
        for (value in listOf(1, true)) {
            assertFalse(JSONObject(active.toString()).put("suspended", value).canMessageTask())
            assertFalse(JSONObject(active.toString()).put("archived", value).canMessageTask())
        }
        assertFalse(active.put("project", JSONObject.NULL).canMessageTask())
    }

    @Test fun missingRemoteInformationIsDifferentFromAnEmptyList() {
        val state = JsonParsers.parseState(JSONObject("""{"remote":[{"project":"a","status":"enabled","url":"https://example.org"}]}"""))
        assertEquals("enabled", state.remoteStatusFor("a"))
        assertEquals("https://example.org", state.remotes["a"]?.url)
        assertEquals("disabled", state.remoteStatusFor("b"))
        assertEquals("unknown", JsonParsers.parseState(JSONObject()).remoteStatusFor("a"))
    }

    @Test fun unavailableUsageHasLastSuccessfulTimestampAndRespectRetryDeadline() {
        val usage = JsonParsers.parseUsage(JSONObject("""{
          "at":200,"lastSuccessAt":100,"unavailable":true,"manualOnly":true,"retryAt":300,
          "windows":[{"remaining":10,"label":"weekly"}]
        }"""))
        assertTrue(usage.stale)
        assertEquals(100L, usage.lastSuccessAt)
        assertFalse(usage.canRefreshAt(299))
        assertTrue(usage.canRefreshAt(300))
        assertFalse(usage.shouldRetryAutomatically(300))
        assertFalse(usage.copy(manualOnly = false).shouldRetryAutomatically(299))
        assertTrue(usage.copy(manualOnly = false).shouldRetryAutomatically(300))
        assertFalse(usage.copy(manualOnly = false, retryAt = null).shouldRetryAutomatically(301))
        assertFalse(usage.copy(retryAt = null).canRefreshAt(301))
        assertTrue(usage.copy(unavailable = false, retryAt = null).canRefreshAt(301))
    }

    @Test fun resetConfirmationSurvivesReopeningAndIsScopedByServerAndProfile() {
        val storage = mutableMapOf<String, String>()
        fun reopen(server: String, profile: String): String? {
            val slot = usageResetSlot(server, profile)
            return persistResetConfirmation(storage[slot]) { storage[slot] = it; true }
        }
        val original = reopen("A", "1")
        assertNotNull(original)
        assertNull(resetOutcomeLabel(null))
        assertNull(resetOutcomeLabel("unknown"))
        assertEquals(original, reopen("A", "1"))
        assertNotEquals(original, reopen("B", "1"))
        assertNotEquals(original, reopen("A", "2"))
        assertNull(persistResetConfirmation(null) { false })
        assertEquals(288, resetOutcomeLabel("alreadyRedeemed"))
        assertEquals(290, resetOutcomeLabel("noCredit"))
        assertEquals(291, resetOutcomeLabel("nothingToReset"))
    }

    @Test fun serverUpdateKeepsNestedReleaseAndCheckStatus() {
        val app = JSONObject("""{"current":"1.0.0","update":{"version":"1.0.1","url":"https://example.org/release"}}""")
        fun status() = JsonParsers.parseState(JSONObject().put("appRelease", app)).appRelease!!
        assertEquals("1.0.1", status().latest)
        assertEquals("https://example.org/release", status().url)
        assertTrue(status().available)
        app.put("update", JSONObject.NULL)
        assertFalse(status().available)
        assertFalse(status().checkFailed)
        app.put("checkFailed", true)
        assertTrue(status().checkFailed)
    }

    @Test fun firebaseTestRequiresConfirmedAcceptance() {
        val result = JSONObject("""{"ok":true,"channel":"firebase"}""")
        assertNotNull(notificationTestError("firebase", result))
        assertNotNull(notificationTestError("firebase", result.put("sent", 0)))
        assertNull(notificationTestError("firebase", result.put("sent", 2)))
        assertNotNull(notificationTestError("direct", result))
        assertNull(notificationTestError("ntfy", JSONObject("""{"ok":true,"channel":"ntfy"}""")))
    }
}
