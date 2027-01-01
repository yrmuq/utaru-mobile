package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.ui.sideQuestionText
import io.github.yrmuq.utaru.mobile.data.*
import okhttp3.MediaType.Companion.toMediaType
import okio.Buffer
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant

class ChatDeliveryTest {
    @Test fun bareSideCommandOpensAnEditorWithoutStartingAChat() {
        assertEquals("", sideQuestionText(" /btw  "))
        assertEquals("one\ntwo", sideQuestionText("/BTW\tone\ntwo"))
        assertNull(sideQuestionText("/btwletters"))
        assertNull(sideQuestionText("regular /btw message"))
    }

    @Test fun ambiguousSendRetainsIdentityUntilConfirmed() {
        val attempts = PromptAttempts()
        val files = listOf(AttachmentDraft("a.txt", "text", "text/plain", "one"))
        val action = promptFingerprint("hello", files, emptyList(), true, 3)
        val initial = attempts.begin("server/project/chat", action)
        assertEquals(initial, attempts.begin("server/project/chat", action))
        assertNotEquals(initial, attempts.begin("other/project/chat", action))
        assertNotEquals(action, promptFingerprint("hello", files, emptyList(), false, 3))
        assertNotEquals(action, promptFingerprint("hello", files, emptyList(), true, 4))
        assertNotEquals(action, promptFingerprint("hello", emptyList(), emptyList(), true, 3))
        attempts.finish("server/project/chat", initial)
        assertNotEquals(initial, attempts.begin("server/project/chat", action))
    }

    @Test fun laterEditsAlwaysOutrankDraftAcknowledgements() {
        val sent = SyncedDraft("p/project/new", "first", listOf("a"), 50L)
        val next = sent.edited("second", listOf("b"), now = 15L)
        val clear = sent.acknowledge(50L, "first", listOf("a"))!!
        assertEquals(51L, clear.updatedAt)
        assertTrue(next.updatedAt > clear.updatedAt)
        assertNull(next.acknowledge(50L, "first", listOf("a")))
        assertNull(sent.acknowledge(50L, "first", emptyList()))
        assertEquals(DraftSync.UPLOAD, decideDraftSync(next, next, clear))
        assertEquals(DraftSync.UPLOAD, decideDraftSync(clear, clear, sent))
    }

    @Test fun remoteReadCannotReplaceAnEditOrReuseItsTimestamp() {
        val start = SyncedDraft("p/project/c", "A", updatedAt = 3)
        val remote = start.edited("B", listOf("path"), 100L)
        assertEquals(DraftSync.ACCEPT, decideDraftSync(start, start, remote))
        val current = start.edited("C", emptyList(), 40L)
        assertEquals(DraftSync.KEEP, decideDraftSync(start, current, remote))
        assertEquals(DraftSync.KEEP, decideDraftSync(start, current, start))
    }

    @Test fun newChatKeepsEditorAndDraftOwnership() {
        val opening = ActiveChatScope("p", "project", null)
        val attached = opening.copy(chatId = "chat", sessionId = "session")
        assertEquals(opening.editorKey, attached.editorKey)
        assertNull(attached.draftChatId)
        val body = promptBody("session", "message", emptyList(), emptyList(), true, 123, attached.draftChatId == null)
        assertEquals("new", body.getString("draftChat"))
        assertEquals(123L, body.getLong("draftUpdatedAt"))
        assertTrue(body.getBoolean("queue"))
        val split = promptBody("session", "message", emptyList(), emptyList(), false, null, false)
        assertFalse(split.has("draftUpdatedAt"))
        assertFalse(split.has("draftChat"))
        assertFalse(split.has("queue"))
    }

    @Test fun oldSummaryOptionsAreIgnoredWithoutLosingReasoningEffort() {
        val options = JSONObject().put("current", "detailed")
            .put("values", JSONArray().put(JSONObject().put("id", "detailed")))
        val saved = JSONObject().put("summary", options)
            .put("model", JSONObject().put("current", "gpt-test").put("values", JSONArray().put(JSONObject().put("id", "gpt-test"))))
            .put("effort", JSONObject().put("current", "high").put("values", JSONArray().put(JSONObject().put("id", "high"))))
        val cached = JsonParsers.parseChatSettings(saved)
        val merged = requireNotNull(JsonParsers.mergeChatSettings(cached, ChatSettings()))
        assertFalse(JsonParsers.serializeChatSettings(merged).has("summary"))
        assertEquals("gpt-test", merged.modelCurrent)
        assertEquals("high", merged.effortCurrent)
        assertEquals("high", merged.efforts.single().id)
    }

    @Test fun historyAcceptsServerCursorsAndCachedBooleanFlags() {
        for (marker in listOf("cursor-1", "buffered", "older", true)) {
            val parsed = JsonParsers.parseChatSettings(JSONObject().put("history", marker))
            assertTrue(parsed.history)
            assertTrue(JsonParsers.parseChatSettings(JsonParsers.serializeChatSettings(parsed)).history)
        }
        for (marker in listOf("", false, JSONObject.NULL)) {
            assertFalse(JsonParsers.parseChatSettings(JSONObject().put("history", marker)).history)
        }
    }

    @Test fun editAndForkUseTheirOwnServerMarkers() {
        val msg = JsonParsers.parseChatMessage(JSONObject("""{"id":"a","turnId":"t","editTurn":"t","forkTurn":"f"}"""))
        assertTrue(msg.editTurn)
        assertEquals("f", msg.forkTurn)
        val plain = JsonParsers.parseChatMessage(JSONObject("""{"id":"a","turnId":"t"}"""))
        assertFalse(plain.editTurn)
        assertNull(plain.forkTurn)
    }

