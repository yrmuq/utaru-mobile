package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.yrmuq.utaru.mobile.data.I18n
import io.github.yrmuq.utaru.mobile.data.serverErrorLabel
import io.github.yrmuq.utaru.mobile.data.proxyProblemLabel
import io.github.yrmuq.utaru.mobile.data.proxyTestLatency
import io.github.yrmuq.utaru.mobile.data.savedProxyProfileId
import io.github.yrmuq.utaru.mobile.data.JsonParsers.optStringOrNull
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
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private fun formatEpochSeconds(seconds: Long): String {
    if (seconds <= 0L) return ""
    val ms = if (seconds < 10_000_000_000L) seconds * 1000L else seconds
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.getDefault()).format(Date(ms))
}

private fun proxyLogEventId(kind: String): Int = when (kind) {
    "connected" -> 1008
    "disconnected" -> 1006
    "lost" -> 1080
    "restored" -> 1081
    "switched" -> 1082
    "subscription" -> 1083
    "update" -> 1084
    "install" -> 1063
    "rollback" -> 1064
    "refreshed" -> 1065
    else -> 1009
}

// ==================== PROXY TAB ====================

@Composable
fun SettingsProxyTab(repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf<JSONObject?>(null) }
    var busyAction by remember { mutableStateOf<String?>(null) }
    var showLogs by remember { mutableStateOf(false) }

    // Profile editor state
    var showProfileDialog by remember { mutableStateOf(false) }
    var editingProfileId by remember { mutableStateOf<String?>(null) }
    var pReadonly by remember { mutableStateOf(false) }
    var pHasSecret by remember { mutableStateOf(false) }
    var pShowSecrets by remember { mutableStateOf(false) }
    var pType by remember { mutableStateOf("xray") }
    var pMode by remember { mutableStateOf("link") }
    var pName by remember { mutableStateOf("") }
    var pLink by remember { mutableStateOf("") }
    var pJson by remember { mutableStateOf("") }
    var pProtocol by remember { mutableStateOf("vless") }
    var pAddress by remember { mutableStateOf("") }
    var pPort by remember { mutableStateOf("443") }
    var pUuid by remember { mutableStateOf("") }
    var pEncryption by remember { mutableStateOf("none") }
    var pCipher by remember { mutableStateOf("aes-256-gcm") }
    var pFlow by remember { mutableStateOf("") }
    var pNetwork by remember { mutableStateOf("raw") }
    var pSecurity by remember { mutableStateOf("tls") }
    var pHttpSecurity by remember { mutableStateOf("none") }
    var pSni by remember { mutableStateOf("") }
    var pFp by remember { mutableStateOf("chrome") }
    var pAlpn by remember { mutableStateOf("") }
    var pPbk by remember { mutableStateOf("") }
    var pSid by remember { mutableStateOf("") }
    var pSpx by remember { mutableStateOf("") }
    var pPqv by remember { mutableStateOf("") }
    var pHost by remember { mutableStateOf("") }
    var pPath by remember { mutableStateOf("/") }
    var pXhttpMode by remember { mutableStateOf("auto") }
    var pExtra by remember { mutableStateOf("") }
    var pGrpcService by remember { mutableStateOf("") }
    var pGrpcAuthority by remember { mutableStateOf("") }
    var pGrpcMode by remember { mutableStateOf("gun") }
    var pKcpSeed by remember { mutableStateOf("") }
    var pUser by remember { mutableStateOf("") }
    var pPass by remember { mutableStateOf("") }

    var showSubDialog by remember { mutableStateOf(false) }
    var subName by remember { mutableStateOf("") }
    var subUrl by remember { mutableStateOf("") }
    var subShowUrl by remember { mutableStateOf(false) }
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

    var confirmRemove by remember { mutableStateOf<Triple<String, String, String>?>(null) } // (action, id, name)

    var refreshError by remember { mutableStateOf<String?>(null) }
    var readVersion by remember { mutableIntStateOf(0) }
    var lastTest by remember { mutableStateOf<String?>(null) }

    suspend fun refreshProxy() {
        val version = ++readVersion
        var error: String? = null
        val result = repo.runAuthed(onError = { error = it }) { base, token ->
            repo.api.post(base, "proxy", token, JSONObject().put("action", "status"))
        }
        if (version != readVersion) return
        refreshError = if (result == null) error ?: t(13) else null
        if (result != null) status = result
    }

    fun reload() {
        scope.launch { refreshProxy() }
    }

    fun performAction(action: String, fields: JSONObject = JSONObject(), testName: String? = null) {
        if (busyAction != null && action != "disconnect") return
        scope.launch {
            busyAction = action
            lastTest = null
            try {
                fields.put("action", action)
                val response = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, fields) }
                if (busyAction != action) return@launch
                if (response?.has("profiles") == true) {
                    readVersion++
                    status = response
                    refreshError = null
                    if (testName != null) {
                        val ms = response.proxyTestLatency(fields.optString("id"))
                        lastTest = "$testName · " + (ms?.let { t(1045, "ms" to it) } ?: t(354))
                    }
                } else refreshProxy()
            } finally {
                if (busyAction == action) busyAction = null
            }
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                refreshProxy()
                delay(3_000)
            }
        }
    }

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
    val profiles = status?.optJSONArray("profiles").toObjectList()
    val activeId = status?.optStringOrNull("active")?.takeIf { it.isNotBlank() }.orEmpty()
    val desiredId = status?.optStringOrNull("desired")?.takeIf { it.isNotBlank() }.orEmpty()
    val currentProfile = profiles.firstOrNull { it.optString("id") == activeId }
        ?: profiles.firstOrNull { it.optString("id") == desiredId }
    val version = status?.optStringOrNull("version")?.takeIf { it.isNotBlank() }.orEmpty()
    val latest = status?.optStringOrNull("latest")?.takeIf { it.isNotBlank() }.orEmpty()
    val previous = status?.optStringOrNull("previous")?.takeIf { it.isNotBlank() }.orEmpty()
    val serverBusy = refreshError != null || busyAction != null || status?.optBoolean("busy") == true
    val settingsObj = status?.optJSONObject("settings") ?: JSONObject()

    fun profileInfoLine(prof: JSONObject): String {
        val checked = prof.optLong("checked", 0L)
        if (checked <= 0L) return ""
        val firstPart = if (prof.optBoolean("failed")) {
            t(proxyProblemLabel(prof.optStringOrNull("problemKind")) ?: 1009)
        } else {
            listOfNotNull(
                prof.optString("ip").takeIf { it.isNotBlank() },
                prof.optString("country").takeIf { it.isNotBlank() },
                prof.optInt("latency", -1).takeIf { it >= 0 }?.let { t(1045, "ms" to it) },
            ).joinToString(" · ")
        }
        return listOfNotNull(firstPart.takeIf { it.isNotBlank() }, formatEpochSeconds(checked).takeIf { it.isNotBlank() })
            .joinToString(" · ")
    }

    fun openNewProfile() {
        editingProfileId = null; pReadonly = false; pHasSecret = false; pShowSecrets = false
        pType = "xray"; pMode = "link"; pName = ""; pLink = ""; pJson = ""
        pProtocol = "vless"; pAddress = ""; pPort = "443"; pUuid = ""; pEncryption = "none"
        pCipher = "aes-256-gcm"; pFlow = ""; pNetwork = "raw"; pSecurity = "tls"; pHttpSecurity = "none"
        pSni = ""; pFp = "chrome"; pAlpn = ""; pPbk = ""; pSid = ""; pSpx = ""; pPqv = ""
        pHost = ""; pPath = "/"; pXhttpMode = "auto"; pExtra = ""
        pGrpcService = ""; pGrpcAuthority = ""; pGrpcMode = "gun"; pKcpSeed = ""
        pUser = ""; pPass = ""
        showProfileDialog = true
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        refreshError?.let { error ->
            Text(if (status == null) error else t(2451) + "\n" + error, color = p.error)
        }
        if (status == null) {
            if (refreshError == null) Text(t(2453), color = winInk.muted)
            return@Column
        }
        if (status?.optBoolean("unavailable") == true) {
            SettingsFieldset("Xray") {
                Text(t(1001), style = MaterialTheme.typography.bodySmall, color = p.warningText)
            }
            return
        }

        val problem = status?.optStringOrNull("problem")?.takeIf { it.isNotBlank() }.orEmpty()

        // 1. Status & Core card
        SettingsFieldset("Xray-core") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UtaruStatusDot(phaseDotColor, size = 9.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(phaseLabel, style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    if (currentProfile != null) {
                        Text(currentProfile.optString("name"), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = winInk.fg)
                        val info = profileInfoLine(currentProfile)
                        if (info.isNotBlank()) Text(info, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    }
                }
                if (desiredId.isNotBlank() || phase == "online" || phase == "connecting") {
                    UtaruActionButton(
                        danger = true,
                        onClick = { performAction("disconnect") },
                        padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    ) { Text(t(1005), style = MaterialTheme.typography.labelMedium) }
                } else if (profiles.isNotEmpty()) {
                    UtaruActionButton(
                        accent = true,
                        enabled = !serverBusy,
                        onClick = { performAction("connect", JSONObject().put("id", profiles.first().optString("id"))) },
                        padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                    ) { Text(t(1004), style = MaterialTheme.typography.labelMedium) }
                }
                UtaruIconBtn(onClick = ::reload, size = 38.dp) {
                    Icon(Icons.Rounded.Refresh, t(1061), tint = winInk.muted, modifier = Modifier.size(19.dp))
                }
            }

            if (problem.isNotBlank()) {
                val hint = if (problem == "UTR-636") proxyProblemLabel(status?.optStringOrNull("problemKind")) else null
                val label = hint ?: serverErrorLabel(problem)
                Text(label?.let { "$problem · " + t(it) } ?: problem, style = MaterialTheme.typography.bodySmall, color = p.error)
            }
            if (phase == "failed") {
                Text(t(if (settingsObj.optBoolean("block")) 1049 else 1050), style = MaterialTheme.typography.labelSmall, color = p.warningText)
            }
            lastTest?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = winInk.fg) }
            if (serverBusy && refreshError == null) {
                Text(t(if (busyAction == "install") 1051 else 1052), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            }

            UtaruDivider(alpha = 0.5f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(version.ifBlank { t(1053) }, style = MaterialTheme.typography.labelMedium, color = winInk.muted)
                if (latest.isNotBlank() && latest != version) {
                    Text("→ $latest", style = MaterialTheme.typography.labelMedium, color = p.success)
                }
            }

            if (version.isBlank()) {
                Text(t(1055), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruActionButton(
                    accent = true,
                    enabled = !serverBusy,
                    onClick = { performAction("install") },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(t(1054), style = MaterialTheme.typography.bodySmall) }
            } else {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UtaruActionButton(enabled = !serverBusy, onClick = { performAction("checkVersion") }) {
                        Text(t(1056), style = MaterialTheme.typography.labelMedium)
                    }
                    if (latest.isNotBlank() && latest != version) {
                        UtaruActionButton(accent = true, enabled = !serverBusy, onClick = { performAction("install") }) {
                            Text(t(1057), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (previous.isNotBlank()) {
                        UtaruActionButton(enabled = !serverBusy, onClick = { performAction("rollback") }) {
                            Text("${t(1058)} ($previous)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    UtaruActionButton(
                        enabled = !serverBusy,
                        onClick = {
                            rBlock = settingsObj.optBoolean("block")
                            rLocal = settingsObj.optBoolean("local", true)
                            rDns = settingsObj.optBoolean("dns", true)
                            rAuto = settingsObj.optBoolean("automatic")
                            rFallback = settingsObj.optBoolean("fallback")
                            rRestore = settingsObj.optBoolean("restore")
                            rStrategy = settingsObj.optString("strategy", "order")
                            rInterval = settingsObj.optInt("interval", 60).toString()
                            rExclude = settingsObj.optJSONArray("exclude").toStringList().joinToString("\n")
                            showRoutingDialog = true
                        },
                    ) { Text(t(1033), style = MaterialTheme.typography.labelMedium) }
                }
            }
        }

        // 2. Profiles list (2-row spacious cards)
        if (version.isNotBlank()) {
            SettingsFieldset(t(1059)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    UtaruActionButton(
                        accent = true,
                        enabled = !serverBusy,
                        onClick = ::openNewProfile,
                        padding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Text(t(1002), style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (profiles.isEmpty()) {
                    Text(t(2028), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                }
                profiles.forEachIndexed { idx, prof ->
                    val id = prof.optString("id")
                    val name = prof.optString("name", id)
                    val isActive = id == activeId
                    val isDesired = id == desiredId
                    val hasSub = !prof.optStringOrNull("sub").isNullOrBlank()
                    val dotCol = when {
                        isActive -> phaseDotColor
                        prof.optBoolean("failed") -> p.error
                        prof.optLong("checked", 0L) > 0L -> p.success
                        else -> winInk.muted
                    }
                    val protoRaw = prof.optString("protocol", prof.optString("type"))
                    val protoLabel = if (protoRaw.equals("socks", ignoreCase = true)) "SOCKS5" else protoRaw.uppercase()
                    val info = profileInfoLine(prof)

                    UtaruPanelCard(
                        backgroundColor = p.windows,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(11.dp),
                    ) {
                        // Row 1: dot + name + Check / Edit / Delete (38.dp targets)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UtaruStatusDot(dotCol, size = 8.dp)
                            Text(
                                name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (isActive || isDesired) FontWeight.Bold else FontWeight.SemiBold),
                                color = winInk.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            UtaruIconBtn(
                                enabled = !serverBusy,
                                onClick = {
                                    performAction("test", JSONObject().put("id", id), name)
                                },
                                size = 36.dp,
                            ) { Icon(Icons.Rounded.Refresh, t(1047), tint = winInk.muted, modifier = Modifier.size(18.dp)) }

                            UtaruIconBtn(
                                enabled = !serverBusy,
                                onClick = {
                                    scope.launch {
                                        val ins = repo.runAuthed { b, tok -> repo.api.post(b, "proxy", tok, JSONObject().put("action", "inspect").put("id", id)) }
                                        if (ins != null) {
                                            editingProfileId = id
                                            pReadonly = ins.optBoolean("readonly")
                                            pHasSecret = ins.optBoolean("hasSecret")
                                            pShowSecrets = false
                                            pType = ins.optString("type", "xray")
                                            pMode = ins.optString("mode", "link")
                                            pName = ins.optString("name", name)
                                            pJson = ins.optString("json")
                                            val f = ins.optJSONObject("fields") ?: JSONObject()
                                            pLink = f.optString("link")
                                            pProtocol = f.optString("protocol", "vless")
                                            pAddress = f.optString("address")
                                            pPort = f.optString("port", if (pType == "xray") "443" else if (pType == "http") "8080" else "1080")
                                            pUuid = f.optString("uuid", f.optString("password", f.optString("id")))
                                            pEncryption = f.optString("encryption", "none")
                                            pCipher = f.optString("cipher", if (pProtocol == "vmess") "auto" else "aes-256-gcm")
                                            pFlow = f.optString("flow")
                                            pNetwork = f.optString("network", "raw").ifBlank { "raw" }
                                            pSecurity = f.optString("security", if (pProtocol == "shadowsocks") "none" else "tls")
                                            pHttpSecurity = f.optString("security", "none")
                                            pSni = f.optString("sni")
                                            pFp = f.optString("fp", "chrome")
                                            pAlpn = f.optString("alpn")
                                            pPbk = f.optString("pbk")
                                            pSid = f.optString("sid")
                                            pSpx = f.optString("spx")
                                            pPqv = f.optString("pqv")
                                            pHost = f.optString("host")
                                            pPath = f.optString("path", "/")
                                            pXhttpMode = f.optString("mode", "auto")
                                            pExtra = f.optString("extra")
                                            pGrpcService = f.optString("serviceName")
                                            pGrpcAuthority = f.optString("authority")
                                            pGrpcMode = f.optString("mode", "gun")
                                            pKcpSeed = f.optString("seed")
                                            pUser = f.optString("username")
                                            pPass = ""
                                            showProfileDialog = true
                                        }
                                    }
                                },
                                size = 36.dp,
                            ) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(18.dp)) }

                            UtaruIconBtn(
                                danger = true,
                                enabled = !serverBusy && !isActive && !isDesired && !hasSub,
                                onClick = { confirmRemove = Triple("remove", id, name) },
                                size = 36.dp,
                            ) { Icon(Icons.Rounded.Delete, t(1069), modifier = Modifier.size(18.dp)) }
                        }

                        if (isDesired) {
                            Text(t(1046), style = MaterialTheme.typography.labelSmall, color = p.link)
                        }
                        if (info.isNotBlank()) {
                            Text(info, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        }

                        // Row 2: Connect + Protocol pill + Move ↑/↓
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!isActive && !isDesired) {
                                UtaruActionButton(
                                    accent = true,
                                    enabled = !serverBusy,
                                    onClick = { performAction("connect", JSONObject().put("id", id)) },
                                    padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) { Text(t(1004), style = MaterialTheme.typography.labelMedium) }
                            }
                            Text(
                                protoLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = winInk.muted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.buttons)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                            Spacer(Modifier.weight(1f))
                            UtaruIconBtn(
                                enabled = !serverBusy && idx > 0,
                                onClick = {
                                    val ids = profiles.map { it.optString("id") }.toMutableList()
                                    ids.removeAt(idx); ids.add(idx - 1, id)
                                    performAction("order", JSONObject().put("order", JSONArray(ids)))
                                },
                                size = 34.dp,
                            ) { Icon(Icons.Rounded.ArrowUpward, t(974, "name" to name), tint = winInk.muted, modifier = Modifier.size(17.dp)) }
                            UtaruIconBtn(
                                enabled = !serverBusy && idx < profiles.lastIndex,
                                onClick = {
                                    val ids = profiles.map { it.optString("id") }.toMutableList()
                                    ids.removeAt(idx); ids.add(idx + 1, id)
                                    performAction("order", JSONObject().put("order", JSONArray(ids)))
                                },
                                size = 34.dp,
                            ) { Icon(Icons.Rounded.ArrowDownward, t(975, "name" to name), tint = winInk.muted, modifier = Modifier.size(17.dp)) }
                        }
                    }
                }
            }

            // 3. Subscriptions card
            SettingsFieldset(t(1060)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    UtaruActionButton(
                        enabled = !serverBusy,
                        onClick = { subName = ""; subUrl = ""; subShowUrl = false; subHours = "24"; showSubDialog = true },
                        padding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Text(t(1030), style = MaterialTheme.typography.labelMedium)
                    }
                }
                val subs = status?.optJSONArray("subscriptions").toObjectList()
                subs.forEach { sub ->
                    val sid = sub.optString("id")
                    val sname = sub.optString("name", sid)
                    val nextTs = sub.optLong("next", 0L)
                    val isFailed = sub.optStringOrNull("failed")?.let { it.isNotBlank() && it != "false" } == true
                    UtaruPanelCard(
                        backgroundColor = p.windows,
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(11.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(sname, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                                if (nextTs > 0L) {
                                    Text(t(1062, "time" to formatEpochSeconds(nextTs)), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                }
                                if (isFailed) {
                                    Text(t(1637), style = MaterialTheme.typography.labelSmall, color = p.error)
                                }
                            }
                            UtaruIconBtn(
                                enabled = !serverBusy,
                                onClick = { performAction("refresh", JSONObject().put("id", sid)) },
                                size = 36.dp,
                            ) { Icon(Icons.Rounded.Refresh, t(1061), tint = winInk.muted, modifier = Modifier.size(18.dp)) }
                            UtaruIconBtn(
                                danger = true,
                                enabled = !serverBusy,
                                onClick = { confirmRemove = Triple("unsubscribe", sid, sname) },
                                size = 36.dp,
                            ) { Icon(Icons.Rounded.Delete, t(1069), modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }

        // 4. Connection logs (properly formatted JSON objects `{ at, kind, name, code }`!)
        val logObjs = status?.optJSONArray("logs").toObjectList()
        if (logObjs.isNotEmpty()) {
            SettingsFieldset(t(1068)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { showLogs = !showLogs }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UtaruTreeCaret(expanded = showLogs, color = winInk.muted)
                    Text("${t(1068)} (${logObjs.size})", style = MaterialTheme.typography.labelMedium, color = winInk.fg)
                }
                if (showLogs) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        logObjs.takeLast(30).forEach { entry ->
                            val line = listOfNotNull(
                                entry.optLong("at", 0L).takeIf { it > 0L }?.let(::formatEpochSeconds),
                                t(proxyLogEventId(entry.optString("kind"))),
                                entry.optString("name").takeIf { it.isNotBlank() },
                                entry.optStringOrNull("code")?.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            Text(line, style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                        }
                    }
                }
            }
        }
    }

    // Confirm profile remove / unsubscribe
    confirmRemove?.let { (op, targetId, targetName) ->
        UtaruConfirmDialog(
            title = t(1069),
            message = t(1048, "name" to targetName),
            confirmLabel = t(1069),
            cancelLabel = t(814),
            danger = true,
            onConfirm = {
                confirmRemove = null
                performAction(op, JSONObject().put("id", targetId))
            },
            onDismiss = { confirmRemove = null },
        )
    }

    // Profile Editor Modal (exact flat payload matching proxy.js!)
    if (showProfileDialog) {
        val form = rememberSettingsSubmission(repo)
        val isEditingActive = editingProfileId != null && (editingProfileId == activeId || editingProfileId == desiredId)
        val showConnectBtn = !pReadonly && !isEditingActive

        fun submitProfile(andConnect: Boolean) {
            val profile = JSONObject().put("name", pName.trim())
            when {
                pType == "xray" && pMode == "link" -> {
                    profile.put("link", pLink.trim())
                }
                pType == "xray" && pMode == "json" -> {
                    profile.put("json", pJson.trim())
                }
                pType != "xray" -> {
                    profile.put("protocol", pType)
                    profile.put("address", pAddress.trim())
                    profile.put("port", pPort.trim().ifBlank { if (pType == "http") "8080" else "1080" })
                    profile.put("username", pUser.trim())
                    profile.put("password", pPass)
                    if (pType == "http") profile.put("security", pHttpSecurity)
                }
                else -> {
                    profile.put("protocol", pProtocol)
                    profile.put("address", pAddress.trim())
                    profile.put("port", pPort.trim().ifBlank { "443" })
                    if (pProtocol == "vless" || pProtocol == "vmess") {
                        profile.put("uuid", pUuid.trim())
                    } else {
                        profile.put("password", pUuid.trim())
                    }
                    if (pProtocol == "vless") {
                        profile.put("flow", pFlow)
                        profile.put("encryption", pEncryption.trim().ifBlank { "none" })
                    } else if (pProtocol != "trojan") {
                        profile.put("cipher", pCipher.trim().ifBlank { if (pProtocol == "vmess") "auto" else "aes-256-gcm" })
                    }
                    profile.put("network", pNetwork)
                    profile.put("security", pSecurity)
                    if (pSecurity != "none") {
                        profile.put("sni", pSni.trim())
                        profile.put("fp", pFp.trim().ifBlank { "chrome" })
                        if (pSecurity == "reality") {
                            profile.put("pbk", pPbk.trim())
                            profile.put("sid", pSid.trim())
                            profile.put("spx", pSpx.trim())
                            profile.put("pqv", pPqv.trim())
                        } else {
                            profile.put("alpn", pAlpn.trim())
                        }
                    }
                    if (pNetwork in setOf("xhttp", "ws", "httpupgrade")) {
                        profile.put("host", pHost.trim())
                        profile.put("path", pPath.trim().ifBlank { "/" })
                        if (pNetwork == "xhttp") {
                            profile.put("mode", pXhttpMode)
                            profile.put("extra", pExtra.trim())
                        }
                    }
                    if (pNetwork == "grpc") {
                        profile.put("serviceName", pGrpcService.trim())
                        profile.put("authority", pGrpcAuthority.trim())
                        profile.put("mode", pGrpcMode)
                    }
                    if (pNetwork == "kcp") {
                        profile.put("seed", pKcpSeed.trim())
                    }
                }
            }
            val payload = JSONObject().put("profile", profile)
            val previousIds = profiles.mapNotNull { it.optStringOrNull("id") }.toSet()
            val originalId = editingProfileId
            originalId?.let { payload.put("id", it) }
            form.submit("proxy", payload.put("action", "save")) { res ->
                showProfileDialog = false
                reload()
                if (andConnect) {
                    val savedId = res.savedProxyProfileId(originalId, previousIds)
                    if (!savedId.isNullOrBlank()) {
                        performAction("connect", JSONObject().put("id", savedId))
                    } else repo.setError(t(2452))
                }
            }
        }

        val secretTransform = if (pShowSecrets) VisualTransformation.None else PasswordVisualTransformation()
        val eyeTrailing: @Composable () -> Unit = {
            UtaruIconBtn(onClick = { pShowSecrets = !pShowSecrets }, size = 34.dp) {
                Icon(
                    if (pShowSecrets) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    t(1016),
                    tint = p.inputInk.muted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        UtaruModalDialog(
            title = if (editingProfileId == null) t(1002) else t(597),
            onDismiss = { if (!form.busy) showProfileDialog = false },
            closeContentDescription = t(814),
            maxHeight = 640.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showProfileDialog = false }) {
                    Text(t(814), style = MaterialTheme.typography.bodySmall)
                }
                if (!pReadonly) {
                    UtaruActionButton(
                        accent = !showConnectBtn,
                        enabled = !form.busy,
                        onClick = { submitProfile(andConnect = false) },
                    ) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
                    if (showConnectBtn) {
                        UtaruActionButton(
                            accent = true,
                            enabled = !form.busy,
                            onClick = { submitProfile(andConnect = true) },
                        ) { Text(t(1004), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            },
        ) {
            form.Error()
            SettingsRow(t(1011)) {
                SettingsDropdown(
                    selectedLabel = when (pType) { "socks" -> "SOCKS5"; "http" -> "HTTP"; else -> "Xray" },
                    options = listOf("socks" to "SOCKS5", "http" to "HTTP", "xray" to "Xray"),
                    selectedId = pType,
                    enabled = !pReadonly,
                    onSelect = { next ->
                        pType = next
                        if (editingProfileId == null) {
                            pPort = when (next) { "http" -> "8080"; "socks" -> "1080"; else -> "443" }
                        }
                    },
                )
            }
            SettingsRow(t(823)) {
                UtaruInputField(value = pName, onValueChange = { pName = it }, placeholder = t(823), enabled = !pReadonly)
            }

            if (pType == "xray") {
                val modes = listOf("link" to t(1013), "manual" to t(1014), "json" to t(1015))
                SettingsRow(t(1012)) {
                    SettingsDropdown(
                        selectedLabel = modes.firstOrNull { it.first == pMode }?.second ?: t(1013),
                        options = modes,
                        selectedId = pMode,
                        enabled = !pReadonly,
                        onSelect = { pMode = it },
                    )
                }
            }

            when {
                pType == "xray" && pMode == "link" -> {
                    Text(t(1017), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(
                        value = pLink,
                        onValueChange = { pLink = it },
                        placeholder = if (pHasSecret) t(601) else "vless://…",
                        enabled = !pReadonly,
                        singleLine = !pShowSecrets,
                        minLines = if (pShowSecrets) 2 else 1,
                        monospace = true,
                        visualTransformation = secretTransform,
                        trailing = eyeTrailing,
                    )
                }
                pType == "xray" && pMode == "json" -> {
                    Text(t(1018), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruInputField(
                        value = pJson,
                        onValueChange = { pJson = it },
                        placeholder = "{\"protocol\":\"vless\",\"settings\":{…}}",
                        enabled = !pReadonly,
                        singleLine = false,
                        minLines = 5,
                        maxLines = 10,
                        monospace = true,
                    )
                    Text(t(1067), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                }
                pType != "xray" -> {
                    SettingsRow(t(1020)) { UtaruInputField(value = pAddress, onValueChange = { pAddress = it }, enabled = !pReadonly) }
                    SettingsRow(t(1021)) {
                        UtaruInputField(
                            value = pPort,
                            onValueChange = { pPort = it.filter(Char::isDigit) },
                            enabled = !pReadonly,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    SettingsRow(t(1022)) { UtaruInputField(value = pUser, onValueChange = { pUser = it }, enabled = !pReadonly) }
                    SettingsRow(t(1023)) {
                        UtaruInputField(
                            value = pPass,
                            onValueChange = { pPass = it },
                            placeholder = if (pHasSecret) t(601) else "",
                            enabled = !pReadonly,
                            visualTransformation = secretTransform,
                            trailing = eyeTrailing,
                        )
                    }
                    if (pType == "http") {
                        SettingsRow(t(1024)) {
                            SettingsDropdown(
                                selectedLabel = if (pHttpSecurity == "tls") "HTTPS" else "HTTP",
                                options = listOf("none" to "HTTP", "tls" to "HTTPS"),
                                selectedId = pHttpSecurity,
                                enabled = !pReadonly,
                                onSelect = { pHttpSecurity = it },
                            )
                        }
                    }
                }
                else -> {
                    val protos = listOf("vless" to "VLESS", "vmess" to "VMess", "trojan" to "Trojan", "shadowsocks" to "Shadowsocks")
                    SettingsRow(t(1019)) {
                        SettingsDropdown(
                            selectedLabel = protos.firstOrNull { it.first == pProtocol }?.second ?: "VLESS",
                            options = protos,
                            selectedId = pProtocol,
                            enabled = !pReadonly,
                            onSelect = { next ->
                                pProtocol = next
                                if (next == "shadowsocks") { pSecurity = "none"; pCipher = "aes-256-gcm" }
                                else if (next == "vmess") { pCipher = "auto" }
                            },
                        )
                    }
                    SettingsRow(t(1020)) { UtaruInputField(value = pAddress, onValueChange = { pAddress = it }, enabled = !pReadonly) }
                    SettingsRow(t(1021)) {
                        UtaruInputField(
                            value = pPort,
                            onValueChange = { pPort = it.filter(Char::isDigit) },
                            enabled = !pReadonly,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                    }
                    SettingsRow(if (pProtocol == "vless" || pProtocol == "vmess") "UUID" else t(1023)) {
                        UtaruInputField(
                            value = pUuid,
                            onValueChange = { pUuid = it },
                            placeholder = if (pHasSecret) t(601) else "",
                            enabled = !pReadonly,
                            monospace = true,
                            visualTransformation = secretTransform,
                            trailing = eyeTrailing,
                        )
                    }
                    if (pProtocol == "vless") {
                        val flows = listOf("" to t(1025), "xtls-rprx-vision" to "Vision", "xtls-rprx-vision-udp443" to "Vision UDP 443")
                        SettingsRow("Flow") {
                            SettingsDropdown(
                                selectedLabel = flows.firstOrNull { it.first == pFlow }?.second ?: t(1025),
                                options = flows,
                                selectedId = pFlow,
                                enabled = !pReadonly,
                                onSelect = { pFlow = it },
                            )
                        }
                        SettingsRow(t(1026)) {
                            UtaruInputField(value = pEncryption, onValueChange = { pEncryption = it }, enabled = !pReadonly, monospace = true)
                        }
                    } else if (pProtocol != "trojan") {
                        SettingsRow(t(1026)) {
                            UtaruInputField(value = pCipher, onValueChange = { pCipher = it }, enabled = !pReadonly, monospace = true)
                        }
                    }

                    val transports = listOf(
                        "raw" to "TCP / RAW",
                        "xhttp" to "XHTTP",
                        "ws" to "WebSocket",
                        "grpc" to "gRPC",
                        "httpupgrade" to "HTTPUpgrade",
                        "kcp" to "mKCP",
                    )
                    SettingsRow(t(1027)) {
                        SettingsDropdown(
                            selectedLabel = transports.firstOrNull { it.first == pNetwork }?.second ?: "TCP / RAW",
                            options = transports,
                            selectedId = pNetwork,
                            enabled = !pReadonly,
                            onSelect = { pNetwork = it },
                        )
                    }

                    val secOptions = listOf("none" to t(1025), "tls" to "TLS", "reality" to "REALITY")
                    SettingsRow(t(1024)) {
                        SettingsDropdown(
                            selectedLabel = secOptions.firstOrNull { it.first == pSecurity }?.second ?: "TLS",
                            options = secOptions,
                            selectedId = pSecurity,
                            enabled = !pReadonly,
                            onSelect = { pSecurity = it },
                        )
                    }

                    if (pSecurity != "none") {
                        SettingsRow("SNI") { UtaruInputField(value = pSni, onValueChange = { pSni = it }, enabled = !pReadonly) }
                        SettingsRow("Fingerprint") { UtaruInputField(value = pFp, onValueChange = { pFp = it }, enabled = !pReadonly) }
                        if (pSecurity == "reality") {
                            SettingsRow(t(1028)) { UtaruInputField(value = pPbk, onValueChange = { pPbk = it }, enabled = !pReadonly, monospace = true) }
                            SettingsRow("Short ID") { UtaruInputField(value = pSid, onValueChange = { pSid = it }, enabled = !pReadonly, monospace = true) }
                            SettingsRow("SpiderX") { UtaruInputField(value = pSpx, onValueChange = { pSpx = it }, enabled = !pReadonly, monospace = true) }
                            SettingsRow("ML-DSA-65") { UtaruInputField(value = pPqv, onValueChange = { pPqv = it }, enabled = !pReadonly, monospace = true) }
                        } else {
                            SettingsRow("ALPN") { UtaruInputField(value = pAlpn, onValueChange = { pAlpn = it }, enabled = !pReadonly) }
                        }
                    }

                    if (pNetwork in setOf("xhttp", "ws", "httpupgrade")) {
                        SettingsRow("Host") { UtaruInputField(value = pHost, onValueChange = { pHost = it }, enabled = !pReadonly) }
                        SettingsRow("Path") { UtaruInputField(value = pPath, onValueChange = { pPath = it }, enabled = !pReadonly) }
                        if (pNetwork == "xhttp") {
                            val xModes = listOf("auto", "packet-up", "stream-up", "stream-one").map { it to it }
                            SettingsRow(t(1029)) {
                                SettingsDropdown(
                                    selectedLabel = pXhttpMode,
                                    options = xModes,
                                    selectedId = pXhttpMode,
                                    enabled = !pReadonly,
                                    onSelect = { pXhttpMode = it },
                                )
                            }
                            SettingsRow("Extra JSON") { UtaruInputField(value = pExtra, onValueChange = { pExtra = it }, enabled = !pReadonly, monospace = true) }
                        }
                    }
                    if (pNetwork == "grpc") {
                        SettingsRow("Service name") { UtaruInputField(value = pGrpcService, onValueChange = { pGrpcService = it }, enabled = !pReadonly) }
                        SettingsRow("Authority") { UtaruInputField(value = pGrpcAuthority, onValueChange = { pGrpcAuthority = it }, enabled = !pReadonly) }
                        val gModes = listOf("gun" to "Gun", "multi" to "Multi")
                        SettingsRow(t(1029)) {
                            SettingsDropdown(
                                selectedLabel = gModes.firstOrNull { it.first == pGrpcMode }?.second ?: "Gun",
                                options = gModes,
                                selectedId = pGrpcMode,
                                enabled = !pReadonly,
                                onSelect = { pGrpcMode = it },
                            )
                        }
                    }
                    if (pNetwork == "kcp") {
                        SettingsRow("Seed") { UtaruInputField(value = pKcpSeed, onValueChange = { pKcpSeed = it }, enabled = !pReadonly) }
                    }
                }
            }
        }
    }

    // Subscription Modal
    if (showSubDialog) {
        val form = rememberSettingsSubmission(repo)
        UtaruModalDialog(
            title = t(1030),
            onDismiss = { if (!form.busy) showSubDialog = false },
            closeContentDescription = t(814),
            maxHeight = 440.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showSubDialog = false }, modifier = Modifier.weight(1f)) {
                    Text(t(814), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !form.busy && subUrl.isNotBlank(),
                    accent = true,
                    onClick = {
                        val body = JSONObject().put("action", "subscribe").put("name", subName.trim())
                            .put("url", subUrl.trim()).put("hours", subHours.toIntOrNull() ?: 24)
                        form.submit("proxy", body) { showSubDialog = false; reload() }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            SettingsRow(t(823)) { UtaruInputField(value = subName, onValueChange = { subName = it }, placeholder = t(823)) }
            SettingsRow(t(1031)) {
                UtaruInputField(
                    value = subUrl,
                    onValueChange = { subUrl = it },
                    placeholder = "https://…",
                    visualTransformation = if (subShowUrl) VisualTransformation.None else PasswordVisualTransformation(),
                    trailing = {
                        UtaruIconBtn(onClick = { subShowUrl = !subShowUrl }, size = 34.dp) {
                            Icon(if (subShowUrl) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, t(1016), tint = p.inputInk.muted, modifier = Modifier.size(17.dp))
                        }
                    },
                )
            }
            SettingsRow(t(1032)) {
                UtaruInputField(
                    value = subHours,
                    onValueChange = { subHours = it.filter(Char::isDigit) },
                    placeholder = "24",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            Text(t(1073), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
        }
    }

    // Routing & Policy Modal
    if (showRoutingDialog) {
        val form = rememberSettingsSubmission(repo)
        UtaruModalDialog(
            title = t(1033),
            onDismiss = { if (!form.busy) showRoutingDialog = false },
            closeContentDescription = t(814),
            maxHeight = 600.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showRoutingDialog = false }, modifier = Modifier.weight(1f)) {
                    Text(t(814), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !form.busy,
                    accent = true,
                    onClick = {
                        val excl = rExclude.split(Regex("[\\s,]+")).map { it.trim() }.filter { it.isNotEmpty() }
                        val s = JSONObject()
                            .put("block", rBlock).put("local", rLocal).put("dns", rDns)
                            .put("automatic", rAuto).put("fallback", rFallback).put("restore", rRestore)
                            .put("strategy", rStrategy)
                            .put("interval", (rInterval.toIntOrNull() ?: 60).coerceIn(15, 3600))
                            .put("exclude", JSONArray(excl))
                        form.submit("proxy", JSONObject().put("action", "settings").put("settings", s)) {
                            showRoutingDialog = false
                            reload()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(815), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            SwitchLine(t(1034), rAuto) { rAuto = it }
            SwitchLine(t(1035), rFallback) { rFallback = it }
            SwitchLine(t(1036), rRestore) { rRestore = it }
            SwitchLine(t(1037), rBlock) { rBlock = it }
            SwitchLine(t(1038), rLocal) { rLocal = it }
            SwitchLine(t(1039), rDns) { rDns = it }
            val stratOptions = listOf("order" to t(1041), "latency" to t(1042))
            SettingsRow(t(1040)) {
                SettingsDropdown(
                    selectedLabel = stratOptions.firstOrNull { it.first == rStrategy }?.second ?: t(1041),
                    options = stratOptions,
                    selectedId = rStrategy,
                    onSelect = { rStrategy = it },
                )
            }
            SettingsRow(t(1043)) {
                UtaruInputField(
                    value = rInterval,
                    onValueChange = { rInterval = it.filter(Char::isDigit) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            Text(t(1044), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            UtaruInputField(
                value = rExclude,
                onValueChange = { rExclude = it },
                placeholder = "example.com\n192.168.10.0/24",
                singleLine = false,
                minLines = 2,
                maxLines = 5,
                monospace = true,
            )
            Text(t(1072), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
        }
    }
}

// ==================== SKILLS & PLUGINS TABS ====================

private data class ImportBundleDraft(
    val key: String,
    val suggestedName: String,
    val files: List<JSONObject>,
)

private fun splitImportPackages(kind: String, fallbackName: String, files: List<JSONObject>): List<ImportBundleDraft> {
    val manifest = if (kind == "skills") "SKILL.md" else "plugin.json"
    val roots = mutableListOf<String>()
    for (f in files) {
        val path = f.optString("path").trim('/')
        if (path == manifest) {
            if ("" !in roots) roots.add("")
        } else if (path.endsWith("/$manifest")) {
            val dir = path.substringBeforeLast("/$manifest")
            if (dir !in roots) roots.add(dir)
        }
    }
    if (roots.size <= 1) {
        val root = roots.firstOrNull().orEmpty()
        val stripped = if (root.isEmpty()) files else files.mapNotNull { f ->
            val p = f.optString("path").trim('/')
            if (p.startsWith("$root/")) JSONObject(f.toString()).put("path", p.removePrefix("$root/")) else null
        }
        val name = root.substringAfterLast('/').ifBlank { fallbackName }
        return listOf(ImportBundleDraft(key = root.ifBlank { fallbackName }, suggestedName = name, files = stripped.ifEmpty { files }))
    }
    return roots.mapIndexed { idx, root ->
        val subset = if (root.isEmpty()) {
            files.filter { f ->
                val p = f.optString("path").trim('/')
                roots.filter { it.isNotEmpty() }.none { other -> p == other || p.startsWith("$other/") }
            }
        } else {
            files.mapNotNull { f ->
                val p = f.optString("path").trim('/')
                if (p.startsWith("$root/")) JSONObject(f.toString()).put("path", p.removePrefix("$root/")) else null
            }
        }
        val name = root.substringAfterLast('/').ifBlank { "${fallbackName}_${idx + 1}" }
        ImportBundleDraft(key = "${root}_$idx", suggestedName = name, files = subset)
    }.filter { it.files.isNotEmpty() }
}

internal fun packageText(entry: JSONObject?, charset: String = "UTF-8"): String? {
    val data = entry?.opt("data") as? String ?: return null
    return try {
        val bytes = java.util.Base64.getDecoder().decode(data)
        if (bytes.any { it == 0.toByte() }) return null
        // A decoder reports malformed sequences by default, including errors far beyond the file header.
        Charset.forName(charset).newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: java.nio.charset.CharacterCodingException) {
        null
    }
}

internal fun packageTextEdit(entry: JSONObject, original: String?, edited: String): JSONObject {
    if (original == null || original == edited || !entry.has("data")) return entry
    return JSONObject(entry.toString()).put("data", java.util.Base64.getEncoder().encodeToString(edited.toByteArray()))
}

internal fun packageSaveRequest(kind: String, id: String, version: String?, files: Collection<JSONObject>) =
    JSONObject().put("action", "save").put("kind", kind).put("id", id).put("version", version)
        .put("files", JSONArray(files))

@Composable
fun SettingsPackagesTab(
    kind: String,
    repo: UtaruRepository,
    showSearch: Boolean = false,
    search: String = "",
    onSearchChange: (String) -> Unit = {},
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manifest = if (kind == "skills") "SKILL.md" else "plugin.json"

    var readOnly by remember(kind) { mutableStateOf(false) }
    var items by remember(kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var trashItems by remember(kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var pluginsList by remember(kind) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var showTrash by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var newPkgName by remember { mutableStateOf("") }
    var showGithubImport by remember { mutableStateOf(false) }
    var githubUrl by remember { mutableStateOf("") }

    // Multi-package install review state
    var pendingBundles by remember { mutableStateOf<List<ImportBundleDraft>?>(null) }
    val bundleSelected = remember { mutableStateMapOf<String, Boolean>() }
    val bundleNames = remember { mutableStateMapOf<String, String>() }

    // Full file editor state (preserves edits across file switches!)
    var editPkgId by remember { mutableStateOf<String?>(null) }
    var editPkgVersion by remember { mutableStateOf<String?>(null) }
    val editFilesMap = remember { mutableStateMapOf<String, JSONObject>() }
    var selectedFilePath by remember { mutableStateOf<String?>(null) }
    var decodedDraft by remember { mutableStateOf("") }
    var originalDraft by remember { mutableStateOf<String?>(null) }
    var legacyPreview by remember { mutableStateOf<String?>(null) }
    var editorSaving by remember { mutableStateOf(false) }
    var editorError by remember { mutableStateOf<String?>(null) }
    var conflictFiles by remember { mutableStateOf<Map<String, JSONObject>?>(null) }
    var copyName by remember { mutableStateOf("") }
    var editorDirty by remember { mutableStateOf(false) }
    var showDiscardEditorConfirm by remember { mutableStateOf(false) }
    var showNewFilePrompt by remember { mutableStateOf(false) }
    var newFilePathDraft by remember { mutableStateOf("") }
    var renameFileTarget by remember { mutableStateOf<String?>(null) }
    var renameFileDraft by remember { mutableStateOf("") }

    var previewPlugin by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }
    var confirmDeletePkg by remember { mutableStateOf<Pair<String, String>?>(null) } // (id, displayName)
    var confirmPurgeTrash by remember { mutableStateOf<Pair<String, String>?>(null) } // (ticket, displayName)

    fun encodeUtf8Base64(text: String): String =
        Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun reload() {
        scope.launch {
            val listRes = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "list"))
            }
            if (listRes != null) {
                readOnly = listRes.optBoolean("readOnly")
                items = listRes.optJSONArray("items").toObjectList()
            }
            trashItems = repo.runAuthed { b, tok ->
                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "trash"))
            }?.optJSONArray("items").toObjectList()
            if (kind == "plugins") {
                pluginsList = repo.runAuthed { b, tok ->
                    repo.api.postArray(b, "plugins", tok, JSONObject().put("action", "list"))
                }.toObjectList()
            }
        }
    }
    LaunchedEffect(kind) { reload() }

    fun stageBundles(suggested: String, files: List<JSONObject>) {
        val bundles = splitImportPackages(kind, suggested, files)
        bundleSelected.clear()
        bundleNames.clear()
        bundles.forEach { b ->
            bundleSelected[b.key] = true
            bundleNames[b.key] = b.suggestedName
        }
        pendingBundles = bundles
    }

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
                stageBundles(suggested, files)
            }
        }
    }

    fun flushCurrentFile() {
        val path = selectedFilePath ?: return
        val existing = editFilesMap[path] ?: return
        val updated = packageTextEdit(existing, originalDraft, decodedDraft)
        if (updated !== existing) {
            editFilesMap[path] = updated
            originalDraft = decodedDraft
        }
    }

    fun selectEditorFile(path: String) {
        flushCurrentFile()
        selectedFilePath = path
        originalDraft = packageText(editFilesMap[path])
        decodedDraft = originalDraft.orEmpty()
    }

    fun openPackageEditor(id: String) {
        scope.launch {
            val opened = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id)) }
            val files = opened?.optJSONArray("files").toObjectList()
            if (files.isNotEmpty()) {
                editFilesMap.clear()
                files.forEach { f ->
                    val path = f.optString("path")
                    if (path.isNotBlank()) editFilesMap[path] = JSONObject(f.toString())
                }
                editPkgId = id
                editPkgVersion = opened?.optStringOrNull("version")
                editorDirty = false
                editorError = null
                conflictFiles = null
                copyName = id.substringAfterLast('/') + "-copy"
                val first = editFilesMap.keys.firstOrNull { it == manifest } ?: editFilesMap.keys.sorted().first()
                selectedFilePath = null
                selectEditorFile(first)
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

    fun deletePackageNow(id: String) {
        scope.launch {
            val opened = repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id)) }
            val body = JSONObject().put("kind", kind).put("action", "delete").put("id", id)
            opened?.optString("version")?.takeIf { it.isNotBlank() }?.let { body.put("version", it) }
            repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, body) }
            reload()
        }
    }

    val pkgMetaById = remember(items) { items.associateBy { it.optString("id") } }
    val q = search.trim().lowercase()
    val filteredSkills = items.filter {
        q.isEmpty() || it.optString("name").lowercase().contains(q) || it.optString("id").lowercase().contains(q) || it.optString("description").lowercase().contains(q)
    }
    val filteredPlugins = pluginsList.filter {
        q.isEmpty() || it.optString("name").lowercase().contains(q) || it.optString("id").lowercase().contains(q) || it.optString("description").lowercase().contains(q)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedVisibility(visible = showSearch) {
            UtaruInputField(
                value = search,
                onValueChange = onSearchChange,
                placeholder = t(1345),
                shape = RoundedCornerShape(999.dp),
                horizontalPadding = 16.dp,
                trailing = if (search.isNotEmpty()) {
                    {
                        UtaruIconBtn(onClick = { onSearchChange("") }, size = 20.dp) {
                            Icon(Icons.Rounded.Close, t(27), tint = p.inputInk.muted, modifier = Modifier.size(13.dp))
                        }
                    }
                } else null,
            )
        }

        if (readOnly) {
            UtaruPanelCard(
                backgroundColor = p.warning.copy(alpha = 0.14f),
                borderColor = p.warning.copy(alpha = 0.5f),
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(10.dp),
            ) {
                Text(t(if (kind == "skills") 1390 else 1375), style = MaterialTheme.typography.bodySmall, color = p.warningText)
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!readOnly) {
                UtaruActionButton(accent = true, onClick = { newPkgName = ""; showCreate = true }) {
                    Text(if (kind == "skills") t(1337) else t(1338), style = MaterialTheme.typography.labelMedium)
                }
                UtaruActionButton(onClick = { githubUrl = ""; showGithubImport = true }) {
                    Text(t(1341), style = MaterialTheme.typography.labelMedium)
                }
                UtaruActionButton(onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) }) {
                    Text("ZIP", style = MaterialTheme.typography.labelMedium)
                }
            }
            UtaruActionButton(onClick = { showTrash = true }) {
                Text("${t(1342)} (${trashItems.size})", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (kind == "plugins") {
            val activeCount = pluginsList.count { !it.has("error") && it.optBoolean("active") }
            val totalTokens = pluginsList.filter { !it.has("error") && it.optBoolean("active") }.sumOf { it.optInt("tokens", 0) }
            if (pluginsList.isNotEmpty()) {
                Text(t(963, "count" to activeCount, "tokens" to totalTokens), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                if (totalTokens > 10_000) {
                    Text(t(964), style = MaterialTheme.typography.labelSmall, color = p.warningText)
                }
            }
            if (filteredPlugins.isEmpty()) {
                Text(if (search.isNotBlank()) t(1347) else t(972), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            } else {
                filteredPlugins.forEach { pl ->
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
                    val projectsAllowed = (pl.optJSONArray("projects") ?: pkgMetaById[id]?.optJSONArray("projects")).toStringList()
                    val fullIdx = pluginsList.indexOfFirst { it.optString("id") == id }

                    UtaruPanelCard(
                        backgroundColor = p.buttons.copy(alpha = 0.25f),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(13.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = winInk.fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (version.isNotBlank()) {
                                Text(version, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            }
                            UtaruIconBtn(
                                enabled = fullIdx > 0,
                                onClick = {
                                    val ids = pluginsList.map { it.optString("id") }.toMutableList()
                                    ids.removeAt(fullIdx); ids.add(fullIdx - 1, id)
                                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                                },
                                size = 34.dp,
                            ) { Icon(Icons.Rounded.ArrowUpward, t(974, "name" to name), tint = winInk.muted, modifier = Modifier.size(17.dp)) }
                            UtaruIconBtn(
                                enabled = fullIdx in 0 until pluginsList.lastIndex,
                                onClick = {
                                    val ids = pluginsList.map { it.optString("id") }.toMutableList()
                                    ids.removeAt(fullIdx); ids.add(fullIdx + 1, id)
                                    scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "order").put("order", JSONArray(ids))) }; reload() }
                                },
                                size = 34.dp,
                            ) { Icon(Icons.Rounded.ArrowDownward, t(975, "name" to name), tint = winInk.muted, modifier = Modifier.size(17.dp)) }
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
                                        color = p.warningText,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.warning.copy(alpha = 0.12f))
                                            .border(1.dp, p.warning.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                if (hasMcp) {
                                    val suffix = if (mcpNames.isNotEmpty()) " (${mcpNames.joinToString(", ")})" else ""
                                    Text(
                                        text = t(1291) + suffix,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.warningText,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.warning.copy(alpha = 0.12f))
                                            .border(1.dp, p.warning.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }

                        if (err.isNotBlank()) {
                            Text(err, style = MaterialTheme.typography.labelSmall, color = p.error)
                        } else {
                            Text(
                                t(965, "count" to pl.optInt("count", 0), "size" to pl.optInt("bytes", 0), "tokens" to pl.optInt("tokens", 0)),
                                style = MaterialTheme.typography.labelSmall,
                                color = winInk.muted,
                            )
                        }

                        if (projectsAllowed.isNotEmpty()) {
                            Text(t(1348, "projects" to projectsAllowed.joinToString(", ")), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        } else if (pkgMetaById.containsKey(id)) {
                            Text(t(1349), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                        }

                        if (err.isBlank()) {
                            UtaruSwitchRow(
                                label = t(971),
                                checked = active,
                                onCheckedChange = { next ->
                                    scope.launch {
                                        repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "set").put("id", id).put("value", next)) }
                                        reload()
                                    }
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (err.isBlank()) {
                                UtaruActionButton(
                                    onClick = {
                                        scope.launch {
                                            val pv = repo.runAuthed { b, tok -> repo.api.post(b, "plugins", tok, JSONObject().put("action", "preview").put("id", id)) }
                                            if (pv != null) previewPlugin = name to pv
                                        }
                                    },
                                    padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                ) { Text(t(966), style = MaterialTheme.typography.labelMedium) }
                            }
                            UtaruActionButton(
                                onClick = { openPackageEditor(id) },
                                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            ) { Text(if (readOnly) t(966) else t(597), style = MaterialTheme.typography.labelMedium) }
                            UtaruActionButton(
                                onClick = { exportPackage(id, name) },
                                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            ) { Text(t(1350), style = MaterialTheme.typography.labelMedium) }
                            if (!readOnly) {
                                UtaruIconBtn(
                                    danger = true,
                                    onClick = { confirmDeletePkg = id to name },
                                    size = 38.dp,
                                ) { Icon(Icons.Rounded.Delete, t(1351), modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredSkills.isEmpty()) {
                Text(if (search.isNotBlank()) t(1347) else t(1346), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            } else {
                filteredSkills.forEach { sk ->
                    val id = sk.optString("id")
                    val label = sk.optString("name", id).ifBlank { id }
                    val desc = sk.optString("description")
                    val projectsAllowed = sk.optJSONArray("projects").toStringList()

                    UtaruPanelCard(
                        backgroundColor = p.buttons.copy(alpha = 0.25f),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(13.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                        Text("/skills/$id/SKILL.md", style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                        if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                        Text(
                            if (projectsAllowed.isNotEmpty()) t(1348, "projects" to projectsAllowed.joinToString(", ")) else t(1349),
                            style = MaterialTheme.typography.labelSmall,
                            color = winInk.muted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UtaruActionButton(
                                onClick = { openPackageEditor(id) },
                                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            ) { Text(if (readOnly) t(966) else t(597), style = MaterialTheme.typography.labelMedium) }
                            UtaruActionButton(
                                onClick = { exportPackage(id, label) },
                                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            ) { Text(t(1350), style = MaterialTheme.typography.labelMedium) }
                            if (!readOnly) {
                                UtaruIconBtn(
                                    danger = true,
                                    onClick = { confirmDeletePkg = id to label },
                                    size = 38.dp,
                                ) { Icon(Icons.Rounded.Delete, t(1351), modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete package confirmation
    confirmDeletePkg?.let { (id, name) ->
        UtaruConfirmDialog(
            title = t(1351),
            message = t(1352, "name" to name),
            confirmLabel = t(1351),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmDeletePkg = null
                deletePackageNow(id)
            },
            onDismiss = { confirmDeletePkg = null },
        )
    }

    // Purge trash item confirmation
    confirmPurgeTrash?.let { (ticket, name) ->
        UtaruConfirmDialog(
            title = t(1354),
            message = t(1355, "name" to name),
            confirmLabel = t(1354),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmPurgeTrash = null
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "purge").put("ticket", ticket)) }
                    reload()
                }
            },
            onDismiss = { confirmPurgeTrash = null },
        )
    }

    // Create package modal
    if (showCreate) {
        val form = rememberSettingsSubmission(repo)
        UtaruModalDialog(
            title = if (kind == "skills") t(1337) else t(1338),
            onDismiss = { if (!form.busy) showCreate = false },
            closeContentDescription = t(12),
            maxHeight = 280.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showCreate = false }, modifier = Modifier.weight(1f)) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !form.busy && newPkgName.isNotBlank(),
                    accent = true,
                    onClick = {
                        val pkgId = newPkgName.trim()
                        val scaffold = JSONArray()
                        if (kind == "skills") {
                            scaffold.put(JSONObject().put("path", "SKILL.md").put("data", encodeUtf8Base64("---\nname: $pkgId\ndescription: \n---\n\n# $pkgId\n")))
                        } else {
                            scaffold.put(JSONObject().put("path", "plugin.json").put("data", encodeUtf8Base64("{\n  \"name\": \"$pkgId\",\n  \"version\": \"0.1.0\"\n}\n")))
                            scaffold.put(JSONObject().put("path", "rules/AGENTS.md").put("data", encodeUtf8Base64("# $pkgId\n")))
                        }
                        form.submit("packages", JSONObject().put("kind", kind).put("action", "save").put("id", pkgId).put("files", scaffold)) {
                            showCreate = false
                            reload()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(299), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            UtaruInputField(value = newPkgName, onValueChange = { newPkgName = it }, placeholder = t(1358))
        }
    }

    // GitHub import modal
    if (showGithubImport) {
        val form = rememberSettingsSubmission(repo)
        UtaruModalDialog(
            title = t(1341),
            onDismiss = { if (!form.busy) showGithubImport = false },
            closeContentDescription = t(12),
            maxHeight = 280.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showGithubImport = false }, modifier = Modifier.weight(1f)) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !form.busy && githubUrl.isNotBlank(),
                    accent = true,
                    onClick = {
                        val url = githubUrl.trim()
                        form.submit("packages", JSONObject().put("kind", kind).put("action", "github").put("url", url)) { res ->
                            val files = res.optJSONArray("files").toObjectList()
                            if (files.isNotEmpty()) {
                                showGithubImport = false
                                stageBundles(res.optString("suggested").ifBlank { url.substringAfterLast('/') }, files)
                            } else form.error = t(1668)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(1376), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            UtaruInputField(value = githubUrl, onValueChange = { githubUrl = it }, placeholder = t(1359))
        }
    }

    // Multi-package install review modal (with per-package switch, editable name, file preview, overwrite warning!)
    pendingBundles?.let { bundles ->
        val existingIds = remember(items, pluginsList, kind) {
            (if (kind == "plugins") pluginsList else items).map { it.optString("id") }.toSet()
        }
        val selectedToInstall = bundles.filter { bundleSelected[it.key] == true && !bundleNames[it.key].isNullOrBlank() }
        var installing by remember(bundles) { mutableStateOf(false) }
        var installError by remember(bundles) { mutableStateOf<String?>(null) }

        UtaruModalDialog(
            title = t(1376),
            onDismiss = { if (!installing) pendingBundles = null },
            closeContentDescription = t(12),
            maxHeight = 560.dp,
            footer = {
                UtaruActionButton(enabled = !installing, onClick = { pendingBundles = null }, modifier = Modifier.weight(1f)) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !installing && selectedToInstall.isNotEmpty(),
                    danger = selectedToInstall.any { bundleNames[it.key].orEmpty().trim() in existingIds },
                    accent = true,
                    onClick = {
                        if (installing) return@UtaruActionButton
                        installing = true
                        installError = null
                        scope.launch {
                            var failure: String? = null
                            for (bundle in selectedToInstall) {
                                val id = bundleNames[bundle.key]?.trim() ?: bundle.suggestedName
                                val version = if (id in existingIds) {
                                    val opened = repo.runAuthed(onError = { failure = it }) { b, tok ->
                                        repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id))
                                    }
                                    opened?.optStringOrNull("version")?.takeIf(String::isNotBlank) ?: break
                                } else null
                                val body = packageSaveRequest(kind, id, version, bundle.files)
                                val saved = repo.runAuthed(onError = { failure = it }) { b, tok -> repo.api.post(b, "packages", tok, body) }
                                if (saved?.optString("id") != id) break
                                bundleSelected[bundle.key] = false
                            }
                            if (selectedToInstall.all { bundleSelected[it.key] == false }) pendingBundles = null
                            else installError = failure ?: t(2417)
                            installing = false
                            reload()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(1376), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            installError?.let { FormError(it) { installError = null } }
            if (installing) {
                Text(t(378), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                return@UtaruModalDialog
            }
            Text(t(1377), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            bundles.forEach { bundle ->
                val picked = bundleSelected[bundle.key] == true
                val nameDraft = bundleNames[bundle.key] ?: bundle.suggestedName
                val willOverwrite = nameDraft.trim() in existingIds
                UtaruPanelCard(
                    backgroundColor = p.buttons.copy(alpha = 0.4f),
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(11.dp),
                ) {
                    UtaruSwitchRow(
                        label = "${t(1363)}: ${bundle.files.size}",
                        checked = picked,
                        onCheckedChange = { bundleSelected[bundle.key] = it },
                    )
                    UtaruInputField(
                        value = nameDraft,
                        onValueChange = { bundleNames[bundle.key] = it },
                        placeholder = t(1358),
                        enabled = picked,
                    )
                    if (picked && willOverwrite) {
                        Text(t(1361, "name" to nameDraft.trim()), style = MaterialTheme.typography.labelSmall, color = p.warningText)
                    }
                    val filePreview = bundle.files.take(6).joinToString("\n") { it.optString("path") } +
                        if (bundle.files.size > 6) "\n… +${bundle.files.size - 6}" else ""
                    Text(filePreview, style = UtaruMonoStyle.copy(fontSize = 10.5.sp), color = winInk.muted)
                }
            }
        }
    }

    // Trash modal
    if (showTrash) {
        UtaruModalDialog(
            title = t(1342),
            onDismiss = { showTrash = false },
            closeContentDescription = t(27),
            maxHeight = 480.dp,
            footer = {
                UtaruActionButton(onClick = { showTrash = false }) { Text(t(27), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            Text(t(1398), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            if (trashItems.isEmpty()) {
                Text(t(1356), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            } else {
                trashItems.forEach { tr ->
                    val ticket = tr.optString("ticket").ifBlank { tr.optString("id") }
                    val name = tr.optString("id").ifBlank { tr.optString("name", ticket) }
                    val deletedMs = tr.optLong("deleted", 0L)
                    val dateStr = if (deletedMs > 0L) DateFormat.getDateInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(deletedMs)) else ""
                    UtaruPanelCard(
                        backgroundColor = p.buttons.copy(alpha = 0.4f),
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                                if (dateStr.isNotBlank()) {
                                    Text(t(1357, "date" to dateStr), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                                }
                            }
                            if (!readOnly) {
                                UtaruIconBtn(
                                    onClick = {
                                        scope.launch {
                                            repo.runAuthed { b, tok -> repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "restore").put("ticket", ticket)) }
                                            reload()
                                        }
                                    },
                                    size = 38.dp,
                                ) { Icon(Icons.Rounded.RestoreFromTrash, t(1353), tint = winInk.fg, modifier = Modifier.size(18.dp)) }
                                UtaruIconBtn(
                                    danger = true,
                                    onClick = { confirmPurgeTrash = ticket to name },
                                    size = 38.dp,
                                ) { Icon(Icons.Rounded.Delete, t(1354), modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    // Package File Editor Modal (preserves edits across tabs, binary-safe, create/rename/delete/+x!)
    editPkgId?.let { id ->
        val sortedPaths = editFilesMap.keys.sorted()
        val curPath = selectedFilePath
        val curEntry = curPath?.let { editFilesMap[it] }
        val isExecutable = curEntry?.optBoolean("executable") == true

        fun saveEditor(copy: Boolean) {
            if (editorSaving) return
            flushCurrentFile()
            val target = if (copy) copyName.trim() else id
            val version = if (copy) null else editPkgVersion
            if (!copy && version.isNullOrBlank()) {
                editorError = t(1666)
                conflictFiles = emptyMap()
                return
            }
            val body = packageSaveRequest(kind, target, version, editFilesMap.values)
            editorSaving = true
            editorError = null
            scope.launch {
                try {
                    var error: String? = null
                    val saved = repo.runAuthed(onError = { error = it }) { b, tok -> repo.api.post(b, "packages", tok, body) }
                    if (saved?.optString("id") == target && !saved.optStringOrNull("version").isNullOrBlank()) {
                        editorDirty = false
                        editPkgId = null
                        reload()
                    } else {
                        editorError = error ?: t(2417)
                        if (!copy && error?.startsWith("UTR-666") == true) {
                            val latest = repo.runAuthed { b, tok ->
                                repo.api.post(b, "packages", tok, JSONObject().put("kind", kind).put("action", "open").put("id", id))
                            }
                            // The server revision is for comparison only. Never use it to overwrite another user's edits.
                            conflictFiles = latest?.optJSONArray("files").toObjectList().associateBy { it.optString("path") }
                        }
                    }
                } finally {
                    editorSaving = false
                }
            }
        }

        fun requestCloseEditor() {
            if (editorSaving) return
            if (editorDirty && !readOnly) showDiscardEditorConfirm = true
            else editPkgId = null
        }

        UtaruModalDialog(
            title = "/$kind/$id",
            onDismiss = ::requestCloseEditor,
            closeContentDescription = t(12),
            maxHeight = 640.dp,
            footer = {
                UtaruActionButton(enabled = !editorSaving, onClick = ::requestCloseEditor, modifier = if (!readOnly) Modifier.weight(1f) else Modifier) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
                if (!readOnly) {
                    UtaruActionButton(
                        accent = true,
                        enabled = !editorSaving,
                        onClick = { saveEditor(copy = false) },
                        modifier = Modifier.weight(1f),
                    ) { Text(t(if (editorError == null) 14 else 2400), style = MaterialTheme.typography.bodySmall) }
                }
            },
        ) {
            if (editorSaving) {
                Text(t(378), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                return@UtaruModalDialog
            }
            editorError?.let { FormError(it) { editorError = null } }
            conflictFiles?.let { latest ->
                Text(t(2418), style = MaterialTheme.typography.bodySmall, color = p.warningText)
                UtaruInputField(value = copyName, onValueChange = { copyName = it }, placeholder = t(1358))
                UtaruActionButton(
                    enabled = copyName.isNotBlank() && copyName.trim() != id && '/' !in copyName,
                    onClick = { saveEditor(copy = true) },
                ) { Text(t(2419), style = MaterialTheme.typography.bodySmall) }
                val allPaths = (latest.keys + sortedPaths).sorted()
                var comparePath by remember(latest, curPath) { mutableStateOf(curPath) }
                if (latest.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        allPaths.forEach { path ->
                            UtaruActionButton(selected = path == comparePath, onClick = {
                                if (path in editFilesMap) selectEditorFile(path)
                                comparePath = path
                            }) { Text(path, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    val entry = latest[comparePath]
                    val serverText = remember(entry) { packageText(entry) }
                    Text(t(2420, "path" to comparePath), style = MaterialTheme.typography.labelMedium, color = winInk.fg)
                    if (serverText == null) {
                        Text(t(if (entry == null) 2421 else 2422), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    } else {
                        UtaruInputField(value = serverText, onValueChange = {}, enabled = false,
                            singleLine = false, maxLines = 10, monospace = true)
                    }
                } else {
                    Text(t(2423), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                }
                UtaruDivider()
                Text(t(2424), style = MaterialTheme.typography.labelMedium, color = winInk.fg)
            }
            // File tabs + Add File button
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!readOnly) {
                    UtaruActionButton(
                        onClick = { newFilePathDraft = ""; showNewFilePrompt = true },
                        padding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(14.dp))
                        Text(t(1364), style = MaterialTheme.typography.labelSmall)
                    }
                }
                sortedPaths.forEach { path ->
                    UtaruActionButton(
                        onClick = { selectEditorFile(path) },
                        selected = curPath == path,
                        padding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                    ) { Text(path, style = MaterialTheme.typography.labelSmall) }
                }
            }

            if (!readOnly && curPath != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (curPath != manifest) {
                        UtaruActionButton(
                            onClick = { renameFileTarget = curPath; renameFileDraft = curPath },
                            padding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                        ) { Text(t(1366), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(
                            danger = true,
                            onClick = {
                                editFilesMap.remove(curPath)
                                editorDirty = true
                                val next = editFilesMap.keys.sorted().firstOrNull()
                                selectedFilePath = null
                                if (next != null) selectEditorFile(next) else { decodedDraft = ""; originalDraft = null }
                            },
                            padding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                        ) { Text(t(29), style = MaterialTheme.typography.labelSmall) }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(t(1397), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruPillSwitch(
                        checked = isExecutable,
                        onCheckedChange = { next ->
                            flushCurrentFile()
                            editFilesMap[curPath]?.let { obj ->
                                editFilesMap[curPath] = JSONObject(obj.toString()).put("executable", next)
                                editorDirty = true
                            }
                        },
                    )
                }
            }

            if (originalDraft == null) {
                UtaruPanelCard(backgroundColor = p.buttons.copy(alpha = 0.4f), cornerRadius = 8.dp) {
                    Text(t(2422), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    if (!readOnly) {
                        val preview = remember(curEntry) { packageText(curEntry, "windows-1251") }
                        if (preview != null) {
                            UtaruActionButton(onClick = { legacyPreview = preview }) {
                                Text(t(2425), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            } else {
                UtaruInputField(
                    value = decodedDraft,
                    onValueChange = {
                        decodedDraft = it
                        editorDirty = true
                    },
                    enabled = !readOnly,
                    singleLine = false,
                    minLines = 9,
                    maxLines = 16,
                    monospace = true,
                )
            }
        }
    }

    legacyPreview?.let { preview ->
        UtaruConfirmDialog(
            title = t(2425),
            message = t(2426) + "\n\n" + preview.take(400),
            confirmLabel = t(921),
            cancelLabel = t(12),
            danger = false,
            onConfirm = { originalDraft = preview; decodedDraft = preview; legacyPreview = null },
            onDismiss = { legacyPreview = null },
        )
    }

    if (showDiscardEditorConfirm) {
        UtaruConfirmDialog(
            title = t(1369),
            message = t(1369),
            confirmLabel = t(27),
            cancelLabel = t(12),
            danger = true,
            onConfirm = { showDiscardEditorConfirm = false; editPkgId = null; editorDirty = false },
            onDismiss = { showDiscardEditorConfirm = false },
        )
    }

    if (showNewFilePrompt) {
        UtaruModalDialog(
            title = t(1364),
            onDismiss = { showNewFilePrompt = false },
            closeContentDescription = t(12),
            maxHeight = 260.dp,
            footer = {
                UtaruActionButton(onClick = { showNewFilePrompt = false }, modifier = Modifier.weight(1f)) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
                UtaruActionButton(
                    enabled = newFilePathDraft.trim().isNotEmpty(),
                    accent = true,
                    onClick = {
                        val path = newFilePathDraft.trim().trimStart('/')
                        showNewFilePrompt = false
                        if (path.isNotEmpty() && !editFilesMap.containsKey(path)) {
                            flushCurrentFile()
                            editFilesMap[path] = JSONObject().put("path", path).put("data", encodeUtf8Base64(""))
                            editorDirty = true
                            selectEditorFile(path)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(299), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            UtaruInputField(value = newFilePathDraft, onValueChange = { newFilePathDraft = it }, placeholder = "rules/example.md", monospace = true)
        }
    }

    renameFileTarget?.let { oldPath ->
        UtaruModalDialog(
            title = t(1366),
            onDismiss = { renameFileTarget = null },
            closeContentDescription = t(12),
            maxHeight = 260.dp,
            footer = {
                UtaruActionButton(onClick = { renameFileTarget = null }, modifier = Modifier.weight(1f)) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
                UtaruActionButton(
                    enabled = renameFileDraft.trim().isNotEmpty() && renameFileDraft.trim() != oldPath,
                    accent = true,
                    onClick = {
                        val newPath = renameFileDraft.trim().trimStart('/')
                        renameFileTarget = null
                        if (newPath.isNotEmpty() && !editFilesMap.containsKey(newPath)) {
                            flushCurrentFile()
                            val existing = editFilesMap.remove(oldPath)
                            if (existing != null) {
                                editFilesMap[newPath] = JSONObject(existing.toString()).put("path", newPath)
                                editorDirty = true
                                selectedFilePath = null
                                selectEditorFile(newPath)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            UtaruInputField(value = renameFileDraft, onValueChange = { renameFileDraft = it }, monospace = true)
        }
    }

    previewPlugin?.let { (pvTitle, pv) ->
        PluginPreviewDialog(
            title = pvTitle,
            preview = pv,
            t = t,
            onDismiss = { previewPlugin = null },
        )
    }
}

// ==================== VAULT TAB ====================

internal fun hassPermissionText(key: String) = when (key) {
    "hass:states" -> 2471
    "hass:dashboards" -> 2472
    "hass:edit" -> 2473
    "hass:automations" -> 2474
    "hass:devices" -> 2475
    "hass:restart" -> 2476
    else -> null
}


@Composable
fun SettingsVaultTab(repo: UtaruRepository) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<JSONObject?>(null) }
    val testFeedback = remember { mutableStateMapOf<String, Pair<Boolean, String>>() }

    var showMcpDialog by remember { mutableStateOf(false) }
    var mcpOrig by remember { mutableStateOf<String?>(null) }
    var mcpHasBearer by remember { mutableStateOf(false) }
    var mcpHasSecret by remember { mutableStateOf(false) }
    var mcpHasEnv by remember { mutableStateOf(false) }
    var mcpName by remember { mutableStateOf("") }
    var mcpKind by remember { mutableStateOf("remote") }
    var mcpUrl by remember { mutableStateOf("") }
    var mcpBearer by remember { mutableStateOf("") }
    var mcpClientId by remember { mutableStateOf("") }
    var mcpClientSecret by remember { mutableStateOf("") }
    var mcpCommand by remember { mutableStateOf("") }
    var mcpArgs by remember { mutableStateOf("") }
    var mcpEnv by remember { mutableStateOf("") }

    var showOauthDialog by remember { mutableStateOf<String?>(null) }
    var oauthState by remember { mutableStateOf("") }
    var oauthCode by remember { mutableStateOf("") }

    var showHassDialog by remember { mutableStateOf(false) }
    var hassUrl by remember { mutableStateOf("") }
    var hassEdit by remember { mutableIntStateOf(0) }
    val hass = data?.optJSONObject("hass")
    val hassConnected = hass?.optBoolean("connected") == true

    var showSshDialog by remember { mutableStateOf(false) }
    var sshOrig by remember { mutableStateOf<String?>(null) }
    var sshOrigAuth by remember { mutableStateOf<String?>(null) }
    var sshHasPassphrase by remember { mutableStateOf(false) }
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

    var confirmVaultDelete by remember { mutableStateOf<Triple<String, String, String>?>(null) } // (kind, name, message)

    fun reload() {
        scope.launch {
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
            if (res != null) data = res
        }
    }

    fun runVaultTest(kind: String, name: String) {
        scope.launch {
            val path = if (kind == "ssh") "integrations/ssh/test" else "integrations/mcp/test"
            val res = repo.runAuthed { b, tok -> repo.api.post(b, path, tok, JSONObject().put("name", name)) }
            val ok = res?.optBoolean("ok") == true
            testFeedback["$kind:$name"] = ok to (if (ok) t(353) else res?.optString("error").orEmpty().ifBlank { t(354) })
        }
    }

    // Continuous 2.5s polling while Vault tab is open (matching web integrations.js!)
    LaunchedEffect(Unit) {
        reload()
        while (true) {
            delay(2_500)
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "integrations", tok) }
            if (res != null) data = res
        }
    }

    val gh = data?.optJSONObject("github")
    val ghConnected = gh?.optBoolean("connected") == true
    val ghState = gh?.optString("state").orEmpty()
    val ghPending = !ghConnected && ghState == "pending"
    val ghError = gh?.optString("error").orEmpty()
    val ghCode = gh?.optString("code").orEmpty()
    val ghUrl = gh?.optString("url").orEmpty().ifBlank { "https://github.com/login/device" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Apps -> GitHub
        SettingsFieldset(t(575)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UtaruStatusDot(
                    when {
                        ghConnected -> p.success
                        ghPending -> p.warning
                        ghState == "failed" -> p.error
                        else -> winInk.muted
                    },
                    size = 9.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("GitHub", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                    Text(
                        when {
                            ghConnected -> t(894)
                            ghPending -> t(1007)
                            else -> t(1006)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ghConnected) p.success else if (ghPending) p.warning else winInk.muted,
                    )
                }
                when {
                    ghConnected -> {
                        UtaruIconBtn(
                            danger = true,
                            onClick = { confirmVaultDelete = Triple("github", "GitHub", t(603)) },
                            size = 38.dp,
                        ) { Icon(Icons.Rounded.Close, t(223), modifier = Modifier.size(18.dp)) }
                    }
                    ghPending -> {
                        UtaruActionButton(
                            onClick = {
                                scope.launch { repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/cancel", tok) }; reload() }
                            },
                            padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        ) { Text(t(12), style = MaterialTheme.typography.labelMedium) }
                    }
                    else -> {
                        UtaruActionButton(
                            accent = true,
                            onClick = {
                                scope.launch {
                                    repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/login", tok) }
                                    reload()
                                }
                            },
                            padding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        ) { Text(t(37), style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
            if (!ghConnected && ghError.isNotBlank()) {
                Text(ghError, style = MaterialTheme.typography.labelSmall, color = p.error)
            }
            if (!ghConnected && ghCode.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.code).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(ghCode, style = UtaruMonoStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = p.codeInk.fg)
                    UtaruIconBtn(onClick = { copyTextToClipboard(context, "gh-code", ghCode, t(43)) }, size = 36.dp) {
                        Icon(Icons.Rounded.ContentCopy, t(43), tint = p.codeInk.fg, modifier = Modifier.size(17.dp))
                    }
                }
                UtaruActionButton(
                    accent = true,
                    onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, ghUrl.toUri())) } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                    Text(t(226), style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (hass != null) {
            SettingsFieldset(t(2465)) {
                val connection = hass.optString("generation").ifBlank { hass.optString("url") }
                var checking by remember(connection, hassEdit, hassConnected) { mutableStateOf(false) }
                var checked by remember(connection, hassEdit, hassConnected) { mutableStateOf<Boolean?>(null) }
                var checkError by remember(connection, hassEdit, hassConnected) { mutableStateOf<String?>(null) }
                if (hassConnected) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UtaruStatusDot(when (checked) {
                            true -> p.success
                            false -> p.error
                            null -> winInk.muted
                        }, size = 9.dp)
                        Text(hass.optString("url"), color = winInk.fg, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        UtaruIconBtn(onClick = { hassUrl = hass.optString("url"); showHassDialog = true }, size = 48.dp) {
                            Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(20.dp))
                        }
                        UtaruIconBtn(danger = true, onClick = { confirmVaultDelete = Triple("hass", t(2465), t(2470)) }, size = 48.dp) {
                            Icon(Icons.Rounded.Delete, t(223), modifier = Modifier.size(20.dp))
                        }
                    }
                    UtaruActionButton(enabled = !checking, modifier = Modifier.fillMaxWidth(), onClick = {
                        checking = true
                        checkError = null
                        scope.launch {
                            var problem: String? = null
                            val result = repo.runAuthed(onError = { problem = it }) { b, tok ->
                                repo.api.post(b, "integrations/hass/test", tok)
                            }
                            checked = result?.optBoolean("ok") == true
                            if (checked != true) checkError = problem ?: t(354)
                            checking = false
                        }
                    }) { Text(t(if (checking) 2499 else 612), style = MaterialTheme.typography.labelLarge) }
                    checkError?.let { FormError(it) { checkError = null } }
                    if (!checking && checked == true) Text(t(353), color = p.success, style = MaterialTheme.typography.bodySmall)
                } else {
                    UtaruActionButton(onClick = { hassUrl = ""; showHassDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(t(2468), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 2. MCP servers
        SettingsFieldset("MCP") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                UtaruActionButton(
                    onClick = {
                        mcpOrig = null; mcpHasBearer = false; mcpHasSecret = false; mcpHasEnv = false
                        mcpName = ""; mcpKind = "remote"; mcpUrl = ""; mcpBearer = ""
                        mcpClientId = ""; mcpClientSecret = ""; mcpCommand = ""; mcpArgs = ""; mcpEnv = ""
                        showMcpDialog = true
                    },
                    padding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Text(t(240), style = MaterialTheme.typography.labelMedium)
                }
            }
            val mcps = data?.optJSONArray("mcp").toObjectList()
            if (mcps.isEmpty()) Text(t(593), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            mcps.forEach { m ->
                val name = m.optString("name")
                val kind = m.optString("kind", "remote")
                val isConnected = m.optString("status") == "connected" || kind == "local"
                val fb = testFeedback["mcp:$name"]

                UtaruPanelCard(
                    backgroundColor = p.windows,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(11.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (fb != null) UtaruStatusDot(if (fb.first) p.success else p.error, size = 8.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                            val subtitle = fb?.second ?: listOfNotNull(
                                if (kind == "remote") t(229) else t(230),
                                m.optString("url").ifBlank { m.optString("command") }.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fb?.first == false) p.error else winInk.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (kind == "remote" && !isConnected) {
                            UtaruActionButton(
                                accent = true,
                                onClick = {
                                    scope.launch {
                                        val res = repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/connect", tok, JSONObject().put("name", name)) }
                                        val authUrl = res?.optString("url").orEmpty()
                                        if (authUrl.startsWith("https://")) {
                                            oauthState = ""; oauthCode = ""; showOauthDialog = authUrl
                                        } else {
                                            reload()
                                        }
                                    }
                                },
                                padding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            ) { Text(t(739), style = MaterialTheme.typography.labelMedium) }
                        } else {
                            UtaruActionButton(
                                onClick = { runVaultTest("mcp", name) },
                                padding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            ) { Text(t(612), style = MaterialTheme.typography.labelMedium) }
                        }
                        Spacer(Modifier.weight(1f))
                        UtaruIconBtn(
                            onClick = {
                                mcpOrig = name; mcpName = name; mcpKind = kind
                                mcpHasBearer = m.optBoolean("hasBearer")
                                mcpHasSecret = m.optBoolean("hasClientSecret")
                                mcpHasEnv = m.optBoolean("hasEnv")
                                mcpUrl = m.optString("url")
                                mcpBearer = ""; mcpClientId = m.optString("clientId"); mcpClientSecret = ""
                                mcpCommand = m.optString("command")
                                val argsList = m.optJSONArray("args").toStringList()
                                mcpArgs = if (argsList.isNotEmpty()) JSONArray(argsList).toString() else ""
                                mcpEnv = ""
                                showMcpDialog = true
                            },
                            size = 36.dp,
                        ) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(18.dp)) }
                        UtaruIconBtn(
                            danger = true,
                            onClick = { confirmVaultDelete = Triple("mcp", name, t(602)) },
                            size = 36.dp,
                        ) { Icon(Icons.Rounded.Delete, t(29), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }

        // 3. SSH connections
        SettingsFieldset(t(576)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                UtaruActionButton(
                    onClick = {
                        sshOrig = null; sshOrigAuth = null; sshHasPassphrase = false
                        sshName = ""; sshHost = ""; sshPort = "22"; sshUser = ""
                        sshAuth = "password"; sshSecret = ""; sshPassphrase = ""; sshDesc = ""
                        showSshDialog = true
                    },
                    padding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Text(t(587), style = MaterialTheme.typography.labelMedium)
                }
            }
            val sshes = data?.optJSONArray("ssh").toObjectList()
            if (sshes.isEmpty()) Text(t(591), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            sshes.forEach { s ->
                val name = s.optString("name")
                val authType = s.optString("authType", "password")
                val desc = s.optString("description")
                val fb = testFeedback["ssh:$name"]

                UtaruPanelCard(
                    backgroundColor = p.windows,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(11.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (fb != null) UtaruStatusDot(if (fb.first) p.success else p.error, size = 8.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                            val hostMeta = "${s.optString("username")}@${s.optString("host")}:${s.optInt("port", 22)} · ${if (authType == "key") t(595) else t(594)}"
                            Text(
                                fb?.second ?: hostMeta,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fb?.first == false) p.error else winInk.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (desc.isNotBlank()) {
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = winInk.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruActionButton(
                            onClick = { runVaultTest("ssh", name) },
                            padding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        ) { Text(t(612), style = MaterialTheme.typography.labelMedium) }
                        Spacer(Modifier.weight(1f))
                        UtaruIconBtn(
                            onClick = {
                                sshOrig = name; sshOrigAuth = authType; sshHasPassphrase = s.optBoolean("hasPassphrase")
                                sshName = name; sshHost = s.optString("host"); sshPort = s.optInt("port", 22).toString()
                                sshUser = s.optString("username"); sshAuth = authType
                                sshSecret = ""; sshPassphrase = ""; sshDesc = desc
                                showSshDialog = true
                            },
                            size = 36.dp,
                        ) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(18.dp)) }
                        UtaruIconBtn(
                            danger = true,
                            onClick = { confirmVaultDelete = Triple("ssh", name, t(602)) },
                            size = 36.dp,
                        ) { Icon(Icons.Rounded.Delete, t(29), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }

        // 4. Secrets
        SettingsFieldset(t(577)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                UtaruActionButton(
                    onClick = { secOrig = null; secName = ""; secValue = ""; secDesc = ""; showSecDialog = true },
                    padding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Text(t(590), style = MaterialTheme.typography.labelMedium)
                }
            }
            val secs = data?.optJSONArray("secrets").toObjectList()
            if (secs.isEmpty()) Text(t(592), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
            secs.forEach { sc ->
                val name = sc.optString("name")
                val desc = sc.optString("description").ifBlank { t(596) }
                UtaruPanelCard(
                    backgroundColor = p.windows,
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(11.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = winInk.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        UtaruIconBtn(
                            onClick = { secOrig = name; secName = name; secValue = ""; secDesc = sc.optString("description"); showSecDialog = true },
                            size = 36.dp,
                        ) { Icon(Icons.Rounded.Edit, t(597), tint = winInk.muted, modifier = Modifier.size(18.dp)) }
                        UtaruIconBtn(
                            danger = true,
                            onClick = { confirmVaultDelete = Triple("secret", name, t(602)) },
                            size = 36.dp,
                        ) { Icon(Icons.Rounded.Delete, t(29), modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }

    // Confirm Vault deletion
    confirmVaultDelete?.let { (kind, name, message) ->
        UtaruConfirmDialog(
            title = if (kind == "github" || kind == "hass") t(223) else t(331, "name" to name),
            message = message,
            confirmLabel = if (kind == "github" || kind == "hass") t(223) else t(29),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                confirmVaultDelete = null
                scope.launch {
                    when (kind) {
                        "github" -> repo.runAuthed { b, tok -> repo.api.post(b, "integrations/github/logout", tok) }
                        "hass" -> repo.runAuthed { b, tok -> repo.api.post(b, "integrations/hass/disconnect", tok) }
                        "mcp" -> repo.runAuthed { b, tok -> repo.api.post(b, "integrations/mcp/remove", tok, JSONObject().put("name", name)) }
                        "ssh" -> repo.runAuthed { b, tok -> repo.api.post(b, "integrations/ssh/remove", tok, JSONObject().put("name", name)) }
                        "secret" -> repo.runAuthed { b, tok -> repo.api.post(b, "integrations/secrets/remove", tok, JSONObject().put("name", name)) }
                    }
                    reload()
                }
            },
            onDismiss = { confirmVaultDelete = null },
        )
    }

    // MCP Modal (localized, includes env JSON + JSON array args + copyable callback!)
    if (showMcpDialog) {
        val form = rememberSettingsSubmission(repo)
        val cbUrl = repo.currentBaseUrl()?.let { "$it/api/integrations/oauth/callback" }.orEmpty()
        UtaruModalDialog(
            title = if (mcpOrig == null) t(240) else t(598),
            onDismiss = { if (!form.busy) showMcpDialog = false },
            closeContentDescription = t(12),
            maxHeight = 560.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showMcpDialog = false }, modifier = Modifier.weight(1f)) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !form.busy && mcpName.isNotBlank(),
                    accent = true,
                    onClick = {
                        val savedName = mcpName.trim()
                        val body = JSONObject().put("name", savedName).put("kind", mcpKind)
                        if (mcpOrig != null) body.put("originalName", mcpOrig)
                        if (mcpKind == "remote") {
                            body.put("url", mcpUrl.trim())
                            if (mcpBearer.isNotBlank()) body.put("bearer", mcpBearer.trim())
                            if (mcpClientId.isNotBlank()) body.put("clientId", mcpClientId.trim())
                            if (mcpClientSecret.isNotBlank()) body.put("clientSecret", mcpClientSecret.trim())
                        } else {
                            body.put("command", mcpCommand.trim())
                            val trimmedArgs = mcpArgs.trim()
                            val argsArr = if (trimmedArgs.startsWith("[")) {
                                runCatching { JSONArray(trimmedArgs) }.getOrNull()
                                    ?: JSONArray(trimmedArgs.split(Regex("\\s+")).filter { it.isNotEmpty() })
                            } else {
                                JSONArray(trimmedArgs.split(Regex("\\s+")).filter { it.isNotEmpty() })
                            }
                            body.put("args", argsArr)
                            val trimmedEnv = mcpEnv.trim()
                            if (trimmedEnv.isNotEmpty()) {
                                val envObj = runCatching { JSONObject(trimmedEnv) }.getOrNull()
                                if (envObj == null) {
                                    form.error = t(239)
                                    return@UtaruActionButton
                                }
                                body.put("env", envObj)
                            }
                        }
                        val path = if (mcpOrig == null) "integrations/mcp/add" else "integrations/mcp/update"
                        form.submit(path, body) { res ->
                            showMcpDialog = false
                            reload()
                            if (res.optString("status") == "connected") {
                                runVaultTest("mcp", savedName)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(if (mcpOrig == null) t(240) else t(14), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            SettingsRow(t(578)) { UtaruInputField(value = mcpName, onValueChange = { mcpName = it }, placeholder = t(578)) }
            UtaruGlidingTabDock(
                tabs = listOf("remote" to t(229), "local" to t(230)),
                selected = mcpKind,
                onSelect = { mcpKind = it },
            )
            if (mcpKind == "remote") {
                SettingsRow("URL") { UtaruInputField(value = mcpUrl, onValueChange = { mcpUrl = it }, placeholder = "https://…") }
                SettingsRow(t(232)) {
                    UtaruInputField(
                        value = mcpBearer,
                        onValueChange = { mcpBearer = it },
                        placeholder = if (mcpOrig != null && mcpHasBearer) t(601) else "",
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
                SettingsRow(t(234)) { UtaruInputField(value = mcpClientId, onValueChange = { mcpClientId = it }) }
                SettingsRow(t(235)) {
                    UtaruInputField(
                        value = mcpClientSecret,
                        onValueChange = { mcpClientSecret = it },
                        placeholder = if (mcpOrig != null && mcpHasSecret) t(601) else "",
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
                if (cbUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.code).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(cbUrl, style = UtaruMonoStyle.copy(fontSize = 10.5.sp), color = p.codeInk.fg, modifier = Modifier.weight(1f))
                        UtaruIconBtn(onClick = { copyTextToClipboard(context, "mcp-callback", cbUrl, t(43)) }, size = 34.dp) {
                            Icon(Icons.Rounded.ContentCopy, t(43), tint = p.codeInk.fg, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                SettingsRow(t(237)) { UtaruInputField(value = mcpCommand, onValueChange = { mcpCommand = it }, monospace = true) }
                Text(t(238), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(value = mcpArgs, onValueChange = { mcpArgs = it }, placeholder = "[\"--stdio\"]", monospace = true)
                Text(t(239), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                UtaruInputField(
                    value = mcpEnv,
                    onValueChange = { mcpEnv = it },
                    placeholder = if (mcpOrig != null && mcpHasEnv) t(601) else "{}",
                    singleLine = false,
                    minLines = 2,
                    maxLines = 5,
                    monospace = true,
                )
            }
        }
    }

    // MCP OAuth Modal
    showOauthDialog?.let { url ->
        val form = rememberSettingsSubmission(repo)
        UtaruModalDialog(
            title = "MCP OAuth",
            onDismiss = { if (!form.busy) showOauthDialog = null },
            closeContentDescription = t(12),
            maxHeight = 360.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showOauthDialog = null }, modifier = Modifier.weight(1f)) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
                UtaruActionButton(
                    enabled = !form.busy && oauthState.isNotBlank() && oauthCode.isNotBlank(),
                    accent = true,
                    onClick = {
                        val st = oauthState.trim(); val cd = oauthCode.trim()
                        form.submit("integrations/oauth/complete", JSONObject().put("state", st).put("code", cd)) {
                            showOauthDialog = null
                            reload()
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(t(251), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            UtaruActionButton(
                accent = true,
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                Text(t(24), style = MaterialTheme.typography.bodySmall)
            }
            UtaruInputField(value = oauthState, onValueChange = { oauthState = it }, placeholder = "state", monospace = true)
            UtaruInputField(value = oauthCode, onValueChange = { oauthCode = it }, placeholder = "code", monospace = true)
        }
    }

    // SSH Modal
    if (showHassDialog) {
        val form = rememberSettingsSubmission(repo)
        var token by remember { mutableStateOf("") }
        UtaruModalDialog(
            title = t(2465),
            onDismiss = { if (!form.busy) showHassDialog = false },
            closeContentDescription = t(12),
            maxHeight = 560.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showHassDialog = false }, modifier = Modifier.weight(1f)) {
                    Text(t(12), style = MaterialTheme.typography.bodySmall)
                }
                UtaruActionButton(
                    enabled = !form.busy && hassUrl.isNotBlank() && token.trim().length >= 8,
                    accent = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        form.submit("integrations/hass/connect", JSONObject().put("url", hassUrl.trim()).put("token", token.trim())) {
                            token = ""
                            hassEdit++
                            showHassDialog = false
                            reload()
                        }
                    },
                ) { Text(t(if (form.busy) 1007 else 2468), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            Text(t(2466), style = MaterialTheme.typography.labelMedium, color = winInk.fg)
            UtaruInputField(value = hassUrl, onValueChange = { hassUrl = it }, enabled = !form.busy,
                placeholder = "https://homeassistant.example.org", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            Text(t(2467), style = MaterialTheme.typography.labelMedium, color = winInk.fg)
            UtaruInputField(value = token, onValueChange = { token = it }, enabled = !form.busy,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation())
            if (hassConnected) Text(t(2484), style = MaterialTheme.typography.bodySmall, color = p.warning)
        }
    }

    if (showSshDialog) {
        val form = rememberSettingsSubmission(repo)
        val sameAuthType = sshOrig != null && sshOrigAuth == sshAuth
        UtaruModalDialog(
            title = if (sshOrig == null) t(587) else t(599),
            onDismiss = { if (!form.busy) showSshDialog = false },
            closeContentDescription = t(12),
            maxHeight = 580.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showSshDialog = false }, modifier = Modifier.weight(1f)) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
                UtaruActionButton(
                    enabled = !form.busy && sshName.isNotBlank() && sshHost.isNotBlank() && sshUser.isNotBlank(),
                    accent = true,
                    onClick = {
                        val savedName = sshName.trim()
                        val body = JSONObject()
                            .put("name", savedName).put("host", sshHost.trim()).put("port", sshPort.toIntOrNull() ?: 22)
                            .put("username", sshUser.trim()).put("authType", sshAuth).put("description", sshDesc.trim())
                        if (sshOrig != null) body.put("originalName", sshOrig)
                        if (sshSecret.isNotBlank()) body.put("secret", sshSecret)
                        if (sshPassphrase.isNotBlank()) body.put("passphrase", sshPassphrase)
                        val path = if (sshOrig == null) "integrations/ssh/add" else "integrations/ssh/update"
                        form.submit(path, body) {
                            showSshDialog = false
                            reload()
                            runVaultTest("ssh", savedName)
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(if (sshOrig == null) t(587) else t(14), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            SettingsRow(t(578)) { UtaruInputField(value = sshName, onValueChange = { sshName = it }) }
            SettingsRow(t(579)) { UtaruInputField(value = sshHost, onValueChange = { sshHost = it }) }
            SettingsRow(t(580)) {
                UtaruInputField(
                    value = sshPort,
                    onValueChange = { sshPort = it.filter(Char::isDigit) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            SettingsRow(t(581)) { UtaruInputField(value = sshUser, onValueChange = { sshUser = it }) }
            UtaruGlidingTabDock(
                tabs = listOf("password" to t(594), "key" to t(595)),
                selected = sshAuth,
                onSelect = { sshAuth = it },
            )
            Text(if (sshAuth == "key") t(584) else t(583), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
            UtaruInputField(
                value = sshSecret,
                onValueChange = { sshSecret = it },
                placeholder = if (sameAuthType) t(601) else if (sshAuth == "key") "-----BEGIN OPENSSH PRIVATE KEY-----" else "",
                singleLine = sshAuth != "key",
                minLines = if (sshAuth == "key") 3 else 1,
                monospace = sshAuth == "key",
                visualTransformation = if (sshAuth == "key") VisualTransformation.None else PasswordVisualTransformation(),
            )
            if (sshAuth == "key") {
                SettingsRow(t(585)) {
                    UtaruInputField(
                        value = sshPassphrase,
                        onValueChange = { sshPassphrase = it },
                        placeholder = if (sameAuthType && sshHasPassphrase) t(601) else "",
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
            }
            SettingsRow(t(586)) { UtaruInputField(value = sshDesc, onValueChange = { sshDesc = it }) }
        }
    }

    // Secret Modal
    if (showSecDialog) {
        val form = rememberSettingsSubmission(repo)
        UtaruModalDialog(
            title = if (secOrig == null) t(590) else t(600),
            onDismiss = { if (!form.busy) showSecDialog = false },
            closeContentDescription = t(12),
            maxHeight = 360.dp,
            footer = {
                UtaruActionButton(enabled = !form.busy, onClick = { showSecDialog = false }, modifier = Modifier.weight(1f)) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
                UtaruActionButton(
                    enabled = !form.busy && secName.isNotBlank() && (secOrig != null || secValue.isNotBlank()),
                    accent = true,
                    onClick = {
                        val body = JSONObject().put("name", secName.trim()).put("description", secDesc.trim())
                        if (secOrig != null) body.put("originalName", secOrig)
                        if (secValue.isNotBlank()) body.put("value", secValue)
                        val path = if (secOrig == null) "integrations/secrets/add" else "integrations/secrets/update"
                        form.submit(path, body) { showSecDialog = false; reload() }
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(if (secOrig == null) t(590) else t(14), style = MaterialTheme.typography.bodySmall) }
            },
        ) {
            form.Error()
            SettingsRow(t(588)) { UtaruInputField(value = secName, onValueChange = { secName = it }) }
            SettingsRow(t(589)) {
                UtaruInputField(
                    value = secValue,
                    onValueChange = { secValue = it },
                    placeholder = if (secOrig != null) t(601) else "",
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
            SettingsRow(t(586)) { UtaruInputField(value = secDesc, onValueChange = { secDesc = it }) }
        }
    }
}

@Composable
internal fun SwitchLine(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    UtaruSwitchRow(label = label, checked = checked, onCheckedChange = onCheckedChange)
}
