package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.serverErrorLabel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val grokLoginChoices = listOf("code" to "Grok", "oauth" to "Grok Build")

internal fun pendingAccountLogin(status: JSONObject?): String? {
    if (status == null || status.optString("view") != "utaru" ||
        status.optString("stage") in setOf("complete", "cancelled", "failed", "cancelling")) return null
    return status.optString("attempt").takeIf { !status.isNull("attempt") && it.isNotBlank() }
}

/**
 * Account sign-in flow: starts POST profiles/login with view="utaru",
 * polls GET profiles/{profile}/login until stage == "complete", renders authUrl / deviceCode / input=="code",
 * submits via sessions/login-code or sessions/oauth with session.id, cancels with attempt.
 */
@Composable
fun AccountLoginDialog(
    profile: ProfileItem,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val grok = profile.provider == "grok"
    val epoch = repo.ui.value.serverEpoch
    var attempt by remember(profile.id, epoch) { mutableStateOf<String?>(null) }
    var method by remember(profile.id, epoch) { mutableStateOf(if (profile.provider == "antigravity") "oauth" else "code") }
    var statusObj by remember(profile.id, epoch) { mutableStateOf<JSONObject?>(null) }
    var codeInput by remember(profile.id, epoch) { mutableStateOf("") }
    var switching by remember(profile.id, epoch) { mutableStateOf(true) }
    var dismissed by remember(profile.id, epoch) { mutableStateOf(false) }

    fun fail(message: String?) {
        statusObj = JSONObject().put("stage", "failed").put("error", message ?: t(13))
        switching = false
    }

    fun closeAttempt() {
        if (dismissed) return
        dismissed = true
        attempt?.let { repo.cancelAccountLogin(profile.id, it, epoch) }
    }

    DisposableEffect(profile.id, epoch) {
        onDispose { closeAttempt() }
    }

    fun startLogin(selectedMethod: String) {
        if (switching || dismissed || repo.ui.value.serverEpoch != epoch) return
        switching = true
        codeInput = ""
        statusObj = JSONObject().put("stage", "starting")
        scope.launch {
            var error: String? = null
            val previous = attempt
            if (previous != null) {
                if (!repo.stopAccountLogin(profile.id, previous) { error = it }) {
                    fail(error)
                    return@launch
                }
                attempt = null
            }
            if (dismissed || repo.ui.value.serverEpoch != epoch) return@launch
            method = selectedMethod
            val body = JSONObject().put("profile", profile.id).put("view", "utaru").put("loginMethod", selectedMethod)
            // A fast dismissal can precede the server's reply with the attempt ID.
            withContext(NonCancellable) {
                val res = repo.runAuthed(onError = { error = it }) { b, tok -> repo.api.post(b, "profiles/login", tok, body) }
                if (repo.ui.value.serverEpoch != epoch) return@withContext
                val id = res?.optString("attempt")?.takeIf { it.isNotBlank() && !res.isNull("attempt") }
                if (id == null) {
                    // An interrupted start may already have opened a login on the server.
                    val active = repo.accountLoginStatus(profile.id) { }
                    val recovered = pendingAccountLogin(active)
                    if (recovered == null) fail(error)
                    else if (!dismissed && active != null) {
                        method = active.optString("loginMethod", method)
                        attempt = recovered
                        statusObj = active
                        switching = false
                    }
                } else if (dismissed) {
                    repo.cancelAccountLogin(profile.id, id, epoch)
                } else {
                    attempt = id
                    switching = false
                }
            }
        }
    }

    LaunchedEffect(profile.id, epoch) {
        var error: String? = null
        val existing = repo.accountLoginStatus(profile.id) { error = it }
        if (dismissed) return@LaunchedEffect
        switching = false
        val current = pendingAccountLogin(existing)
        if (existing == null) fail(error)
        else if (current != null) {
            method = existing.optString("loginMethod", method)
            attempt = current
            statusObj = existing
        } else if (!grok) startLogin(method)
    }

    LaunchedEffect(profile.id, epoch, attempt, switching) {
        val current = attempt ?: return@LaunchedEffect
        if (switching) return@LaunchedEffect
        var failures = 0
        while (!dismissed) {
            delay(1500)
            var error: String? = null
            val res = repo.accountLoginStatus(profile.id) { error = it }
            if (attempt != current || switching || dismissed) break
            if (res == null) {
                if (++failures < 3) continue
                fail(error)
                break
            }
            if (res.optString("attempt") != current) {
                attempt = null
                fail(null)
                break
            }
            failures = 0
            statusObj = res
            when (res.optString("stage")) {
                "complete" -> {
                    dismissed = true
                    repo.refreshState()
                    repo.refreshUsage(profile.id, force = true)
                    onComplete()
                    break
                }
                "failed", "cancelled" -> {
                    attempt = null
                    break
                }
            }
        }
    }

    val stage = statusObj?.optString("stage").orEmpty()
    val authUrl = statusObj?.optString("authUrl").orEmpty()
    val deviceCode = statusObj?.optString("deviceCode").orEmpty()
    val needsCode = statusObj?.optString("input") == "code"
    val sessionId = statusObj?.optJSONObject("session")?.optString("id").orEmpty()
    val pct = statusObj?.optInt("percent", -1) ?: -1
    val stageLabel = when (stage) {
        "lookup" -> t(520)
        "checking" -> t(80)
        "bootstrap", "downloading-installer" -> t(81)
        "download", "downloading" -> t(82)
        "installing" -> t(83)
        "opening", "starting" -> t(84)
        "ready" -> when {
            deviceCode.isNotBlank() -> t(522)
            grok && authUrl.isNotBlank() -> ""
            authUrl.isNotBlank() -> t(524)
            else -> t(521)
        }
        "verifying" -> t(525)
        "complete" -> t(523)
        "failed" -> {
            val code = statusObj?.optString("code").orEmpty()
            val label = if (code == "UTR-405") 505 else serverErrorLabel(code)
            if (label != null) "$code · ${t(label)}"
            else statusObj?.optString("error").orEmpty().ifBlank { code }.ifBlank { t(354) }
        }
        else -> stage.ifBlank { t(84) }
    }

    fun dismissLogin() {
        closeAttempt()
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::dismissLogin,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text("${t(37)} · ${profile.label}", style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (profile.provider == "antigravity") {
                    UtaruGlidingTabDock(
                        tabs = listOf("oauth" to t(252), "code" to t(250)),
                        selected = method,
                        onSelect = { if (method != it) startLogin(it) },
                    )
                }
                val retrying = stage == "failed" || stage == "cancelled"
                val choosing = grok && !switching && (stage.isBlank() || retrying)
                if (stageLabel.isNotBlank() && (!choosing || stage == "failed")) {
                    Text(stageLabel, style = MaterialTheme.typography.bodySmall, color = if (stage == "failed") p.error else winInk.muted)
                }
                if (retrying && !grok) {
                    UtaruActionButton(enabled = !switching, onClick = { startLogin(method) }) { Text(t(2400)) }
                }
                if (choosing) {
                    grokLoginChoices.forEach { (key, name) ->
                        UtaruActionButton(modifier = Modifier.fillMaxWidth(), onClick = { startLogin(key) }) {
                            Text(name)
                        }
                    }
                }
                if (pct in 0..100 && stage !in setOf("ready", "complete", "failed")) {
                    LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth(), color = p.link, trackColor = p.buttons)
                }
                if (deviceCode.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(p.code).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(deviceCode, style = UtaruMonoStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = p.codeInk.fg)
                        UtaruIconBtn(onClick = { copyTextToClipboard(context, "device-code", deviceCode, t(43)) }) {
                            Icon(Icons.Rounded.ContentCopy, t(43), tint = p.codeInk.fg, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (authUrl.startsWith("https://")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(accent = true, onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, authUrl.toUri())) } }) {
                            Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(14.dp))
                            Text(t(24), style = MaterialTheme.typography.bodySmall)
                        }
                        UtaruActionButton(onClick = { copyTextToClipboard(context, "auth-url", authUrl, t(43)) }) {
                            Text(t(23), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (needsCode && sessionId.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruInputField(value = codeInput, onValueChange = { codeInput = it }, placeholder = t(25), modifier = Modifier.weight(1f))
                        UtaruActionButton(enabled = codeInput.isNotBlank(), accent = true, onClick = {
                            val code = codeInput.trim(); codeInput = ""
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "sessions/login-code", tok, JSONObject().put("id", sessionId).put("code", code)) }
                            }
                        }) { Text(t(26), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        },
        confirmButton = {
            UtaruActionButton(onClick = ::dismissLogin) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
        },
    )
}

