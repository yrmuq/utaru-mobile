package io.github.yrmuq.utaru.mobile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import io.github.yrmuq.utaru.mobile.data.ChatMessage
import io.github.yrmuq.utaru.mobile.data.ChatPhase
import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.NotificationHelper
import io.github.yrmuq.utaru.mobile.data.UtaruException
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import io.github.yrmuq.utaru.mobile.ui.DevMetrics
import io.github.yrmuq.utaru.mobile.ui.EmojiCatalog
import io.github.yrmuq.utaru.mobile.ui.IniThemeEngine
import io.github.yrmuq.utaru.mobile.ui.ModelLabelFormatter
import io.github.yrmuq.utaru.mobile.ui.applyAutoListOnEnter
import io.github.yrmuq.utaru.mobile.ui.buildTimeline
import io.github.yrmuq.utaru.mobile.ui.decodeIndentMarkers
import io.github.yrmuq.utaru.mobile.ui.normalizeLeadingInvisible
import io.github.yrmuq.utaru.mobile.ui.preprocessChatMarkdown
import io.github.yrmuq.utaru.mobile.data.SelectOption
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
    fun modeLabelsFollowTheInterfaceLanguageWithoutChangingProviderValues() {
        val en = mapOf(501 to "Ask", 502 to "Auto-review", 503 to "Unrestricted", 693 to "Turbo")
        val ru = I18n(en, mapOf(
            501 to "Спрашивать", 502 to "Автопроверка", 503 to "Свободный", 538 to "Автоправки",
            539 to "План", 693 to "Турбо", 31 to "Только чтение",
        ), "ru")
        val modes = listOf("ask", "default", "auto-review", "auto", "never", "accept-edits", "acceptEdits", "plan", "turbo", "read-only")
        assertEquals(
            listOf("Спрашивать", "Спрашивать", "Автопроверка", "Автопроверка", "Свободный",
                "Автоправки", "Автоправки", "План", "Турбо", "Только чтение"),
            modes.map { ru.localizeMode(SelectOption(it, "Provider label")) },
        )
        val mode = SelectOption("never", "No confirmations")
        assertEquals("Свободный", ru.localizeMode(mode))
        assertEquals("Unrestricted", I18n(en, emptyMap()).localizeMode(mode))
        assertEquals("never", mode.id)
        assertEquals("Custom mode", ru.localizeMode(SelectOption("custom", "Custom mode")))
        assertEquals("custom", ru.localizeMode(SelectOption("custom", "")))
    }

    @Test
    fun copiedUsageErrorIncludesTheReasonAndOnlyAvailableDetails() {
        val t = I18n(mapOf(267 to "Unknown error"), mapOf(1682 to "Нет связи"), "ru")
        val usage = JsonParsers.parseUsage(JSONObject().put("issue", "network").put("detail", "RPC -32603: connection reset"))
        assertEquals("network\nНет связи\nRPC -32603: connection reset", t.usageErrorText(usage))
        assertEquals("other\nUnknown error", t.usageErrorText(usage.copy(issue = "other", detail = " ")))
        assertEquals("", t.usageErrorText(usage.copy(issue = null)))
    }

    @Test
    fun persistentIsFirstAndKeepsItsProviderId() {
        val options = listOf("ultra", "persistent", "high").map { SelectOption(it, it) }
        val sorted = ModelLabelFormatter.sortEfforts(options)
        assertEquals(listOf("persistent", "ultra", "high"), sorted.map { it.id })
        val t = I18n(mapOf(1675 to "PERSISTENT"), emptyMap(), "ru")
        assertEquals("PERSISTENT", t.localizeEffort(sorted.first().id))
    }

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
    fun fileUrlEncodesSegmentsAndPreservesSlashesAndStripsSandbox() {
        val url = UtaruUrls.fileUrl("https://utaru.example.com", "sandbox:/shared/public/отчет 2026/result.zip")
        assertNotNull(url)
        assertTrue(url!!.startsWith("https://utaru.example.com/api/v1/files/shared/public/"))
        assertTrue(url.contains("%202026/result.zip"))
        assertFalse(url.contains("+"))
        assertNull(UtaruUrls.fileUrl("https://utaru.example.com", "/shared/private/secret.key"))
    }

    @Test
    fun i18nParsesBomCommentsEqualsAndFallback() {
        val raw = "\uFEFF; comment\n1 = Utaru = Utaru\n2 = a=b = значение a=b\n3 = Hello {name} = Привет, {name}\n"
        val map = I18n.parseCatalog(raw)
        assertEquals("Utaru", map[1])
        assertEquals("значение a=b", map[2])
        assertEquals("Привет, {name}", map[3])
        assertEquals("ru", I18n.resolveLanguage("auto", java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals("en", I18n.resolveLanguage("auto", java.util.Locale.forLanguageTag("de-DE")))
    }

    @Test
    fun iniThemeEngineResolvesBuiltInsCustomFallbacksAndContrast() {
        val dark = IniThemeEngine.resolvePalette("dark", systemDark = true)
        assertTrue(dark.isDark)
        assertEquals("#222224", IniThemeEngine.toHex(dark.header))
        assertEquals("#232325", IniThemeEngine.toHex(dark.sidebar))
        val light = IniThemeEngine.resolvePalette("light", systemDark = false)
        assertEquals("#e0e4e9", IniThemeEngine.toHex(light.background))
        assertEquals("#f4f6f9", IniThemeEngine.toHex(light.sidebar))
        assertEquals("#232325", IniThemeEngine.toHex(dark.agentMessage))
        assertTrue(dark.agentBordered)
        assertTrue(IniThemeEngine.isDarkColor(dark.background))

        val oldLight = IniThemeEngine.parseIni("theme = White\nbackground = #fafbff\nlink = #425887", "light", "Light")
            .copy(backgroundImageUrl = "wallpaper")
        val synced = IniThemeEngine.resolvePalette("auto", systemDark = false, builtInOverrides = listOf(oldLight))
        assertEquals(light.background, synced.background)
        assertEquals("wallpaper", synced.backgroundImageUrl)

        val silver = IniThemeEngine.resolvePalette("silver", systemDark = true)
        assertFalse(silver.isDark)
        assertTrue(silver.isSilverBuiltIn)
        assertEquals("#f0f1f4", IniThemeEngine.toHex(silver.background))
        assertEquals("#e1e4e9", IniThemeEngine.toHex(silver.sidebar))

        val custom = IniThemeEngine.parseIni(
            raw = "theme = Black\nbackground = #101218\nbuttons = #202430\ninput = #151821\nlink = #88aaff\n",
            id = "custom:night",
            name = "Night",
        )
        assertFalse(custom.legacy)
        val resolved = IniThemeEngine.resolvePalette("custom:night", systemDark = false, customThemes = listOf(custom))
        assertTrue(resolved.isDark)
        for (surface in listOf(light.sidebar, light.selected, light.input, light.background)) {
            assertEquals("#20283a", IniThemeEngine.toHex(light.activityColor(surface)))
        }
        assertEquals(light.activityColor(), synced.activityColor())
        assertEquals("#f0f0f1", IniThemeEngine.toHex(dark.activityColor()))
        assertEquals("#20232a", IniThemeEngine.toHex(silver.activityColor()))
        assertEquals(resolved.sidebarInk.fg, resolved.activityColor())
        assertEquals(resolved.lightText, resolved.activityColor(dark.sidebar))
        assertEquals(resolved.darkText, resolved.activityColor(light.sidebar))
        for (palette in listOf(dark, light, silver, resolved)) {
            assertEquals("#ff922b", IniThemeEngine.toHex(palette.warning))
            assertTrue(IniThemeEngine.isDarkColor(palette.warningInk.fg))
        }
        // Menu falls back to buttons, submenu falls back to input, agent_message falls back to background
        assertEquals("#202430", IniThemeEngine.toHex(resolved.menu))
        assertEquals("#151821", IniThemeEngine.toHex(resolved.submenu))
        assertEquals("#101218", IniThemeEngine.toHex(resolved.agentMessage))
        assertFalse(resolved.agentBordered)

        val legacy = IniThemeEngine.parseIni("panel = #111111\n", id = "custom:old", name = "Old")
        assertTrue(legacy.legacy)
    }

    @Test
    fun modelLabelFormatterFormatsAndSortsConsistently() {
        assertEquals("Opus 4.6", ModelLabelFormatter.format("claude-opus-4-6"))
        assertEquals("GPT 5.4", ModelLabelFormatter.format("gpt-5.4"))
        assertEquals("Pro 2.5", ModelLabelFormatter.format("gemini-2.5-pro"))
        val sorted = ModelLabelFormatter.sortModels(
            listOf(
                SelectOption("gpt-5-mini", "gpt-5-mini"),
                SelectOption("claude-opus-4-6", "claude-opus-4-6"),
                SelectOption("gemini-2.5-pro", "gemini-2.5-pro"),
            ),
        )
        assertEquals("claude-opus-4-6", sorted[0].id)
        assertEquals("gemini-2.5-pro", sorted[1].id)
        assertEquals("gpt-5-mini", sorted[2].id)
    }

    @Test
    fun jsonParsersHandleFixedV1Contracts() {
        val state = JsonParsers.parseState(
            JSONObject()
                .put("profiles", JSONArray().put(JSONObject().put("id", "p1").put("label", "Work").put("provider", "codex").put("signedIn", true)))
                .put("projects", JSONArray())
                .put("projectLists", JSONArray())
                .put("sessions", JSONArray())
                .put("bots", JSONArray()
                    .put(JSONObject().put("id", "b1").put("title", "Deployer").put("avatar", 3).put("paused", false))
                    .put(JSONObject().put("id", "b2").put("title", "Scout").put("avatar", "🦊").put("paused", false)))
                .put("remotes", JSONObject().put("demo", JSONObject().put("status", "enabled").put("url", "https://r.example")))
                .put("security", JSONObject().put("unread", 4))
                .put("recovery", JSONObject().put("issues", JSONArray().put(JSONObject().put("id", "c1")).put(JSONObject().put("id", "c2"))))
                .put("preferences", JSONObject().put("showAllChats", true)),
        )
        assertEquals("Deployer", state.bots[0].title)
        assertEquals("🤖", state.bots[0].avatar)
        assertEquals("🦊", state.bots[1].avatar)
        assertEquals("enabled", state.remotes["demo"]?.status)
        assertEquals(4, state.securityUnread)
        assertEquals(2, state.recoveryCount)

        val draft = JsonParsers.parseDraft(
            JSONObject()
                .put("text", "Continue on phone")
                .put("skills", JSONArray().put("/skills/github-core"))
                .put("updatedAt", 1700000000000L),
            "p1/demo/new",
        )
        assertEquals("p1/demo/new", draft.scopeKey)
        assertEquals("Continue on phone", draft.text)
        assertEquals(listOf("/skills/github-core"), draft.skills)
        assertEquals(1700000000000L, draft.updatedAt)

        val packet = JsonParsers.parseChatPacket(
            JSONObject()
                .put("full", false)
                .put("items", JSONArray().put(JSONObject().put("id", "m1").put("role", "agent").put("text", "OK")))
                .put("phase", JSONObject().put("kind", "thinking").put("title", "Thinking…").put("startedAt", 1000L))
                .put(
                    "approvals",
                    JSONArray().put(
                        JSONObject()
                            .put("id", "a1")
                            .put("title", "Confirm")
                            .put("cancellable", true)
                            .put(
                                "questions",
                                JSONArray()
                                    .put(
                                        JSONObject()
                                            .put("id", "q1")
                                            .put("title", "Token")
                                            .put("text", "Enter secret")
                                            .put("secret", true)
                                            .put("required", true)
                                            .put("allowOther", true)
                                            .put("options", JSONArray().put(JSONObject().put("label", "Yes").put("value", "yes").put("description", "Use saved"))),
                                    )
                                    .put(
                                        JSONObject()
                                            .put("id", "q2")
                                            .put("title", "Targets")
                                            .put("multi", true)
                                            .put("required", false)
                                            .put("allowOther", false)
                                            .put("options", JSONArray().put(JSONObject().put("label", "Web").put("value", "web")).put(JSONObject().put("label", "Mobile").put("value", "mobile"))),
                                    ),
                            ),
                    ),
                ),
        )
        assertFalse(packet.full)
        assertFalse(packet.hasScheduled)
        assertFalse(packet.hasQueuePaused)
        assertTrue(packet.hasPhase)
        assertEquals("thinking", packet.phase?.kind)
        assertEquals("Thinking…", packet.phase?.title)
        assertTrue(packet.hasApprovals)
        assertTrue(packet.approvals[0].cancellable)
        assertEquals("Yes", packet.approvals[0].questions[0].options[0].label)
        assertEquals("yes", packet.approvals[0].questions[0].options[0].value)
        assertEquals("Use saved", packet.approvals[0].questions[0].options[0].description)
        assertTrue(packet.approvals[0].questions[0].secret)
        assertTrue(packet.approvals[0].questions[0].required)
        assertTrue(packet.approvals[0].questions[0].allowOther)
        assertTrue(packet.approvals[0].questions[1].multi)
        assertFalse(packet.approvals[0].questions[1].required)
        assertFalse(packet.approvals[0].questions[1].allowOther)
        assertEquals("mobile", packet.approvals[0].questions[1].options[1].value)

        val notif = JsonParsers.parseNotifications(
            JSONObject()
                .put("enabled", true)
                .put("channel", "firebase")
                .put("proxy", JSONObject().put("lost", true))
                .put(
                    "firebase",
                    JSONObject()
                        .put("configured", true)
                        .put("hasServiceAccount", true)
                        .put("serviceAccountEmail", "fcm@demo.iam.gserviceaccount.com")
                        .put(
                            "client",
                            JSONObject()
                                .put("projectId", "demo")
                                .put("appId", "1:123:android:release")
                                .put("devAppId", "1:123:android:dev")
                                .put("apiKey", "AIzaTest")
                                .put("messagingSenderId", "123"),
                        ),
                )
                .put("ntfy", JSONObject().put("configured", true).put("url", "https://ntfy.sh").put("topic", "t").put("hasToken", true)),
        )
        assertTrue(notif.ntfyHasToken)
        assertEquals(true, notif.proxy["lost"])
        assertTrue(notif.firebaseConfigured)
        assertEquals("1:123:android:release", notif.firebaseAppId)
        assertEquals("1:123:android:dev", notif.firebaseDevAppId)
        assertEquals("1:123:android:dev", NotificationHelper.selectFirebaseAppId(notif.firebaseAppId, notif.firebaseDevAppId, "dev"))
        assertEquals("1:123:android:release", NotificationHelper.selectFirebaseAppId(notif.firebaseAppId, notif.firebaseDevAppId, "release"))
        assertEquals("1:123:android:release", NotificationHelper.selectFirebaseAppId(notif.firebaseAppId, "", "dev"))
        assertTrue(NotificationHelper.shouldRunBackgroundService(authenticated = true, bgNotifications = true, notificationsEnabled = true, channel = "direct"))
        assertFalse(NotificationHelper.shouldRunBackgroundService(authenticated = true, bgNotifications = true, notificationsEnabled = true, channel = "firebase"))
        assertFalse(NotificationHelper.shouldRunBackgroundService(authenticated = true, bgNotifications = true, notificationsEnabled = true, channel = "ntfy"))
        assertFalse(NotificationHelper.shouldRunBackgroundService(authenticated = true, bgNotifications = true, notificationsEnabled = false, channel = "direct"))
        assertFalse(NotificationHelper.shouldRunBackgroundService(authenticated = true, bgNotifications = false, notificationsEnabled = true, channel = "direct"))
        assertFalse(NotificationHelper.shouldRunBackgroundService(authenticated = false, bgNotifications = true, notificationsEnabled = true, channel = "direct"))
        assertTrue(NotificationHelper.shouldShowDirectSocketAlert("direct"))
        assertFalse(NotificationHelper.shouldShowDirectSocketAlert("firebase"))
        assertFalse(NotificationHelper.shouldShowDirectSocketAlert("ntfy"))
    }

    @Test
    fun devMetricsTracksOverridesClampsAndExports() {
        val base = DevMetrics.Defaults
        assertEquals(0, base.modifiedCount())
        assertEquals(95, base.mainWidthPercent)
        assertEquals(95, base.chatWidthPercent)
        assertEquals(95, base.settingsListWidthPercent)
        val edited = base.withValue("topBarHeight", 62).withValue("chatBodyText", 18).withValue("uiButtonPadV", 999)
            .withValue("chatWidthPercent", 50).withValue("mainWidthPercent", 85).withValue("settingsListWidthPercent", 60)
        assertTrue(edited.isModified("topBarHeight"))
        assertTrue(edited.isModified("chatBodyText"))
        assertTrue(edited.isModified("chatWidthPercent"))
        assertTrue(edited.isModified("mainWidthPercent"))
        assertTrue(edited.isModified("settingsListWidthPercent"))
        assertEquals(20, edited.uiButtonPadV)
        assertEquals(70, edited.chatWidthPercent)
        assertEquals(85, edited.mainWidthPercent)
        assertEquals(70, edited.settingsListWidthPercent)
        assertEquals(6, edited.modifiedCount())

        val restored = DevMetrics.fromStorageJson(edited.toStorageJson())
        assertEquals(edited, restored)

        val exported = JSONObject(edited.toExportJson())
        assertEquals(62, exported.getJSONObject("changed").getInt("topBarHeight"))
        assertEquals(18, exported.getJSONObject("all").getInt("chatBodyText"))
    }

    @Test
    fun localizePhaseTranslatesAllKindsAndToolDetailsWithoutLeakingEnglish() {
        val ru = mapOf(
            357 to "Чтение файла",
            360 to "Изменение файлов",
            378 to "Работает",
            1249 to "Думает…",
            1250 to "Выполняет команду…",
            1316 to "Выполняет команду",
            1318 to "Координирует субагентов",
        )
        val i18n = I18n(english = ru, active = ru, code = "ru")
        assertEquals("Чтение файла", i18n.localizePhase(ChatPhase(kind = "tool", title = "read_file")))
        assertEquals("Изменение файлов", i18n.localizePhase(ChatPhase(kind = "tool", title = "edit")))
        assertEquals("Выполняет команду…", i18n.localizePhase(ChatPhase(kind = "tool", title = "unknownCustomTool")))
        assertEquals("Координирует субагентов", i18n.localizePhase(ChatPhase(kind = "agents")))
        assertEquals("Модель ещё думает…", i18n.localizePhase(ChatPhase(kind = "silent")))
        assertEquals("Работает", i18n.localizePhase(ChatPhase(kind = "unknown_phase", title = "raw english")))
    }

    @Test
    fun preprocessChatMarkdownHandlesRuLetterListsAndBlankLines() {
        val sample = listOf(
            "1. Выбери вариант?",
            "А. ⭐ Первый вариант",
            "Б. Второй вариант",
            "",
            "",
            "",
            "А. С. Пушкин писал стихи.",
            "",
            "```txt",
            "А. Внутри кода",
            "Б. Не трогать",
            "```",
        ).joinToString("\n")
        val out = preprocessChatMarkdown(sample)
        assertTrue(out.contains("   1. UTARURUMARKERАEND ⭐ Первый вариант"))
        assertTrue(out.contains("   2. UTARURUMARKERБEND Второй вариант"))
        assertFalse(out.contains("\n\n\n"))
        assertTrue(out.contains("\n\nА. С. Пушкин писал стихи."))
        assertTrue(out.contains("А. Внутри кода\nБ. Не трогать"))
    }

    @Test
    fun emojiCatalogLoadsLatestUnicodeAndSupportsRussianAndEnglishSearch() {
        val entries = EmojiCatalog.load()
        assertTrue(entries.size > 1500)
        assertTrue(EmojiCatalog.search(entries, "rocket").any { it.emoji == "🚀" })
        assertTrue(EmojiCatalog.search(entries, "огонь").any { it.emoji == "🔥" })
        assertTrue(EmojiCatalog.search(entries, "елка").any { it.emoji == "🎄" })
        // Felines are hidden while related symbols (paw prints, Leo) remain available.
        assertFalse(entries.any { it.emoji == "🐱" || it.emoji == "😺" || it.emoji == "🦁" || it.emoji == "🐯" || it.emoji == "🐆" })
        assertTrue(entries.any { it.emoji == "🐾" })
        assertTrue(entries.any { it.emoji == "♌" })
    }

    @Test
    fun applyAutoListOnEnterContinuesAndExitsLists() {
        fun pressEnter(text: String, cursor: Int = text.length): TextFieldValue {
            val prev = TextFieldValue(text, TextRange(cursor))
            val nextText = text.substring(0, cursor) + "\n" + text.substring(cursor)
            return applyAutoListOnEnter(prev, TextFieldValue(nextText, TextRange(cursor + 1)))
        }

        val num = pressEnter("1. Первый")
        assertEquals("1. Первый\n2. ", num.text)
        assertEquals(TextRange(num.text.length), num.selection)

        val exitNum = pressEnter("1. Первый\n2. ")
        assertEquals("1. Первый\n", exitNum.text)

        val ru = pressEnter("А. Вариант")
        assertEquals("А. Вариант\nБ. ", ru.text)

        val ruSkipYo = pressEnter("Е. Шестой")
        assertEquals("Е. Шестой\nЖ. ", ruSkipYo.text)

        val en = pressEnter("A. First")
        assertEquals("A. First\nB. ", en.text)

        val bullet = pressEnter("- Пункт")
        assertEquals("- Пункт\n- ", bullet.text)

        // Inserting in the middle of a numbered list renumbers subsequent items while keeping nested sub-items & separate lists intact
        val midText = "1. Первая\n   А. подпункт\n2. Вторая\n3. Третья\n\n1. Другой"
        val midInserted = pressEnter(midText, cursor = "1. Первая".length)
        assertEquals("1. Первая\n2. \n   А. подпункт\n3. Вторая\n4. Третья\n\n1. Другой", midInserted.text)
        assertEquals(TextRange("1. Первая\n2. ".length), midInserted.selection)

        // Pressing Enter again on the empty middle item removes it and shifts following numbers back down
        val midRemoved = pressEnter(midInserted.text, cursor = midInserted.selection.start)
        assertEquals("1. Первая\n\n   А. подпункт\n2. Вторая\n3. Третья\n\n1. Другой", midRemoved.text)

        // Lettered lists also renumber subsequent siblings
        val midRu = pressEnter("А. Один\nБ. Два\nВ. Три", cursor = "А. Один".length)
        assertEquals("А. Один\nБ. \nВ. Два\nГ. Три", midRu.text)

        // Exiting an empty list item clears IME composition so BasicTextField never receives out-of-bounds range
        val prevWithComp = TextFieldValue("1. Один\n2. ", TextRange(11), composition = TextRange(8, 11))
        val incomingWithComp = TextFieldValue("1. Один\n2. \n", TextRange(12), composition = TextRange(8, 12))
        val cleared = applyAutoListOnEnter(prevWithComp, incomingWithComp)
        assertEquals("1. Один\n", cleared.text)
        assertNull(cleared.composition)
    }

    @Test
    fun normalizeLeadingInvisibleAndPreserveComposeIndent() {
        val raw = "\uFEFF\u00A0\u00A0services:\n\u200B    app:\n\u00A0\u00A0\u00A0\u00A0\u00A0\u00A0image: nginx"
        val normalized = normalizeLeadingInvisible(TextFieldValue(raw, TextRange(raw.length), composition = TextRange(0, raw.length)))
        assertEquals("  services:\n    app:\n      image: nginx", normalized.text)
        assertEquals(TextRange(normalized.text.length), normalized.selection)
        assertNull(normalized.composition)

        val processed = preprocessChatMarkdown(
            "  services:\n    app:\n      ports:\n        - \"8080:80\"\n\n1. Задача\n   - Подпункт",
            preserveLeadingWhitespace = true,
        )
        assertTrue(processed.startsWith("UTARUINDS2ENDservices:"))
        assertTrue(processed.contains("\nUTARUINDS4ENDapp:"))
        assertTrue(processed.contains("\nUTARUINDS8END- \"8080:80\""))
        assertTrue(processed.contains("\n1. Задача\n   - Подпункт"))
        assertEquals("  services:\n    app:", decodeIndentMarkers("UTARUINDS2ENDservices:\nUTARUINDS4ENDapp:"))
    }

    @Test
    fun buildTimelineProducesUniqueKeysAcrossRepeatedFlushesAndBoundaries() {
        val items = listOf(
            ChatMessage(id = "msg_anchor", role = "user", text = "Do work", turnId = "t1"),
            ChatMessage(id = "tool_1", role = "tool", title = "Read", turnId = "t1"),
            ChatMessage(id = "b_1", role = "boundary", turnId = "t1", turnOutcome = "completed"),
            ChatMessage(id = "tool_2", role = "tool", title = "Late tool", turnId = "t1"),
            ChatMessage(id = "b_2", role = "boundary", turnId = "t1", turnOutcome = "completed"),
            ChatMessage(id = "err_1", role = "error", text = "Late notice"),
        )
        for (density in listOf("compact", "minimal", "full")) {
            val entries = buildTimeline(items, density, sessionStatus = "working")
            val keys = entries.map { it.key }
            assertEquals("Duplicate timeline keys in $density: $keys", keys.size, keys.toSet().size)
        }
    }
}
