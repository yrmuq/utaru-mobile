package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.data.JsonParsers
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
import io.github.yrmuq.utaru.mobile.ui.BotModelOption
import io.github.yrmuq.utaru.mobile.ui.accountSpend
import io.github.yrmuq.utaru.mobile.ui.botModelAccounts
import io.github.yrmuq.utaru.mobile.ui.pendingAccountLogin
import io.github.yrmuq.utaru.mobile.data.serverErrorLabel
import io.github.yrmuq.utaru.mobile.ui.grokLoginChoices
import io.github.yrmuq.utaru.mobile.ui.providerAccent
import io.github.yrmuq.utaru.mobile.ui.providerName
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GrokAccountTest {
    @Test fun distinguishesBothGrokLoginRoutesAndLinkTimeout() {
        assertEquals(listOf("code" to "Grok", "oauth" to "Grok Build"), grokLoginChoices)
        assertEquals(2486, serverErrorLabel("UTR-709"))
    }

    @Test fun reattachesOnlyToPendingBrowserLogins() {
        val status = JSONObject().put("view", "utaru").put("stage", "ready").put("attempt", "current")
        assertEquals("current", pendingAccountLogin(status))
        for (stage in listOf("complete", "failed", "cancelled", "cancelling")) {
            assertNull(pendingAccountLogin(status.put("stage", stage)))
        }
        assertNull(pendingAccountLogin(status.put("stage", "ready").put("view", "cli")))
        assertNull(pendingAccountLogin(status.put("view", "utaru").put("attempt", JSONObject.NULL)))
    }

    @Test fun catalogOnlyIncludesActiveTaskOwnersAndBackups() {
        val profiles = listOf("owner", "old", "backup", "other", "leaving").map {
            ProfileItem(it, it, "grok", deleting = it == "leaving")
        }
        val tasks = listOf(
            JSONObject().put("project", "main"),
            JSONObject().put("project", "archive").put("archived", 1),
        )
        val projects = listOf(ProjectItem("main", "owner"), ProjectItem("archive", "old"), ProjectItem("other", "other"))
        assertEquals(listOf("owner", "backup"),
            botModelAccounts(tasks, projects, profiles, listOf("backup", "leaving")).map { it.id })
        val item = BotModelOption("model", "model", mapOf("owner" to listOf("low"), "backup" to listOf("high")))
        assertEquals(setOf("backup"), item.availableOn("high"))
        assertEquals(setOf("owner", "backup"), item.availableOn(""))
        assertEquals(emptySet<String>(), item.availableOn("medium"))
    }

    @Test fun includesPayAsYouGoSpendOnlyWhenPresent() {
        val data = JSONObject().put("currency", "EUR").put("used", 1.25).put("limit", 5).put("percent", 25)
        assertEquals("1.25 / 5.00 EUR · 25%", accountSpend(data, "en"))
        assertEquals("1,25 / 5,00 EUR · 25%", accountSpend(data, "ru"))
        assertEquals("25%", accountSpend(JSONObject().put("percent", 25), "en"))
        assertNull(accountSpend(JSONObject().put("used", JSONObject.NULL), "ru"))
        assertNull(accountSpend(null, "en"))
    }

    @Test fun keepsAccountIdentityAndPlanWindow() {
        val state = JsonParsers.parseState(JSONObject("""{"profiles":[
            {"id":"p","provider":"grok","label":"Test","signedIn":true}
        ]}"""))
        val profile = state.profiles.single()
        assertEquals("Grok", providerName(profile.provider))
        assertEquals("#8975c9", providerAccent(profile.provider))
        assertEquals("Antigravity", providerName("antigravity"))
        assertEquals("Codex", providerName("codex"))
        val plan = JsonParsers.parseUsage(JSONObject("""{"windows":[
            {"label":"monthly","remaining":56,"resetAt":1801440000000}
        ],"signedIn":true}"""))
        assertEquals(56, plan.windows.single().remaining)
        assertEquals("monthly", plan.windows.single().label)
        assertEquals(1801440000000L, plan.windows.single().resetAt)
        assertNull(plan.availableResets)
    }
}
