package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// ==================== PROXY TAB ====================

@Composable
fun SettingsProxyTab(repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf<JSONObject?>(null) }
    var showLogs by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var pType by remember { mutableStateOf("xray") }
    var pMode by remember { mutableStateOf("link") }
    var pName by remember { mutableStateOf("") }
    var pLink by remember { mutableStateOf("") }
    var pJson by remember { mutableStateOf("") }
    var pProtocol by remember { mutableStateOf("vless") }
    var pAddress by remember { mutableStateOf("") }
    var pPort by remember { mutableStateOf("443") }
    var pUuid by remember { mutableStateOf("") }
    var pCipher by remember { mutableStateOf("aes-256-gcm") }
    var pFlow by remember { mutableStateOf("") }
    var pNetwork by remember { mutableStateOf("tcp") }
    var pSecurity by remember { mutableStateOf("tls") }
    var pSni by remember { mutableStateOf("") }
    var pPbk by remember { mutableStateOf("") }
    var pSid by remember { mutableStateOf("") }
    var pUser by remember { mutableStateOf("") }
    var pPass by remember { mutableStateOf("") }

    var showSubDialog by remember { mutableStateOf(false) }
    var subName by remember { mutableStateOf("") }
    var subUrl by remember { mutableStateOf("") }
    var subHours by remember { mutableStateOf("24") }

    var showRoutingDialog by remember { mutableStateOf(false) }
    var rBlock by remember { mutableStateOf(false) }
    var rLocal by remember { mutableStateOf(true) }
    var rDns by remember { mutableStateOf(true) }
    var rAuto by remember { mutableStateOf(false) }
    var rFallback by remember { mutableStateOf(false) }
    var rRestore by remember { mutableStateOf(false) }
    var rStrategy by remember { mutableStateOf("order") }
    var rInterval by remember { mutableStateOf("60") }
    var rExclude by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            status = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "status")) }
        }
    }

    LaunchedEffect(Unit) {
        reload()
        while (true) {
            delay(3_000)
            status = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "status")) } ?: status
        }
    }

    // Server uses `phase` ("off", "connecting", "online", "failed") — NOT `state`!
    val phase = status?.optString("phase", "off").orEmpty()
    val phaseLabel = when (phase) {
        "online" -> t(1008)
        "connecting" -> t(1007)
        "failed" -> t(1009)
        else -> t(1006)
    }
    val phaseDotColor = when (phase) {
        "online" -> p.success
        "connecting" -> p.warning
        "failed" -> p.error
        else -> winInk.muted
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (status?.optBoolean("unavailable") == true) {
            Text(t(1001), style = MaterialTheme.typography.bodySmall, color = p.warning)
        }
        val problem = status?.optString("problem").orEmpty()
        if (problem.isNotBlank()) {
            Text(problem, style = MaterialTheme.typography.bodySmall, color = p.error)
        }

        UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UtaruStatusDot(phaseDotColor, size = 9.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Xray · $phaseLabel", style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    val meta = listOfNotNull(
                        status?.optString("version")?.takeIf { it.isNotBlank() },
                        status?.optString("latest")?.takeIf { it.isNotBlank() }?.let { "→ $it" },
                        status?.optString("ip")?.takeIf { it.isNotBlank() },
                        status?.optString("country")?.takeIf { it.isNotBlank() },
                        status?.optInt("latency", -1)?.takeIf { it >= 0 }?.let { t(1045, "ms" to it) },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
                UtaruIconBtn(onClick = ::reload) { Icon(Icons.Rounded.Refresh, t(1061), tint = winInk.muted, modifier = Modifier.size(16.dp)) }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UtaruActionButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "checkVersion")) }; reload() } }) {
                    Text(t(1056), style = MaterialTheme.typography.labelSmall)
                }
                UtaruActionButton(accent = true, onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "install")) }; reload() } }) {
                    Text(if (status?.optString("version").isNullOrBlank()) t(1054) else t(1057), style = MaterialTheme.typography.labelSmall)
                }
                if (!status?.optString("previous").isNullOrBlank()) {
                    UtaruActionButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "rollback")) }; reload() } }) {
                        Text(t(1058), style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (!status?.optString("desired").isNullOrBlank() || phase == "online" || phase == "connecting") {
                    UtaruActionButton(danger = true, onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "disconnect")) }; reload() } }) {
                        Text(t(1005), style = MaterialTheme.typography.labelSmall)
                    }
                }
                UtaruActionButton(onClick = {
                    val s = status?.optJSONObject("settings") ?: JSONObject()
                    rBlock = s.optBoolean("block"); rLocal = s.optBoolean("local", true); rDns = s.optBoolean("dns", true)
                    rAuto = s.optBoolean("automatic"); rFallback = s.optBoolean("fallback"); rRestore = s.optBoolean("restore")
                    rStrategy = s.optString("strategy", "order"); rInterval = s.optInt("interval", 60).toString()
                    rExclude = s.optJSONArray("exclude").toStringList().joinToString("\n")
                    showRoutingDialog = true
                }) { Text(t(1033), style = MaterialTheme.typography.labelSmall) }
            }
        }

        // Profiles list
        UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t(1059), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                UtaruActionButton(onClick = {
                    editingProfileId = null; pType = "xray"; pMode = "link"; pName = ""; pLink = ""; pJson = ""
                    pProtocol = "vless"; pAddress = ""; pPort = "443"; pUuid = ""; pUser = ""; pPass = ""
                    pCipher = "aes-256-gcm"; pFlow = ""; pNetwork = "tcp"; pSecurity = "tls"; pSni = ""; pPbk = ""; pSid = ""
                    showProfileDialog = true
                }, padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) { Text(t(1002), style = MaterialTheme.typography.labelSmall) }
            }
            val profiles = status?.optJSONArray("profiles").toObjectList()
            if (profiles.isEmpty()) Text(t(2028), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            profiles.forEachIndexed { idx, prof ->
                val id = prof.optString("id")
                val name = prof.optString("name", id)
                val isActive = id == status?.optString("active")
                val lat = prof.optInt("latency", -1)
                val dotCol = if (isActive && phase == "online") p.success else if (isActive) p.warning else winInk.muted
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).border(1.dp, p.border, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    UtaruStatusDot(dotCol, size = 7.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium), color = winInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val info = listOfNotNull(
                            prof.optString("protocol", prof.optString("type")).takeIf { it.isNotBlank() },
                            lat.takeIf { it >= 0 }?.let { t(1045, "ms" to it) },
                        ).joinToString(" · ")
                        if (info.isNotBlank()) Text(info, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    }
                    if (idx > 0) {
                        UtaruIconBtn(onClick = {
                            val ids = profiles.map { it.optString("id") }.toMutableList()
                            ids.removeAt(idx); ids.add(idx - 1, id)
                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                        }, size = 24.dp) { Icon(Icons.Rounded.ArrowUpward, t(257), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                    }
                    if (idx < profiles.lastIndex) {
                        UtaruIconBtn(onClick = {
                            val ids = profiles.map { it.optString("id") }.toMutableList()
                            ids.removeAt(idx); ids.add(idx + 1, id)
                            scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                        }, size = 24.dp) { Icon(Icons.Rounded.ArrowDownward, t(258), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                    }
                    UtaruActionButton(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "connect").put("id", id)) }; reload() } }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) {
                        Text(t(1004), style = MaterialTheme.typography.labelSmall)
                    }
                    UtaruActionButton(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "test").put("id", id)) }
                            if (res != null) {
                                val ms = res.optInt("latency", -1)
                                val ok = res.optBoolean("ok", ms >= 0)
                                repo.setNotice(if (ok && ms >= 0) "$name · ${t(1045, "ms" to ms)}" else if (ok) "$name · ${t(353)}" else res.optString("error", t(354)))
                            }
                        }
                    }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(1047), style = MaterialTheme.typography.labelSmall) }
                    UtaruIconBtn(onClick = {
                        scope.launch {
                            val ins = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "inspect").put("id", id)) }
                            if (ins != null) {
                                editingProfileId = id
                                pType = ins.optString("type", "xray")
                                pMode = ins.optString("mode", "link")
                                pName = ins.optString("name", name)
                                pJson = ins.optString("json")
                                val f = ins.optJSONObject("fields") ?: JSONObject()
                                pLink = f.optString("link")
                                pProtocol = f.optString("protocol", "vless")
                                pAddress = f.optString("address")
                                pPort = f.optString("port", "443")
                                pUuid = f.optString("id", f.optString("uuid", f.optString("password")))
                                pCipher = f.optString("cipher", "aes-256-gcm")
                                pFlow = f.optString("flow")
                                pNetwork = f.optString("network", "tcp")
                                pSecurity = f.optString("security", "tls")
                                pSni = f.optString("sni")
                                pPbk = f.optString("pbk")
                                pSid = f.optString("sid")
                                pUser = f.optString("username")
                                pPass = ""
                                showProfileDialog = true
                            }
                        }
                    }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                    UtaruIconBtn(onClick = {
                        scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "remove").put("id", id)) }; reload() }
                    }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp)) }
                }
            }
        }

        // Subscriptions
        UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(t(1060), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                UtaruActionButton(onClick = { subName = ""; subUrl = ""; subHours = "24"; showSubDialog = true }, padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(t(1030), style = MaterialTheme.typography.labelSmall)
                }
            }
            val subs = status?.optJSONArray("subscriptions").toObjectList()
            subs.forEach { sub ->
                val sid = sub.optString("id")
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sub.optString("name", sid), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                        val err = sub.optString("failed")
                        if (err.isNotBlank()) Text(err, style = MaterialTheme.typography.labelSmall, color = p.error)
                    }
                    UtaruIconBtn(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "refresh").put("id", sid)) }; reload() } }, size = 24.dp) {
                        Icon(Icons.Rounded.Refresh, t(1061), tint = winInk.muted, modifier = Modifier.size(14.dp))
                    }
                    UtaruIconBtn(onClick = { scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "unsubscribe").put("id", sid)) }; reload() } }, size = 24.dp) {
                        Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Collapsible event logs
        val logs = status?.optJSONArray("logs").toStringList()
        if (logs.isNotEmpty()) {
            UtaruPanelCard(cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth().clickable { showLogs = !showLogs }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UtaruTreeCaret(expanded = showLogs, color = winInk.muted)
                    Text("${t(895)} (${logs.size})", style = MaterialTheme.typography.labelMedium, color = winInk.fg)
                }
                if (showLogs) {
                    Text(logs.takeLast(30).joinToString("\n"), style = UtaruMonoStyle.copy(fontSize = 10.5.sp), color = winInk.muted)
                }
            }
        }
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(if (editingProfileId == null) t(1002) else t(597), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 430.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruInputField(value = pName, onValueChange = { pName = it }, placeholder = t(823))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("xray", "socks", "http").forEach { tp ->
                            UtaruActionButton(onClick = { pType = tp }, selected = pType == tp) { Text(tp.uppercase(), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    if (pType == "xray") {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("link" to t(1013), "manual" to t(1014), "json" to t(1015)).forEach { (m, l) ->
                                UtaruActionButton(onClick = { pMode = m }, selected = pMode == m) { Text(l, style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                    when {
                        pType == "xray" && pMode == "link" -> {
                            UtaruInputField(value = pLink, onValueChange = { pLink = it }, placeholder = t(1017), singleLine = false, minLines = 2, monospace = true)
                        }
                        pType == "xray" && pMode == "json" -> {
                            UtaruInputField(value = pJson, onValueChange = { pJson = it }, placeholder = t(1018), singleLine = false, minLines = 4, monospace = true)
                        }
                        else -> {
                            if (pType == "xray") {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("vless", "vmess", "trojan", "shadowsocks").forEach { pr ->
                                        UtaruActionButton(onClick = { pProtocol = pr }, selected = pProtocol == pr) { Text(pr, style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                            UtaruInputField(value = pAddress, onValueChange = { pAddress = it }, placeholder = t(1020))
                            UtaruInputField(value = pPort, onValueChange = { pPort = it.filter(Char::isDigit) }, placeholder = t(1021))
                            if (pType == "xray") {
                                UtaruInputField(value = pUuid, onValueChange = { pUuid = it }, placeholder = "UUID / Password", monospace = true)
                                if (pProtocol == "shadowsocks") {
                                    UtaruInputField(value = pCipher, onValueChange = { pCipher = it }, placeholder = t(1026), monospace = true)
                                }
                                if (pProtocol == "vless") {
                                    UtaruInputField(value = pFlow, onValueChange = { pFlow = it }, placeholder = "flow (e.g. xtls-rprx-vision)", monospace = true)
                                }
                                UtaruInputField(value = pNetwork, onValueChange = { pNetwork = it }, placeholder = "${t(1027)} (tcp/ws/grpc/xhttp)")
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    listOf("none", "tls", "reality").forEach { sc ->
                                        UtaruActionButton(onClick = { pSecurity = sc }, selected = pSecurity == sc) { Text(sc, style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                                if (pSecurity != "none") {
                                    UtaruInputField(value = pSni, onValueChange = { pSni = it }, placeholder = "SNI")
                                }
                                if (pSecurity == "reality") {
                                    UtaruInputField(value = pPbk, onValueChange = { pPbk = it }, placeholder = t(1028), monospace = true)
                                    UtaruInputField(value = pSid, onValueChange = { pSid = it }, placeholder = "Short ID", monospace = true)
                                }
                            } else {
                                UtaruInputField(value = pUser, onValueChange = { pUser = it }, placeholder = t(1022))
                                UtaruInputField(value = pPass, onValueChange = { pPass = it }, placeholder = t(1023), visualTransformation = PasswordVisualTransformation())
                            }
                        }
                    }
                }
            },
            confirmButton = {
                UtaruActionButton(accent = true, onClick = {
                    val fields = JSONObject()
                    if (pType == "xray" && pMode == "link") {
                        fields.put("link", pLink.trim())
                    } else if (pType != "xray" || pMode == "manual") {
                        fields.put("address", pAddress.trim()).put("port", pPort.toIntOrNull() ?: 443)
                        if (pType == "xray") {
                            fields.put("protocol", pProtocol).put("id", pUuid.trim()).put("password", pUuid.trim())
                            fields.put("network", pNetwork.trim()).put("security", pSecurity)
                            if (pProtocol == "shadowsocks") fields.put("cipher", pCipher.trim().ifBlank { "aes-256-gcm" })
                            if (pFlow.isNotBlank()) fields.put("flow", pFlow.trim())
                            if (pSni.isNotBlank()) fields.put("sni", pSni.trim())
                            if (pPbk.isNotBlank()) fields.put("pbk", pPbk.trim())
                            if (pSid.isNotBlank()) fields.put("sid", pSid.trim())
                        } else {
                            if (pUser.isNotBlank()) fields.put("username", pUser.trim())
                            if (pPass.isNotBlank()) fields.put("password", pPass)
                        }
                    }
                    val prof = JSONObject().put("name", pName.trim()).put("type", pType).put("mode", pMode).put("fields", fields)
                    if (pMode == "json") prof.put("json", pJson.trim())
                    editingProfileId?.let { prof.put("id", it) }
                    showProfileDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "save").put("profile", prof)) }
                        reload()
                    }
                }) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showProfileDialog = false }) { Text(t(814), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    if (showSubDialog) {
        AlertDialog(
            onDismissRequest = { showSubDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1030), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruInputField(value = subName, onValueChange = { subName = it }, placeholder = t(823))
                    UtaruInputField(value = subUrl, onValueChange = { subUrl = it }, placeholder = t(1031))
                    Text(t(1032), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = subHours, onValueChange = { subHours = it.filter(Char::isDigit) }, placeholder = "24")
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = subUrl.isNotBlank(), accent = true, onClick = {
                    showSubDialog = false
                    scope.launch {
                        repo.runAuthed { b, tok ->
                            repo.api.post(b, "proxy", tok, JSONObject().put("action", "subscribe").put("name", subName.trim()).put("url", subUrl.trim()).put("hours", subHours.toIntOrNull() ?: 24))
                        }
                        reload()
                    }
                }) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showSubDialog = false }) { Text(t(814), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    if (showRoutingDialog) {
        AlertDialog(
            onDismissRequest = { showRoutingDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1033), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SwitchLine(t(1034), rAuto) { rAuto = it }
                    SwitchLine(t(1035), rFallback) { rFallback = it }
                    SwitchLine(t(1036), rRestore) { rRestore = it }
                    SwitchLine(t(1037), rBlock) { rBlock = it }
                    SwitchLine(t(1038), rLocal) { rLocal = it }
                    SwitchLine(t(1039), rDns) { rDns = it }
                    Text(t(1040), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(onClick = { rStrategy = "order" }, selected = rStrategy == "order") { Text(t(1041), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { rStrategy = "latency" }, selected = rStrategy == "latency") { Text(t(1042), style = MaterialTheme.typography.labelSmall) }
                    }
                    Text(t(1043), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = rInterval, onValueChange = { rInterval = it.filter(Char::isDigit) })
                    Text(t(1044), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(value = rExclude, onValueChange = { rExclude = it }, singleLine = false, minLines = 2, maxLines = 4, monospace = true)
                }
            },
            confirmButton = {
                UtaruActionButton(accent = true, onClick = {
                    showRoutingDialog = false
                    val excl = rExclude.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    val s = JSONObject()
                        .put("block", rBlock).put("local", rLocal).put("dns", rDns)
                        .put("automatic", rAuto).put("fallback", rFallback).put("restore", rRestore)
                        .put("strategy", rStrategy)
                        .put("interval", (rInterval.toIntOrNull() ?: 60).coerceIn(15, 3600))
                        .put("exclude", JSONArray(excl))
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "settings").put("settings", s)) }
                        reload()
                    }
                }) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showRoutingDialog = false }) { Text(t(814), style = MaterialTheme.typography.bodySmall) } },
        )
    }
}

// ==================== SKILLS & PLUGINS TABS ====================

@Composable
fun SettingsPackagesTab(kind: String, repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var items by remember(kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var trashItems by remember(kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var pluginsList by remember(kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var showTrash by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var newPkgName by remember { mutableStateOf("") }
    var showGithubImport by remember { mutableStateOf(false) }
    var githubUrl by remember { mutableStateOf("") }
    var pendingInstall by remember { mutableStateOf<Pair<String, List<JSONObject>>?>(null) } // (suggestedId, files)
    var installName by remember { mutableStateOf("") }
    var editPkg by remember { mutableStateOf<Triple<String, String?, List<JSONObject>>?>(null) }
    var selectedFileIdx by remember { mutableIntStateOf(0) }
    var decodedDraft by remember { mutableStateOf("") }
    var previewPlugin by remember { mutableStateOf<JSONObject?>(null) }

    fun decodeBase64Utf8(raw: String): String =
        runCatching { String(Base64.decode(raw, Base64.DEFAULT), Charsets.UTF_8) }.getOrDefault(raw)

    fun encodeUtf8Base64(text: String): String =
        Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun reload() {
        scope.launch {
            items = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "list"))
            }?.optJSONArray("items").toObjectList()
            trashItems = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "trash"))
            }?.optJSONArray("items").toObjectList()
            if (kind == "plugins") {
                // Server returns top-level JSONArray for plugins/list!
                pluginsList = repo.runAuthed { b, tok ->
                    repo.api.postArray(b, "plugins", tok, JSONObject().put("action", "list"))
                }.toObjectList()
            }
        }
    }
    LaunchedEffect(kind) { reload() }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } } ?: return@launch
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val unpacked = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "unpack").put("data", b64))
            }
            val files = unpacked?.optJSONArray("files").toObjectList()
            if (files.isNotEmpty()) {
                val suggested = unpacked?.optString("suggested").orEmpty().ifBlank { "imported" }
                installName = suggested
                pendingInstall = suggested to files
            }
        }
    }

    val q = search.trim().lowercase()
    val filteredSkills = items.filter {
        q.isEmpty() || it.optString("name").lowercase().contains(q) || it.optString("id").lowercase().contains(q) || it.optString("description").lowercase().contains(q)
    }
    val filteredPlugins = pluginsList.filter {
        q.isEmpty() || it.optString("name").lowercase().contains(q) || it.optString("id").lowercase().contains(q) || it.optString("description").lowercase().contains(q)
    }

    fun openPackageEditor(id: String) {
        scope.launch {
            val opened = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id)) }
            val files = opened?.optJSONArray("files").toObjectList()
            if (files.isNotEmpty()) {
                selectedFileIdx = 0
                decodedDraft = decodeBase64Utf8(files[0].optString("data"))
                editPkg = Triple(id, opened?.optString("version"), files)
            }
        }
    }

    fun exportPackage(id: String, label: String) {
        scope.launch {
            val bytes = repo.runAuthed { b, tok -> repo.api.exportPackageZip(b, tok, kind, id) } ?: return@launch
            val dlDir = File(context.cacheDir, "downloads").apply { mkdirs() }
            val file = File(dlDir, "${label.replace(Regex("[^A-Za-z0-9._-]"), "_")}.zip")
            withContext(Dispatchers.IO) { file.writeBytes(bytes) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            runCatching {
                context.startActivity(Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
            }
        }
    }

    fun deletePackage(id: String) {
        scope.launch {
            val opened = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id)) }
            val body = JSONObject().put("kind", kind).put("action", "delete").put("id", id)
            opened?.optString("version")?.takeIf { it.isNotBlank() }?.let { body.put("version", it) }
            repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, body) }
            reload()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        UtaruInputField(value = search, onValueChange = { search = it }, placeholder = t(1345))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UtaruActionButton(accent = true, onClick = { newPkgName = ""; showCreate = true }) {
                Text(if (kind == "skills") t(1337) else t(1338), style = MaterialTheme.typography.labelSmall)
            }
            UtaruActionButton(onClick = { githubUrl = ""; showGithubImport = true }) { Text(t(1341), style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) }) { Text("ZIP", style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(onClick = { showTrash = true }) { Text("${t(1342)} (${trashItems.size})", style = MaterialTheme.typography.labelSmall) }
        }

        if (kind == "plugins") {
            // Single unified web .plugin-card list (no duplicate package cards!)
            val activeCount = pluginsList.count { !it.has("error") && it.optBoolean("active") }
            val totalTokens = pluginsList.filter { !it.has("error") && it.optBoolean("active") }.sumOf { it.optInt("tokens", 0) }
            if (pluginsList.isNotEmpty()) {
                Text(t(963, "count" to activeCount, "tokens" to totalTokens), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                if (totalTokens > 10_000) {
                    Text(t(964), style = MaterialTheme.typography.labelSmall, color = p.warning)
                }
            }
            if (filteredPlugins.isEmpty()) {
                Text(if (search.isNotBlank()) t(1347) else t(1346), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            } else {
                filteredPlugins.forEachIndexed { idx, pl ->
                    val id = pl.optString("id")
                    val name = pl.optString("name", id).ifBlank { id }
                    val version = pl.optString("version")
                    val author = pl.optString("author")
                    val desc = pl.optString("description")
                    val err = pl.optString("error")
                    val active = pl.optBoolean("active")
                    val hasHooks = pl.optBoolean("hasHooks")
                    val portableHooks = pl.optBoolean("portableHooks")
                    val hasMcp = pl.optBoolean("hasMcp")
                    val mcpNames = pl.optJSONArray("mcpNames").toStringList()
                    val fullIdx = pluginsList.indexOfFirst { it.optString("id") == id }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.dp, p.border, RoundedCornerShape(9.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (version.isNotBlank()) {
                                Text(version, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            }
                            if (fullIdx > 0) {
                                UtaruIconBtn(onClick = {
                                    val ids = pluginsList.map { it.optString("id") }.toMutableList()
                                    ids.removeAt(fullIdx); ids.add(fullIdx - 1, id)
                                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                                }, size = 24.dp) { Icon(Icons.Rounded.ArrowUpward, t(974, "name" to name), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                            }
                            if (fullIdx in 0 until pluginsList.lastIndex) {
                                UtaruIconBtn(onClick = {
                                    val ids = pluginsList.map { it.optString("id") }.toMutableList()
                                    ids.removeAt(fullIdx); ids.add(fullIdx + 1, id)
                                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                                }, size = 24.dp) { Icon(Icons.Rounded.ArrowDownward, t(975, "name" to name), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                            }
                        }
                        val sub = listOfNotNull(id.takeIf { it != name }, author.takeIf { it.isNotBlank() }).joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                        if (hasHooks || hasMcp) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (hasHooks) {
                                    Text(
                                        text = t(if (portableHooks) 1336 else 1290),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.warning,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.warning.copy(alpha = 0.12f))
                                            .border(1.dp, p.warning.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                                if (hasMcp) {
                                    val suffix = if (mcpNames.isNotEmpty()) " (${mcpNames.joinToString(", ")})" else ""
                                    Text(
                                        text = t(1291) + suffix,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.warning,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.warning.copy(alpha = 0.12f))
                                            .border(1.dp, p.warning.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (err.isNotBlank()) {
                            Text(err, style = MaterialTheme.typography.labelSmall, color = p.error)
                        } else {
                            Text(
                                t(965, "count" to pl.optInt("count", pl.optInt("files", 0)), "size" to pl.optInt("bytes", 0), "tokens" to pl.optInt("tokens", 0)),
                                style = MaterialTheme.typography.labelSmall,
                                color = winInk.muted,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (err.isBlank()) {
                                    UtaruActionButton(onClick = {
                                        scope.launch {
                                            previewPlugin = repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "preview").put("id", id)) }
                                        }
                                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(966), style = MaterialTheme.typography.labelSmall) }
                                }
                                UtaruActionButton(onClick = { openPackageEditor(id) }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) {
                                    Text(t(597), style = MaterialTheme.typography.labelSmall)
                                }
                                UtaruActionButton(onClick = { exportPackage(id, name) }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) {
                                    Text(t(1350), style = MaterialTheme.typography.labelSmall)
                                }
                                UtaruIconBtn(onClick = { deletePackage(id) }, size = 26.dp) {
                                    Icon(Icons.Rounded.Delete, t(1351), tint = p.error, modifier = Modifier.size(15.dp))
                                }
                            }
                            if (err.isBlank()) {
                                Checkbox(
                                    checked = active,
                                    onCheckedChange = { next ->
                                        scope.launch {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "set").put("id", id).put("value", next)) }
                                            reload()
                                        }
                                    },
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Skills list (.plugin-card with /skills/<id>/SKILL.md + Edit/Export/Delete)
            if (filteredSkills.isEmpty()) {
                Text(if (search.isNotBlank()) t(1347) else t(1346), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            } else {
                filteredSkills.forEach { itObj ->
                    val id = itObj.optString("id", itObj.optString("name"))
                    val label = itObj.optString("name", id).ifBlank { id }
                    val desc = itObj.optString("description")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.dp, p.border, RoundedCornerShape(9.dp))
                            .padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                        Text("/skills/$id/SKILL.md", style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                        if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UtaruActionButton(onClick = { openPackageEditor(id) }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) {
                                Text(t(597), style = MaterialTheme.typography.labelSmall)
                            }
                            UtaruActionButton(onClick = { exportPackage(id, label) }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) {
                                Text(t(1350), style = MaterialTheme.typography.labelSmall)
                            }
                            UtaruIconBtn(onClick = { deletePackage(id) }, size = 26.dp) {
                                Icon(Icons.Rounded.Delete, t(1351), tint = p.error, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(if (kind == "skills") t(1337) else t(1338), style = MaterialTheme.typography.titleSmall) },
            text = { UtaruInputField(value = newPkgName, onValueChange = { newPkgName = it }, placeholder = t(1358)) },
            confirmButton = {
                UtaruActionButton(enabled = newPkgName.isNotBlank(), accent = true, onClick = {
                    val pkgId = newPkgName.trim()
                    showCreate = false
                    val scaffold = JSONArray()
                    if (kind == "skills") {
                        scaffold.put(JSONObject().put("path", "SKILL.md").put("data", encodeUtf8Base64("---\nname: $pkgId\ndescription: \n---\n\n# $pkgId\n")))
                    } else {
                        scaffold.put(JSONObject().put("path", "plugin.json").put("data", encodeUtf8Base64("{\n  \"name\": \"$pkgId\",\n  \"version\": \"0.1.0\"\n}\n")))
                        scaffold.put(JSONObject().put("path", "rules/AGENTS.md").put("data", encodeUtf8Base64("# $pkgId\n")))
                    }
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "save").put("id", pkgId).put("files", scaffold)) }
                        reload()
                    }
                }) { Text(t(299), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showCreate = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    if (showGithubImport) {
        AlertDialog(
            onDismissRequest = { showGithubImport = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1341), style = MaterialTheme.typography.titleSmall) },
            text = { UtaruInputField(value = githubUrl, onValueChange = { githubUrl = it }, placeholder = t(1359)) },
            confirmButton = {
                UtaruActionButton(enabled = githubUrl.isNotBlank(), accent = true, onClick = {
                    val url = githubUrl.trim(); showGithubImport = false
                    scope.launch {
                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "github").put("url", url)) }
                        val files = res?.optJSONArray("files").toObjectList()
                        if (files.isNotEmpty()) {
                            val sug = res?.optString("suggested").orEmpty().ifBlank { url.substringAfterLast('/') }
                            installName = sug
                            pendingInstall = sug to files
                        }
                    }
                }) { Text(t(1376), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showGithubImport = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Install review modal — actually calls action: "save" so imports work!
    pendingInstall?.let { (_, files) ->
        AlertDialog(
            onDismissRequest = { pendingInstall = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1376), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t(1377), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    UtaruInputField(value = installName, onValueChange = { installName = it }, placeholder = t(1358))
                    Text("${t(1363)}: ${files.size}", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = installName.isNotBlank(), accent = true, onClick = {
                    val id = installName.trim(); val arr = JSONArray().apply { files.forEach { put(it) } }
                    val existingList = if (kind == "plugins") pluginsList else items
                    val isExisting = existingList.any { it.optString("id") == id }
                    pendingInstall = null
                    scope.launch {
                        val saveBody = JSONObject().put("kind", kind).put("action", "save").put("id", id).put("files", arr)
                        if (isExisting) {
                            val opened = repo.runAuthed { b, tok ->
                                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id))
                            }
                            opened?.optString("version")?.takeIf { it.isNotBlank() }?.let { saveBody.put("version", it) }
                        }
                        repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, saveBody) }
                        reload()
                    }
                }) { Text(t(1376), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { pendingInstall = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    if (showTrash) {
        AlertDialog(
            onDismissRequest = { showTrash = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(t(1342), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (trashItems.isEmpty()) Text(t(1356), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    trashItems.forEach { tr ->
                        // Server requires `ticket` for restore & purge — NOT `id`!
                        val ticket = tr.optString("ticket").ifBlank { tr.optString("id") }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr.optString("name", ticket), style = MaterialTheme.typography.bodySmall, color = winInk.fg, modifier = Modifier.weight(1f))
                            UtaruIconBtn(onClick = {
                                scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "restore").put("ticket", ticket)) }; reload() }
                            }, size = 24.dp) { Icon(Icons.Rounded.RestoreFromTrash, t(1353), tint = winInk.fg, modifier = Modifier.size(15.dp)) }
                            UtaruIconBtn(onClick = {
                                scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "purge").put("ticket", ticket)) }; reload() }
                            }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(1354), tint = p.error, modifier = Modifier.size(15.dp)) }
                        }
                    }
                }
            },
            confirmButton = { UtaruActionButton(onClick = { showTrash = false }) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Package file editor with proper Base64 decode & re-encode!
    editPkg?.let { (id, version, files) ->
        AlertDialog(
            onDismissRequest = { editPkg = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(id, style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        files.forEachIndexed { idx, f ->
                            UtaruActionButton(onClick = {
                                selectedFileIdx = idx
                                decodedDraft = decodeBase64Utf8(f.optString("data"))
                            }, selected = selectedFileIdx == idx) { Text(f.optString("path"), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    UtaruInputField(value = decodedDraft, onValueChange = { decodedDraft = it }, singleLine = false, minLines = 7, maxLines = 14, monospace = true)
                }
            },
            confirmButton = {
                UtaruActionButton(accent = true, onClick = {
                    val arr = JSONArray()
                    files.forEachIndexed { idx, f ->
                        val copy = JSONObject(f.toString())
                        if (idx == selectedFileIdx) copy.put("data", encodeUtf8Base64(decodedDraft))
                        arr.put(copy)
                    }
                    editPkg = null
                    scope.launch {
                        val body = JSONObject().put("kind", kind).put("action", "save").put("id", id).put("files", arr)
                        if (!version.isNullOrBlank()) body.put("version", version)
                        repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, body) }
                        reload()
                    }
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { editPkg = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    previewPlugin?.let { pv ->
        val pvFiles = pv.optJSONArray("files").toObjectList()
        AlertDialog(
            onDismissRequest = { previewPlugin = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(pv.optString("name", t(966)), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pvFiles.isNotEmpty()) {
                        pvFiles.forEach { f ->
                            Text(f.optString("path"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                            Text(
                                f.optString("text"),
                                style = UtaruMonoStyle.copy(fontSize = 11.sp),
                                color = p.inputInk.fg,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.input).padding(8.dp),
                            )
                        }
                    } else {
                        val rules = pv.optString("rules", pv.optString("content"))
                        if (rules.isNotBlank()) Text(rules, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.fg)
                        else Text(pv.toString(2), style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                    }
                }
            },
            confirmButton = { UtaruActionButton(onClick = { previewPlugin = null }) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
        )
    }
}

// ==================== VAULT TAB ====================

@Composable
fun SettingsVaultTab(repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<JSONObject?>(null) }
    var pollGithub by remember { mutableStateOf(false) }
    val testFeedback = remember { androidx.compose.runtime.mutableStateMapOf<String, Pair<Boolean, String>>() }

    var showMcpDialog by remember { mutableStateOf(false) }
    var mcpOrig by remember { mutableStateOf<String?>(null) }
    var mcpName by remember { mutableStateOf("") }
    var mcpKind by remember { mutableStateOf("remote") }
    var mcpUrl by remember { mutableStateOf("") }
    var mcpBearer by remember { mutableStateOf("") }
    var mcpClientId by remember { mutableStateOf("") }
    var mcpClientSecret by remember { mutableStateOf("") }
    var mcpCommand by remember { mutableStateOf("") }
    var mcpArgs by remember { mutableStateOf("") }

    var showOauthDialog by remember { mutableStateOf<String?>(null) }
    var oauthState by remember { mutableStateOf("") }
    var oauthCode by remember { mutableStateOf("") }

    var showSshDialog by remember { mutableStateOf(false) }
    var sshOrig by remember { mutableStateOf<String?>(null) }
    var sshName by remember { mutableStateOf("") }
    var sshHost by remember { mutableStateOf("") }
    var sshPort by remember { mutableStateOf("22") }
    var sshUser by remember { mutableStateOf("") }
    var sshAuth by remember { mutableStateOf("password") }
    var sshSecret by remember { mutableStateOf("") }
    var sshPassphrase by remember { mutableStateOf("") }
    var sshDesc by remember { mutableStateOf("") }

    var showSecDialog by remember { mutableStateOf(false) }
    var secOrig by remember { mutableStateOf<String?>(null) }
    var secName by remember { mutableStateOf("") }
    var secValue by remember { mutableStateOf("") }
    var secDesc by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
            data = res
            if (res?.optJSONObject("github")?.optBoolean("connected") == true) pollGithub = false
        }
    }
    LaunchedEffect(Unit) { reload() }

    // Poll GET /integrations every 2.5s while GitHub device login is running so code/url appear!
    LaunchedEffect(pollGithub) {
        while (pollGithub) {
            delay(2_500)
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
            if (res != null) {
                data = res
                val gh = res.optJSONObject("github")
                if (gh?.optBoolean("connected") == true || gh?.optString("state") == "idle") {
                    pollGithub = false
                }
            }
        }
    }

    val gh = data?.optJSONObject("github")
    val ghConnected = gh?.optBoolean("connected") == true
    val ghCode = gh?.optString("code").orEmpty()
    val ghUrl = gh?.optString("url").orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Apps -> GitHub (.vault-section)
        Text(t(575), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            UtaruStatusDot(if (ghConnected) p.success else winInk.muted, size = 8.dp)
            Text("GitHub", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg, modifier = Modifier.weight(1f))
            Text(if (ghConnected) t(894) else t(1006), style = MaterialTheme.typography.labelSmall, color = if (ghConnected) p.success else winInk.muted)
            if (!ghConnected) {
                UtaruActionButton(accent = true, onClick = {
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/login", tok) }
                        pollGithub = true
                        reload()
                    }
                }, padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) { Text(t(37), style = MaterialTheme.typography.labelSmall) }
            } else {
                UtaruIconBtn(onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/logout", tok) }; reload() }
                }, size = 26.dp) { Icon(Icons.Rounded.Close, t(223), tint = p.error, modifier = Modifier.size(16.dp)) }
            }
        }
        if (!ghConnected && ghCode.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.code).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(ghCode, style = UtaruMonoStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = p.codeInk.fg)
                UtaruIconBtn(onClick = { copyTextToClipboard(context, "gh-code", ghCode, t(43)) }) {
                    Icon(Icons.Rounded.ContentCopy, t(43), tint = p.codeInk.fg, modifier = Modifier.size(15.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (ghUrl.startsWith("https://")) {
                    UtaruActionButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, ghUrl.toUri())) } }) {
                        Text(t(226), style = MaterialTheme.typography.labelSmall)
                    }
                }
                UtaruActionButton(onClick = {
                    pollGithub = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/cancel", tok) }; reload() }
                }) { Text(t(12), style = MaterialTheme.typography.labelSmall) }
            }
        }

        // MCP servers (.vault-section)
        UtaruDivider()
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("MCP", style = MaterialTheme.typography.titleSmall, color = winInk.fg)
            UtaruIconBtn(onClick = {
                mcpOrig = null; mcpName = ""; mcpKind = "remote"; mcpUrl = ""; mcpBearer = ""; mcpClientId = ""; mcpClientSecret = ""; mcpCommand = ""; mcpArgs = ""
                showMcpDialog = true
            }, size = 28.dp) { Icon(Icons.Rounded.Add, t(240), tint = winInk.fg, modifier = Modifier.size(18.dp)) }
        }
        val mcps = data?.optJSONArray("mcp").toObjectList()
        if (mcps.isEmpty()) Text(t(593), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
        mcps.forEach { m ->
            val name = m.optString("name")
            val fb = testFeedback["mcp:$name"]
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (fb != null) UtaruStatusDot(if (fb.first) p.success else p.error, size = 8.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                    Text(fb?.second ?: m.optString("kind"), style = MaterialTheme.typography.labelSmall, color = if (fb?.first == false) p.error else winInk.muted)
                }
                if (m.optString("kind") == "remote") {
                    UtaruActionButton(onClick = {
                        scope.launch {
                            val res = repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/connect", tok, JSONObject().put("name", name)) }
                            val authUrl = res?.optString("url").orEmpty()
                            if (authUrl.startsWith("https://")) {
                                oauthState = ""; oauthCode = ""; showOauthDialog = authUrl
                            } else {
                                reload()
                            }
                        }
                    }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(739), style = MaterialTheme.typography.labelSmall) }
                }
                UtaruActionButton(onClick = {
                    scope.launch {
                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/test", tok, JSONObject().put("name", name)) }
                        val ok = res?.optBoolean("ok") == true
                        testFeedback["mcp:$name"] = ok to (if (ok) t(353) else res?.optString("error").orEmpty().ifBlank { t(354) })
                    }
                }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(612), style = MaterialTheme.typography.labelSmall) }
                UtaruIconBtn(onClick = {
                    mcpOrig = name; mcpName = name; mcpKind = m.optString("kind", "remote"); mcpUrl = m.optString("url")
                    mcpBearer = ""; mcpClientId = m.optString("clientId"); mcpClientSecret = ""
                    mcpCommand = m.optString("command"); mcpArgs = m.optJSONArray("args").toStringList().joinToString(" ")
                    showMcpDialog = true
                }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                UtaruIconBtn(onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/remove", tok, JSONObject().put("name", name)) }; reload() }
                }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp)) }
            }
        }

        // SSH connections (.vault-section)
        UtaruDivider()
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t(576), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
            UtaruIconBtn(onClick = {
                sshOrig = null; sshName = ""; sshHost = ""; sshPort = "22"; sshUser = ""; sshAuth = "password"; sshSecret = ""; sshPassphrase = ""; sshDesc = ""
                showSshDialog = true
            }, size = 28.dp) { Icon(Icons.Rounded.Add, t(587), tint = winInk.fg, modifier = Modifier.size(18.dp)) }
        }
        val sshes = data?.optJSONArray("ssh").toObjectList()
        if (sshes.isEmpty()) Text(t(591), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
        sshes.forEach { s ->
            val name = s.optString("name")
            val fb = testFeedback["ssh:$name"]
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (fb != null) UtaruStatusDot(if (fb.first) p.success else p.error, size = 8.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                    Text(fb?.second ?: "${s.optString("username")}@${s.optString("host")}:${s.optInt("port", 22)}", style = MaterialTheme.typography.labelSmall, color = if (fb?.first == false) p.error else winInk.muted)
                }
                UtaruActionButton(onClick = {
                    scope.launch {
                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/test", tok, JSONObject().put("name", name)) }
                        val ok = res?.optBoolean("ok") == true
                        testFeedback["ssh:$name"] = ok to (if (ok) t(353) else res?.optString("error").orEmpty().ifBlank { t(354) })
                    }
                }, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) { Text(t(612), style = MaterialTheme.typography.labelSmall) }
                UtaruIconBtn(onClick = {
                    sshOrig = name; sshName = name; sshHost = s.optString("host"); sshPort = s.optInt("port", 22).toString()
                    sshUser = s.optString("username"); sshAuth = s.optString("authType", "password"); sshSecret = ""; sshPassphrase = ""; sshDesc = s.optString("description")
                    showSshDialog = true
                }, size = 24.dp) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(14.dp)) }
                UtaruIconBtn(onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/remove", tok, JSONObject().put("name", name)) }; reload() }
                }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp)) }
            }
        }

        // Secrets (.vault-section)
        UtaruDivider()
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(t(577), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
            UtaruIconBtn(onClick = { secOrig = null; secName = ""; secValue = ""; secDesc = ""; showSecDialog = true }, size = 28.dp) {
                Icon(Icons.Rounded.Add, t(590), tint = winInk.fg, modifier = Modifier.size(18.dp))
            }
        }
        val secs = data?.optJSONArray("secrets").toObjectList()
        if (secs.isEmpty()) Text(t(592), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
        secs.forEach { sc ->
            val name = sc.optString("name")
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                    val desc = sc.optString("description")
                    if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
                UtaruIconBtn(onClick = { secOrig = name; secName = name; secValue = ""; secDesc = sc.optString("description"); showSecDialog = true }, size = 24.dp) {
                    Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(14.dp))
                }
                UtaruIconBtn(onClick = {
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/remove", tok, JSONObject().put("name", name)) }; reload() }
                }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp)) }
            }
        }
    }

    // MCP dialog
    if (showMcpDialog) {
        val cbUrl = repo.currentBaseUrl()?.let { "$it/api/integrations/oauth/callback" }.orEmpty()
        AlertDialog(
            onDismissRequest = { showMcpDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(if (mcpOrig == null) "MCP" else t(598), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruInputField(value = mcpName, onValueChange = { mcpName = it }, placeholder = t(578))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(onClick = { mcpKind = "remote" }, selected = mcpKind == "remote") { Text("Remote", style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { mcpKind = "local" }, selected = mcpKind == "local") { Text("Local", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (mcpKind == "remote") {
                        UtaruInputField(value = mcpUrl, onValueChange = { mcpUrl = it }, placeholder = "https://...")
                        UtaruInputField(value = mcpBearer, onValueChange = { mcpBearer = it }, placeholder = if (mcpOrig != null) t(601) else "Bearer token", visualTransformation = PasswordVisualTransformation())
                        UtaruInputField(value = mcpClientId, onValueChange = { mcpClientId = it }, placeholder = "OAuth Client ID")
                        UtaruInputField(value = mcpClientSecret, onValueChange = { mcpClientSecret = it }, placeholder = if (mcpOrig != null) t(601) else "OAuth Client Secret", visualTransformation = PasswordVisualTransformation())
                        if (cbUrl.isNotBlank()) {
                            Text("Callback: $cbUrl", style = UtaruMonoStyle.copy(fontSize = 10.sp), color = winInk.muted)
                        }
                    } else {
                        UtaruInputField(value = mcpCommand, onValueChange = { mcpCommand = it }, placeholder = "Command")
                        UtaruInputField(value = mcpArgs, onValueChange = { mcpArgs = it }, placeholder = "Args (space-separated)")
                    }
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = mcpName.isNotBlank(), accent = true, onClick = {
                    val body = JSONObject().put("name", mcpName.trim()).put("kind", mcpKind)
                    if (mcpOrig != null) body.put("originalName", mcpOrig)
                    if (mcpKind == "remote") {
                        body.put("url", mcpUrl.trim())
                        if (mcpBearer.isNotBlank()) body.put("bearer", mcpBearer.trim())
                        if (mcpClientId.isNotBlank()) body.put("clientId", mcpClientId.trim())
                        if (mcpClientSecret.isNotBlank()) body.put("clientSecret", mcpClientSecret.trim())
                    } else {
                        body.put("command", mcpCommand.trim())
                        val argList = mcpArgs.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        body.put("args", JSONArray(argList))
                    }
                    val path = if (mcpOrig == null) "integrations/mcp/add" else "integrations/mcp/update"
                    showMcpDialog = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, path, tok, body) }; reload() }
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showMcpDialog = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // MCP OAuth dialog
    showOauthDialog?.let { url ->
        AlertDialog(
            onDismissRequest = { showOauthDialog = null },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text("MCP OAuth", style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruActionButton(accent = true, onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }) {
                        Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(14.dp))
                        Text(t(24), style = MaterialTheme.typography.bodySmall)
                    }
                    UtaruInputField(value = oauthState, onValueChange = { oauthState = it }, placeholder = "state")
                    UtaruInputField(value = oauthCode, onValueChange = { oauthCode = it }, placeholder = "code")
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = oauthState.isNotBlank() && oauthCode.isNotBlank(), accent = true, onClick = {
                    val st = oauthState.trim(); val cd = oauthCode.trim()
                    showOauthDialog = null
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/oauth/complete", tok, JSONObject().put("state", st).put("code", cd)) }; reload() }
                }) { Text(t(251), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showOauthDialog = null }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // SSH dialog
    if (showSshDialog) {
        AlertDialog(
            onDismissRequest = { showSshDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(if (sshOrig == null) t(587) else t(599), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruInputField(value = sshName, onValueChange = { sshName = it }, placeholder = t(578))
                    UtaruInputField(value = sshHost, onValueChange = { sshHost = it }, placeholder = t(579))
                    UtaruInputField(value = sshPort, onValueChange = { sshPort = it.filter(Char::isDigit) }, placeholder = t(580))
                    UtaruInputField(value = sshUser, onValueChange = { sshUser = it }, placeholder = t(581))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(onClick = { sshAuth = "password" }, selected = sshAuth == "password") { Text(t(594), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { sshAuth = "key" }, selected = sshAuth == "key") { Text(t(595), style = MaterialTheme.typography.labelSmall) }
                    }
                    UtaruInputField(
                        value = sshSecret,
                        onValueChange = { sshSecret = it },
                        placeholder = if (sshOrig != null) t(601) else if (sshAuth == "key") t(584) else t(583),
                        singleLine = sshAuth != "key",
                        minLines = if (sshAuth == "key") 3 else 1,
                        visualTransformation = if (sshAuth == "key") androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                    )
                    if (sshAuth == "key") {
                        UtaruInputField(value = sshPassphrase, onValueChange = { sshPassphrase = it }, placeholder = t(585), visualTransformation = PasswordVisualTransformation())
                    }
                    UtaruInputField(value = sshDesc, onValueChange = { sshDesc = it }, placeholder = t(586))
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = sshName.isNotBlank() && sshHost.isNotBlank() && sshUser.isNotBlank(), accent = true, onClick = {
                    val body = JSONObject()
                        .put("name", sshName.trim()).put("host", sshHost.trim()).put("port", sshPort.toIntOrNull() ?: 22)
                        .put("username", sshUser.trim()).put("authType", sshAuth).put("description", sshDesc.trim())
                    if (sshOrig != null) body.put("originalName", sshOrig)
                    if (sshSecret.isNotBlank()) body.put("secret", sshSecret)
                    if (sshPassphrase.isNotBlank()) body.put("passphrase", sshPassphrase)
                    val path = if (sshOrig == null) "integrations/ssh/add" else "integrations/ssh/update"
                    showSshDialog = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, path, tok, body) }; reload() }
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showSshDialog = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }

    // Secret dialog
    if (showSecDialog) {
        AlertDialog(
            onDismissRequest = { showSecDialog = false },
            containerColor = p.windows,
            titleContentColor = winInk.fg,
            textContentColor = winInk.fg,
            title = { Text(if (secOrig == null) t(590) else t(600), style = MaterialTheme.typography.titleSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruInputField(value = secName, onValueChange = { secName = it }, placeholder = t(588))
                    UtaruInputField(value = secValue, onValueChange = { secValue = it }, placeholder = if (secOrig != null) t(601) else t(589), visualTransformation = PasswordVisualTransformation())
                    UtaruInputField(value = secDesc, onValueChange = { secDesc = it }, placeholder = t(586))
                }
            },
            confirmButton = {
                UtaruActionButton(enabled = secName.isNotBlank(), accent = true, onClick = {
                    val body = JSONObject().put("name", secName.trim()).put("description", secDesc.trim())
                    if (secOrig != null) body.put("originalName", secOrig)
                    if (secValue.isNotBlank()) body.put("value", secValue)
                    val path = if (secOrig == null) "integrations/secrets/add" else "integrations/secrets/update"
                    showSecDialog = false
                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, path, tok, body) }; reload() }
                }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
            dismissButton = { UtaruActionButton(onClick = { showSecDialog = false }) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
        )
    }
}

@Composable
internal fun SwitchLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val winInk = LocalUtaruColors.current.windowInk
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = winInk.fg, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