@Composable
fun ChatRecoveryDialog(
    repo: UtaruRepository,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var deleteConfirmTarget by remember { mutableStateOf<JSONObject?>(null) }
    val targetProjects = remember { mutableStateMapOf<String, String>() }
    var error by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    var failures by remember { mutableStateOf<List<JSONObject>>(emptyList()) }

    fun request(action: suspend () -> Unit) {
        loading = true
        error = null
        scope.launch {
            try {
                action()
                repo.refreshState()
            } finally {
                progress = null
                loading = false
            }
        }
    }

    fun reload() {
        request {
            val result = repo.runAuthed(onError = { error = it }) { b, tok -> repo.api.get(b, "recovery", tok) }
            if (result != null) {
                failures = emptyList()
                data = result
            }
        }
    }
    LaunchedEffect(Unit) { reload() }

    val issues = remember(data) { data?.optJSONArray("issues").toObjectList() }
    val projects = remember(data) { data?.optJSONArray("projects").toStringList() }
    val unavailable = remember(data) { data?.optJSONArray("unavailable").toStringList() }

    fun defaultProjectFor(issue: JSONObject): String {
        val suggested = issue.optString("suggestedProject")
        if (suggested.isNotBlank() && suggested in projects) return suggested
        val explicit = issue.optString("project")
        if (explicit.isNotBlank() && explicit in projects) return explicit
        return projects.firstOrNull().orEmpty()
    }

    fun localizedReason(issue: JSONObject): String {
        val code = issue.optString("reason", issue.optString("kind"))
        return when (code) {
            "missing-index" -> t(708)
            "missing-project", "missing-file" -> t(709, "project" to issue.optString("previousProject").ifBlank { "?" })
            "empty-workspace", "wrong-project" -> t(710)
            "corrupt-ui-json" -> t(711)
            else -> code.ifBlank { "—" }
        }
    }

    UtaruModalDialog(
        title = t(701),
        onDismiss = onDismiss,
        closeContentDescription = t(27),
        maxHeight = 560.dp,
        headerActions = {
            UtaruIconBtn(onClick = { if (!loading) reload() }, size = 38.dp) {
                Icon(Icons.Rounded.Refresh, t(707), tint = winInk.fg, modifier = Modifier.size(19.dp))
            }
        },
        footer = {
            UtaruActionButton(
                onClick = onDismiss,
                modifier = if (issues.isNotEmpty()) Modifier.weight(1f) else Modifier,
            ) {
                Text(t(27), style = MaterialTheme.typography.bodySmall)
            }
            if (issues.isNotEmpty()) {
                UtaruActionButton(
                    accent = true,
                    enabled = !loading,
                    onClick = {
                        val items = mutableListOf<JSONObject>()
                        issues.forEach { issue ->
                            val prof = issue.optString("profile")
                            val id = issue.optString("id")
                            val kind = issue.optString("kind")
                            val chosenProj = targetProjects["$prof/$id"] ?: defaultProjectFor(issue)
                            val entry = JSONObject().put("profile", prof).put("id", id)
                            if (kind.isNotBlank()) entry.put("kind", kind)
                            if (kind != "corrupt-ui-json" && chosenProj.isNotBlank()) entry.put("project", chosenProj)
                            items.add(entry)
                        }
                        request {
                            failures = emptyList()
                            var processed = 0
                            for (batch in items.chunked(100)) {
                                progress = t(2306, "done" to processed.toString(), "total" to items.size.toString())
                                val result = repo.runAuthed(onError = { error = it }) { b, tok ->
                                    repo.api.post(b, "recovery/fix-all", tok, JSONObject().put("items", JSONArray(batch)))
                                } ?: break
                                data = result
                                failures = failures + result.optJSONArray("failures").toObjectList()
                                processed += batch.size
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(t(706), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
    ) {
        Text(t(703), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
        error?.let { Text(it, color = p.error, style = MaterialTheme.typography.bodySmall) }
        if (loading) Text(progress ?: t(1206), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
        if (unavailable.isNotEmpty()) {
            val profiles = repo.ui.value.state.profiles
            val accounts = unavailable.joinToString { id -> profiles.find { it.id == id }?.label ?: id }
            Text(t(2307, "accounts" to accounts), style = MaterialTheme.typography.bodySmall, color = p.warningText)
        }
        if (failures.isNotEmpty()) {
            val codes = failures.map { it.optString("code") }.distinct().joinToString()
            Text(t(2308, "count" to failures.size.toString(), "codes" to codes), color = p.error, style = MaterialTheme.typography.bodySmall)
        }
        if (issues.isEmpty() && data != null && unavailable.isEmpty() && failures.isEmpty() && !loading && error == null) {
            UtaruPanelCard(
                backgroundColor = p.buttons.copy(alpha = 0.4f),
                cornerRadius = 10.dp,
                contentPadding = PaddingValues(12.dp),
            ) {
                Text(t(704), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
            }
        } else {
            issues.forEach { issue ->
                val prof = issue.optString("profile")
                val id = issue.optString("id")
                val kind = issue.optString("kind")
                val isCorruptUi = kind == "corrupt-ui-json" || issue.optString("reason") == "corrupt-ui-json"
                val key = "$prof/$id"
                val chosenProj = targetProjects[key] ?: defaultProjectFor(issue)
                val updatedAt = issue.optLong("updated", 0L).takeIf { it > 0L }?.let { formatSecurityTimestamp(it) }.orEmpty()

                UtaruPanelCard(
                    backgroundColor = p.buttons.copy(alpha = 0.45f),
                    cornerRadius = 10.dp,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Text(
                        issue.optString("title").ifBlank { id },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                    )
                    val meta = listOfNotNull(
                        localizedReason(issue),
                        issue.optString("profileLabel").ifBlank { prof }.takeIf { it.isNotBlank() },
                        updatedAt.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    failures.find { it.optString("id") == id && it.optString("profile") == prof }?.let {
                        Text(it.optString("code"), style = MaterialTheme.typography.labelSmall, color = p.error)
                    }
                    if (!isCorruptUi && projects.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            projects.forEach { pr ->
                                UtaruActionButton(
                                    enabled = !loading,
                                    onClick = { targetProjects[key] = pr },
                                    selected = chosenProj == pr,
                                    padding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                ) {
                                    Text(pr, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UtaruActionButton(
                            accent = true,
                            enabled = !loading && (isCorruptUi || chosenProj.isNotBlank()),
                            onClick = {
                                request {
                                    val body = JSONObject().put("profile", prof).put("id", id)
                                    if (kind.isNotBlank()) body.put("kind", kind)
                                    if (!isCorruptUi && chosenProj.isNotBlank()) body.put("project", chosenProj)
                                    repo.runAuthed(onError = { error = it }) { b, tok -> repo.api.post(b, "recovery/fix", tok, body) }?.let { result ->
                                        failures = failures.filterNot { it.optString("profile") == prof && it.optString("id") == id }
                                        data = result
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text(t(705), style = MaterialTheme.typography.labelMedium) }
                        if (!isCorruptUi) {
                            UtaruActionButton(
                                danger = true,
                                enabled = !loading,
                                onClick = { deleteConfirmTarget = issue },
                                modifier = Modifier.weight(1f),
                            ) { Text(t(29), style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
    }

    deleteConfirmTarget?.let { target ->
        val title = target.optString("title").ifBlank { target.optString("id") }
        UtaruConfirmDialog(
            title = t(29),
            message = t(713, "title" to title).ifBlank { "Delete \"$title\"?" },
            confirmLabel = t(29),
            cancelLabel = t(12),
            danger = true,
            onConfirm = {
                val prof = target.optString("profile")
                val id = target.optString("id")
                deleteConfirmTarget = null
                request {
                    repo.runAuthed(onError = { error = it }) { b, tok ->
                        repo.api.post(b, "recovery/delete", tok, JSONObject().put("profile", prof).put("id", id))
                    }?.let { result ->
                        failures = failures.filterNot { it.optString("profile") == prof && it.optString("id") == id }
                        data = result
                    }
                }
            },
            onDismiss = { deleteConfirmTarget = null },
        )
    }
}

private data class SecurityEventGroup(
    val id: Long,
    val at: Long,
    val unread: Boolean,
    val stopped: Boolean,
    val account: String,
    val profile: String,
    val project: String,
    val chat: String?,
    val title: String,
    val bot: String?,
    val tool: String,
    val operation: String,
    val times: List<Long>,
)

private fun JSONObject.optSqlFlag(key: String): Boolean = optInt(key, 0) != 0 || optBoolean(key, false)

private fun formatSecurityTimestamp(atMs: Long): String {
    if (atMs <= 0L) return ""
    val evCal = Calendar.getInstance().apply { timeInMillis = atMs }
    val nowCal = Calendar.getInstance()
    val sameDay = evCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
        evCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)
    val pattern = if (sameDay) "HH:mm" else "dd.MM HH:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(atMs))
}

@Composable
private fun SecurityFilterDropdown(
    buttonLabel: String,
    allLabel: String,
    selectedValue: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalUtaruColors.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedValue }?.second ?: buttonLabel
    val isActive = selectedValue.isNotEmpty()
    val highlighted = expanded || isActive
    val bg = if (highlighted) p.link.copy(alpha = 0.16f) else p.menu
    val borderColor = if (highlighted) p.link else Color.Transparent
    val textColor = if (highlighted) p.link else p.menuInk.fg

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 38.dp)
                .clip(CircleShape)
                .background(bg)
                .border(1.5.dp, borderColor, CircleShape)
                .clickable { expanded = !expanded }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = selectedLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = p.submenu,
            border = BorderStroke(1.dp, p.border),
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val allOptions = listOf("" to allLabel) + options
                allOptions.forEach { (value, display) ->
                    val active = selectedValue == value
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(if (active) p.link else Color.Transparent)
                            .clickable {
                                expanded = false
                                onSelect(value)
                            }
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = display,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) p.linkInk.fg else p.submenuInk.fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityJournalDialog(
    repo: UtaruRepository,
    onJumpToChat: (profileId: String, projectName: String, chatId: String?) -> Unit,
    onJumpToBot: (botId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val isRu = t.code == "ru"
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<JSONObject?>(null) }
    val rawEvents = remember { mutableStateListOf<JSONObject>() }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var actionBusy by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var filterProfile by remember { mutableStateOf("") }
    var filterProject by remember { mutableStateOf("") }
    var filterTool by remember { mutableStateOf("") }
    val expandedGroups = remember { mutableStateMapOf<Long, Boolean>() }

    fun fetchLog(action: String? = null, beforeId: Long? = null) {
        scope.launch {
            if (action != null) actionBusy = true else if (beforeId == null) loading = true
            try {
                val body = JSONObject()
                if (filterProfile.isNotBlank()) body.put("profile", filterProfile)
                if (filterProject.isNotBlank()) body.put("project", filterProject)
                if (filterTool.isNotBlank()) body.put("tool", filterTool)
                if (action != null) {
                    body.put("action", action)
                    body.put("through", data?.optLong("latest", 0L) ?: 0L)
                }
                if (beforeId != null) body.put("before", beforeId)
                val res = repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, body) }
                if (res != null) {
                    val page = res.optJSONArray("events").toObjectList()
                    if (beforeId == null) {
                        data = res
                        rawEvents.clear()
                        rawEvents.addAll(page)
                    } else {
                        rawEvents.addAll(page)
                    }
                    hasMore = page.size >= 200
                    if (action != null) repo.refreshState()
                }
            } finally {
                loading = false
                actionBusy = false
            }
        }
    }

    LaunchedEffect(filterProfile, filterProject, filterTool) { fetchLog() }

    val latest = data?.optLong("latest", 0L) ?: 0L
    val profileOptions = remember(data) {
        data?.optJSONArray("profiles").toObjectList().mapNotNull { item ->
            val id = item.optString("profile").trim()
            val label = item.optString("account").trim().ifBlank { id }
            if (id.isNotBlank()) id to label else null
        }
    }
    val projectOptions = remember(data) {
        data?.optJSONArray("projects").toObjectList().mapNotNull { item ->
            val name = item.optString("project").ifBlank { item.optString("name", item.optString("id")) }.trim()
            if (name.isNotBlank()) name to name else null
        }
    }
    val toolOptions = remember(data) {
        data?.optJSONArray("tools").toObjectList().mapNotNull { item ->
            val name = item.optString("tool").ifBlank { item.optString("key", item.optString("name")) }.trim()
            if (name.isNotBlank()) name to name else null
        }
    }

    val groupedEvents = remember(rawEvents.toList()) {
        val groups = mutableListOf<SecurityEventGroup>()
        rawEvents.forEach { ev ->
            val id = ev.optLong("id", 0L)
            val at = ev.optLong("at", 0L)
            val unread = ev.optSqlFlag("unread")
            val stopped = ev.optSqlFlag("stopped")
            val account = ev.optString("account").trim()
            val profile = ev.optString("profile").trim()
            val project = ev.optString("project").trim()
            val chat = ev.optString("chat").trim().takeIf { it.isNotEmpty() }
            val title = ev.optString("title").trim()
            val bot = ev.optString("bot").trim().takeIf { it.isNotEmpty() }
            val tool = ev.optString("tool").trim()
            val operation = ev.optString("operation").trim()

            val prev = groups.lastOrNull()
            if (
                prev != null &&
                !stopped &&
                !prev.stopped &&
                prev.at - at in 0L..299_999L &&
                prev.tool == tool &&
                prev.operation == operation &&
                prev.profile == profile &&
                prev.chat == chat &&
                prev.project == project
            ) {
                groups[groups.lastIndex] = prev.copy(
                    unread = prev.unread || unread,
                    times = prev.times + at,
                )
            } else {
                groups.add(
                    SecurityEventGroup(
                        id = id,
                        at = at,
                        unread = unread,
                        stopped = stopped,
                        account = account,
                        profile = profile,
                        project = project,
                        chat = chat,
                        title = title,
                        bot = bot,
                        tool = tool,
                        operation = operation,
                        times = listOf(at),
                    ),
                )
            }
        }
        groups
    }

    val showFilters = profileOptions.isNotEmpty() || projectOptions.isNotEmpty() || toolOptions.isNotEmpty() ||
        filterProfile.isNotEmpty() || filterProject.isNotEmpty() || filterTool.isNotEmpty()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 660.dp),
            shape = RoundedCornerShape(16.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Clean header: title + close button only
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = t(1113),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    UtaruIconBtn(onClick = onDismiss, size = 32.dp) {
                        Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(18.dp))
                    }
                }

                // Equal 1/3-width filter pills (Accounts / Projects / Tools)
                if (showFilters) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SecurityFilterDropdown(
                            buttonLabel = if (isRu) "Аккаунты" else "Accounts",
                            allLabel = t(1114),
                            selectedValue = filterProfile,
                            options = profileOptions,
                            onSelect = { filterProfile = it },
                            modifier = Modifier.weight(1f),
                        )
                        SecurityFilterDropdown(
                            buttonLabel = if (isRu) "Проекты" else "Projects",
                            allLabel = t(1115),
                            selectedValue = filterProject,
                            options = projectOptions,
                            onSelect = { filterProject = it },
                            modifier = Modifier.weight(1f),
                        )
                        SecurityFilterDropdown(
                            buttonLabel = if (isRu) "Инструменты" else "Tools",
                            allLabel = t(1116),
                            selectedValue = filterTool,
                            options = toolOptions,
                            onSelect = { filterTool = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                UtaruDivider()

                // Events body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when {
                        loading && groupedEvents.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = p.link,
                                )
                            }
                        }

                        groupedEvents.isEmpty() -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = winInk.muted.copy(alpha = 0.6f),
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = t(1122),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = winInk.muted,
                                )
                            }
                        }

                        else -> {
                            val currentState = repo.ui.value.state
                            groupedEvents.forEach { group ->
                                val cardBg = if (group.unread) p.error.copy(alpha = 0.08f) else p.input
                                val cardBorder = if (group.unread) p.error.copy(alpha = 0.6f) else p.border
                                val cardInk = p.inkFor(p.input)
                                val statusColor = if (group.stopped) p.error else p.warning
                                val savedChat = currentState.projects
                                    .firstOrNull { it.name == group.project }
                                    ?.chats
                                    ?.firstOrNull { it.id == group.chat && it.profile == group.profile }
                                val liveSession = currentState.sessions.firstOrNull {
                                    it.id == group.chat || (it.chat == group.chat && it.profile == group.profile)
                                }
                                val botExists = group.bot != null && currentState.bots.any { it.id == group.bot }
                                val canOpen = botExists || liveSession != null || savedChat != null ||
                                    (group.profile.isNotBlank() && group.project.isNotBlank() && group.chat != null)

                                val pathLabel = listOf(
                                    group.account,
                                    group.project,
                                    savedChat?.title?.takeIf { it.isNotBlank() } ?: group.title,
                                ).filter { it.isNotBlank() }.joinToString(" → ")
                                val toolLabel = listOf(group.tool, group.operation)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(cardBg)
                                        .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    // Status + Timestamp
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(statusColor),
                                        )
                                        Text(
                                            text = t(if (group.stopped) 1121 else 1120),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = statusColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        val timeLabel = formatSecurityTimestamp(group.at)
                                        if (timeLabel.isNotEmpty()) {
                                            Text(
                                                text = timeLabel,
                                                style = UtaruMonoStyle.copy(fontSize = 11.sp),
                                                color = cardInk.muted,
                                            )
                                        }
                                    }

                                    // Tool · Operation
                                    if (toolLabel.isNotBlank()) {
                                        Text(
                                            text = toolLabel,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = cardInk.fg,
                                        )
                                    }

                                    // Account → Project → Chat
                                    if (pathLabel.isNotBlank()) {
                                        Text(
                                            text = pathLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cardInk.muted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    // Collapsible repeated attempts (matching web 5-minute grouping)
                                    if (group.times.size > 1) {
                                        val isExpanded = expandedGroups[group.id] == true
                                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { expandedGroups[group.id] = !isExpanded }
                                                    .padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = null,
                                                    tint = cardInk.muted,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = "${t(1147)} × ${group.times.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cardInk.muted,
                                                )
                                            }
                                            if (isExpanded) {
                                                Column(
                                                    modifier = Modifier.padding(start = 18.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    group.times.forEach { ts ->
                                                        Text(
                                                            text = formatSecurityTimestamp(ts),
                                                            style = UtaruMonoStyle.copy(fontSize = 11.sp),
                                                            color = cardInk.muted,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Jump to chat / bot action
                                    if (canOpen) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                            horizontalArrangement = Arrangement.End,
                                        ) {
                                            UtaruActionButton(
                                                onClick = {
                                                    onDismiss()
                                                    if (group.bot != null) {
                                                        onJumpToBot(group.bot)
                                                    } else {
                                                        onJumpToChat(group.profile, group.project, group.chat)
                                                    }
                                                },
                                                padding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            ) {
                                                Text(
                                                    text = t(1129),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasMore) {
                                val lastId = rawEvents.lastOrNull()?.optLong("id", 0L) ?: 0L
                                if (lastId > 0L) {
                                    UtaruActionButton(
                                        enabled = !actionBusy,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { fetchLog(beforeId = lastId) },
                                    ) {
                                        Text(
                                            text = t(914),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Clean 50/50 bottom footer when there are recorded events
                if (latest > 0L) {
                    UtaruDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruActionButton(
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f),
                            onClick = { fetchLog(action = "read") },
                        ) {
                            Text(
                                text = t(1117),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        UtaruActionButton(
                            enabled = !actionBusy,
                            danger = true,
                            modifier = Modifier.weight(1f),
                            onClick = { confirmClear = true },
                        ) {
                            Text(
                                text = t(1118),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        Dialog(
            onDismissRequest = { if (!actionBusy) confirmClear = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(0.86f),
                shape = RoundedCornerShape(16.dp),
                color = p.windows,
                border = BorderStroke(1.dp, p.border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = t(1118),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                    )
                    Text(
                        text = t(1119),
                        style = MaterialTheme.typography.bodySmall,
                        color = winInk.muted,
                    )
                    UtaruDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruActionButton(
                            enabled = !actionBusy,
                            danger = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                confirmClear = false
                                fetchLog(action = "clear")
                            },
                        ) {
                            Text(
                                text = if (isRu) "Очистить" else "Clear",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        UtaruActionButton(
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f),
                            onClick = { confirmClear = false },
                        ) {
                            Text(
                                text = if (isRu) "Отменить" else t(12),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