    @Test fun queueEditorExtractsSkillPathsWithoutStringifyingObjects() {
        val response = JSONObject("""{"skills":[{"name":"build","path":"tools/build"},"old/path",{}]}""")
        assertEquals(listOf("tools/build", "old/path"), JsonParsers.skillPaths(response))
    }

    @Test fun scheduleTextEditKeepsServerDayAndClearsAllAssets() {
        val runAt = Instant.parse("2028-04-04T12:15:00Z").toEpochMilli()
        val record = JSONObject("""{"id":"item","runAt":$runAt,"wall":{"hour":15,"minute":15}}""")
        val response = JsonParsers.parseScheduleResponse(JSONObject().put("items", JSONArray().put(record)).put("timezone", "Europe/Moscow"))
        val item = response.items.single()
        assertEquals(15 to 15, item.wallClock("UTC"))
        assertEquals(15 to 15, item.copy(wallHour = null, wallMinute = null).wallClock(response.timezone))
        val scope = ActiveChatScope("p", "project", "c")
        val edit = scope.scheduleBody().put("kind", "time").put("hour", 15).put("minute", 15)
            .applyScheduleEdit(item, response.timezone, emptyList(), emptyList())
        assertEquals(runAt, edit.getLong("originalRunAt"))
        assertEquals("p", edit.getString("profile"))
        assertEquals("project", edit.getString("project"))
        assertEquals("c", edit.getString("chat"))
        assertEquals("item", edit.getString("id"))
        assertEquals(0, edit.getJSONArray("files").length())
        assertEquals(0, edit.getJSONArray("skills").length())
        val changed = scope.scheduleBody().put("kind", "time").put("hour", 16).put("minute", 15)
            .applyScheduleEdit(item, response.timezone, emptyList(), emptyList())
        assertFalse(changed.has("originalRunAt"))
    }

    @Test fun unknownChatCannotCreateSessionsThroughLinks() {
        val state = StateSnapshot(
            profiles = listOf(ProfileItem("p", "profile", "codex")),
            projects = listOf(ProjectItem("project", chats = listOf(ChatItem("c", "p", "title")))),
            bots = JsonParsers.parseState(JSONObject("""{"bots":[{"id":"b","title":"bot","tabs":["t"]}]}""")).bots,
        )
        val target = NotificationTarget("s", "p", "project", "c")
        assertTrue(target.existsIn(state))
        assertFalse(target.copy(chat = "new").existsIn(state))
        assertFalse(target.copy(project = "elsewhere").existsIn(state))
        assertFalse(target.copy(profile = "other").existsIn(state))
        assertFalse(target.copy(chat = "task").existsIn(state))
        assertFalse(target.copy(botId = "b").existsIn(state))
        assertFalse(target.copy(botId = "b", taskId = "unknown").existsIn(state))
        assertTrue(target.copy(botId = "b", taskId = "t", chat = "t").existsIn(state))
    }

    @Test fun attachmentReadStopsImmediatelyBeyondServerLimit() {
        val input = ByteArrayInputStream(ByteArray(300_000))
        val output = ByteArrayOutputStream()
        assertNull(AttachmentInput.copyBounded(input, output, AttachmentInput.limit("text")))
        assertEquals(99_999, input.available())
        assertEquals(200_000, AttachmentInput.copyBounded(ByteArrayInputStream(ByteArray(200_000)), ByteArrayOutputStream(), 200_000))
        assertEquals(16_000_000, AttachmentInput.limit("image"))
        assertEquals(32_000_000, AttachmentInput.limit("video"))
    }

    @Test fun attachmentNamesAndMediaTypesFollowCapabilities() {
        assertNull(AttachmentInput.kind("a.bmp", "image/bmp", null))
        assertNull(AttachmentInput.kind("a.bin", "application/octet-stream", null))
        assertNull(AttachmentInput.kind("a.png", "image/png", ChatSettings(attachmentsImage = false)))
        assertNull(AttachmentInput.kind("a/invalid.txt", "text/plain", null))
        assertNull(AttachmentInput.kind("я".repeat(150), "text/plain", null))
        assertEquals("video", AttachmentInput.kind("movie.mp4", "video/mp4", null))
        assertEquals("file", AttachmentInput.kind("book.epub", "application/epub", null))
    }

    @Test fun streamedRequestUsesActualUtf8ByteLengthAndRetainsFiles() {
        val draft = listOf(
            AttachmentDraft("фото.png", "image", "image/png", dataBase64 = "AA//"),
            AttachmentDraft("тест.txt", "text", "text/plain", text = "one\n\"two\""),
        )
        val body = promptBody("s", "Привет", draft, listOf("tools/build"), true, 1, false)
        val payload = AttachmentRequestBody(body, "application/json".toMediaType())
        val sink = Buffer()
        payload.writeTo(sink)
        assertEquals(sink.size, payload.contentLength())
        val parsed = JSONObject(sink.readUtf8())
        assertEquals(body.getString("text"), parsed.getString("text"))
        assertEquals("AA//", parsed.getJSONArray("files").getJSONObject(0).getString("data"))
        assertEquals(draft[1].text, parsed.getJSONArray("files").getJSONObject(1).getString("text"))
        assertEquals(64L * 1024 * 1024, AttachmentInput.REQUEST_LIMIT)
    }

    @Test fun resumeRespectsServerRetryPolicy() {
        val unavailable = UsageSnapshot(unavailable = true, retryAt = 30, manualOnly = true)
        assertFalse(unavailable.retryOnResume(29))
        assertTrue(unavailable.retryOnResume(30))
        assertFalse(unavailable.copy(retryAt = null).retryOnResume(90))
        assertFalse(unavailable.copy(manualOnly = false).retryOnResume(90))
    }
}
