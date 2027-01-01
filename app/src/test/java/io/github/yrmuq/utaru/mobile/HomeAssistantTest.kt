package io.github.yrmuq.utaru.mobile

import io.github.yrmuq.utaru.mobile.data.serverErrorLabel
import io.github.yrmuq.utaru.mobile.ui.hassPermissionText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeAssistantTest {
    @Test fun distinguishesReadWriteAndRestartGrants() {
        val scopes = listOf("states", "dashboards", "edit", "automations", "devices", "restart")
        assertEquals((2471..2476).toList(), scopes.map { hassPermissionText("hass:$it") })
        assertNull(hassPermissionText("mcp:states"))
        assertNull(hassPermissionText("hass:unknown"))
        assertEquals(2478, serverErrorLabel("UTR-703"))
        assertEquals(2482, serverErrorLabel("UTR-707"))
    }
}
