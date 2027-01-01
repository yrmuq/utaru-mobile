package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.data.serverErrorLabel
import io.github.yrmuq.utaru.mobile.ui.hassPermissionText
import io.github.yrmuq.utaru.mobile.ui.projectPolicyBody
import io.github.yrmuq.utaru.mobile.ui.botErrorLabel
import io.github.yrmuq.utaru.mobile.data.I18n
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeAssistantTest {
    @Test fun sendsOnlyTheRevisionThatOpenedTheEditor() {
        val changes = JSONObject().put("skillsWrite", true)
        val edited = projectPolicyBody("renamed", changes, "original")
        assertEquals("renamed", edited.getString("project"))
        assertEquals("original", edited.getString("revision"))
        assertFalse(edited.getJSONObject("policy").has("revision"))
        assertFalse(projectPolicyBody("legacy", changes, null).has("revision"))
    }

    @Test fun translatesDistinctFailuresAndPreservesUnknownMessages() {
        assertEquals(listOf(2489, 2490, 2491, 2492), (710..713).map { serverErrorLabel("UTR-$it") })
        val t = I18n(mapOf(2491 to "Check home", 2487 to "AGY stopped", 2488 to "Grok stopped"), emptyMap())
        assertEquals("UTR-712 · Check home", botErrorLabel("UTR-712: Check state", t))
        assertEquals("UTR-701 · Grok stopped", botErrorLabel("UTR-701: No reply", t))
        assertEquals("UTR-700 · AGY stopped", botErrorLabel("UTR-700: No reply", t))
        assertEquals("Unknown reply", botErrorLabel("Unknown reply", t))
    }

    @Test fun distinguishesReadWriteAndRestartGrants() {
        val scopes = listOf("states", "dashboards", "edit", "automations", "devices", "restart")
        assertEquals((2471..2476).toList(), scopes.map { hassPermissionText("hass:$it") })
        assertNull(hassPermissionText("mcp:states"))
        assertNull(hassPermissionText("hass:unknown"))
        assertEquals(2478, serverErrorLabel("UTR-703"))
        assertEquals(2482, serverErrorLabel("UTR-707"))
    }
}
