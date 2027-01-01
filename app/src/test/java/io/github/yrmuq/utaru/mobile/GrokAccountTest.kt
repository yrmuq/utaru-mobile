package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.data.JsonParsers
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
