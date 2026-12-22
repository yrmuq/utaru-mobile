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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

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

    var attempt by remember(profile.id) { mutableStateOf<String?>(null) }
    var method by remember(profile.id) { mutableStateOf(if (profile.provider == "codex") "code" else "oauth") }
    var statusObj by remember(profile.id) { mutableStateOf<JSONObject?>(null) }
    var codeInput by remember(profile.id) { mutableStateOf("") }
    var callbackInput by remember(profile.id) { mutableStateOf("") }

    fun startLogin(selectedMethod: String) {
        method = selectedMethod
        scope.launch {
            val body = JSONObject().put("profile", profile.id).put("view", "utaru").put("loginMethod", selectedMethod)
            val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/login", tok, body) }
            if (res != null) {
                attempt = res.optString("attempt").takeIf { it.isNotBlank() }
            }
        }
    }

    LaunchedEffect(profile.id) {
        startLogin(method)
    }

    LaunchedEffect(profile.id, attempt) {
        if (attempt == null) return@LaunchedEffect
        while (true) {
            delay(1500)
            val res = repo.runAuthed { b, tok -> repo.api.get(b, "profiles/${profile.id}/login", tok) }
            if (res != null) {
                statusObj = res
                val stage = res.optString("stage")
                if (stage == "complete") {
                    repo.refreshState()
                    repo.refreshUsage(profile.id, force = true)
                    onComplete()
                    break
                }
                if (stage == "failed" || stage == "cancelled") break
            }
        }
    }

    val stage = statusObj?.optString("stage").orEmpty()
    val stageLabel = when (stage) {
        "checking" -> t(80)
        "downloading-installer" -> t(81)
        "downloading" -> t(82)
        "installing" -> t(83)
        "opening", "starting" -> t(84)
        "complete" -> t(353)
        "failed" -> statusObj?.optString("error").orEmpty().ifBlank { t(354) }
        else -> stage.ifBlank { t(84) }
    }
    val authUrl = statusObj?.optString("authUrl").orEmpty()
    val deviceCode = statusObj?.optString("deviceCode").orEmpty()
    val needsCode = statusObj?.optString("input") == "code"
    val sessionId = statusObj?.optJSONObject("session")?.optString("id").orEmpty()
    val pct = statusObj?.optInt("percent", -1) ?: -1

    AlertDialog(
        onDismissRequest = {
            attempt?.let { att ->
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "profiles/login/cancel", tok, JSONObject().put("profile", profile.id).put("attempt", att)) }
                }
            }
            onDismiss()
        },
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text("${t(37)} · ${profile.label}", style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (profile.provider == "antigravity") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(onClick = { startLogin("oauth") }, selected = method == "oauth") { Text(t(252), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { startLogin("code") }, selected = method == "code") { Text(t(250), style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Text(stageLabel, style = MaterialTheme.typography.bodySmall, color = if (stage == "failed") p.error else winInk.muted)
                if (pct in 0..100) {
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
                if (profile.provider == "codex" && sessionId.isNotBlank()) {
                    Text(t(253), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruInputField(value = callbackInput, onValueChange = { callbackInput = it }, placeholder = t(254), modifier = Modifier.weight(1f))
                        UtaruActionButton(enabled = callbackInput.isNotBlank(), onClick = {
                            val cb = callbackInput.trim(); callbackInput = ""
                            scope.launch {
                                repo.runAuthed { b, tok -> repo.api.post(b, "sessions/oauth", tok, JSONObject().put("id", sessionId).put("callback", cb)) }
                            }
                        }) { Text(t(26), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        },
        confirmButton = {
            UtaruActionButton(onClick = {
                attempt?.let { att ->
                    scope.launch {
                        repo.runAuthed { b, tok -> repo.api.post(b, "profiles/login/cancel", tok, JSONObject().put("profile", profile.id).put("attempt", att)) }
                    }
                }
                onDismiss()
            }) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
        },
    )
}

@Composable
fun AccountStorageDialog(
    profile: ProfileItem,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<JSONObject?>(null) }
    var olderThan by remember { mutableStateOf("30d") }
    var minSize by remember { mutableStateOf("") }
    var keepRecent by remember { mutableStateOf("20") }
    var previewNote by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            data = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", profile.id).put("action", "list")) }
        }
    }
    LaunchedEffect(profile.id) { reload() }

    val items = remember(data) { data?.optJSONArray("conversations").toObjectList() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 600.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${t(1237)} · ${profile.label}", style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    UtaruIconBtn(onClick = onDismiss) { Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp)) }
                }
                if (data != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(t(1244, "count" to data!!.optInt("count", items.size)), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                        val totalSize = data!!.optString("totalSize")
                        if (totalSize.isNotBlank()) Text(t(1245, "size" to totalSize), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        val backupSize = data!!.optString("backupSize")
                        if (backupSize.isNotBlank()) Text(t(1246, "size" to backupSize), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UtaruActionButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", profile.id).put("action", "compact")) }
                            reload()
                        }
                    }) { Text(t(1238), style = MaterialTheme.typography.labelMedium) }
                    UtaruActionButton(onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", profile.id).put("action", "undo")) }
                            reload()
                        }
                    }) { Text(t(1239), style = MaterialTheme.typography.labelMedium) }
                    UtaruActionButton(danger = true, onClick = {
                        scope.launch {
                            repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", profile.id).put("action", "delete-backups")) }
                            reload()
                        }
                    }) { Text(t(1240), style = MaterialTheme.typography.labelMedium) }
                }

                // Clean filter panel (always passes valid filters so UTR-241 is never triggered!)
                UtaruPanelCard(backgroundColor = p.buttons, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
                    Text(t(1292), style = MaterialTheme.typography.labelMedium, color = p.buttonsInk.fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruInputField(value = olderThan, onValueChange = { olderThan = it }, placeholder = t(1294), modifier = Modifier.weight(1f))
                        UtaruInputField(value = minSize, onValueChange = { minSize = it }, placeholder = t(1295), modifier = Modifier.weight(1f))
                        UtaruInputField(value = keepRecent, onValueChange = { keepRecent = it.filter(Char::isDigit) }, placeholder = t(1296), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(
                            enabled = olderThan.isNotBlank() || minSize.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val body = JSONObject().put("profile", profile.id).put("action", "clean-preview")
                                    if (olderThan.isNotBlank()) body.put("olderThan", olderThan.trim())
                                    if (minSize.isNotBlank()) body.put("minSize", minSize.trim())
                                    keepRecent.toIntOrNull()?.let { body.put("keepRecent", it) }
                                    val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, body) }
                                    previewNote = res?.optString("output", res.optString("summary", res.toString()))
                                }
                            },
                        ) { Text(t(1293), style = MaterialTheme.typography.labelMedium) }
                        UtaruActionButton(
                            danger = true,
                            enabled = olderThan.isNotBlank() || minSize.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val body = JSONObject().put("profile", profile.id).put("action", "clean")
                                    if (olderThan.isNotBlank()) body.put("olderThan", olderThan.trim())
                                    if (minSize.isNotBlank()) body.put("minSize", minSize.trim())
                                    keepRecent.toIntOrNull()?.let { body.put("keepRecent", it) }
                                    repo.runAuthed { b, tok -> repo.api.post(b, "profiles/conversations", tok, body) }
                                    previewNote = null
                                    reload()
                                }
                            },
                        ) { Text(t(1292), style = MaterialTheme.typography.labelMedium) }
                    }
                    if (!previewNote.isNullOrBlank()) {
                        Text(previewNote.orEmpty(), style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.buttonsInk.muted)
                    }
                }

                // Conversations list with individual delete
                items.forEach { conv ->
                    val cid = conv.optString("id")
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).border(1.dp, p.border, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(conv.optString("title", cid), style = MaterialTheme.typography.bodySmall, color = winInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(conv.optString("size"), style = UtaruMonoStyle.copy(fontSize = 11.sp), color = winInk.muted)
                        UtaruIconBtn(onClick = {
                            scope.launch {
                                repo.runAuthed { b, tok ->
                                    repo.api.post(b, "profiles/conversations", tok, JSONObject().put("profile", profile.id).put("action", "clean").put("ids", JSONArray().put(cid)))
                                }
                                reload()
                            }
                        }, size = 24.dp) { Icon(Icons.Rounded.Delete, t(29), tint = p.error, modifier = Modifier.size(14.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
fun OrchestratorDialog(
    profileId: String,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()

    var plannerModel by remember { mutableStateOf("") }
    var plannerEffort by remember { mutableStateOf("") }
    var execModel by remember { mutableStateOf("") }
    var execEffort by remember { mutableStateOf("") }
    var modelChoices by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    val effortChoices = listOf("" to t(1276), "low" to t(402), "medium" to t(403), "high" to t(404), "xhigh" to t(405))

    LaunchedEffect(profileId) {
        val res = repo.runAuthed { b, tok -> repo.api.post(b, "profiles/orchestrator", tok, JSONObject().put("profile", profileId).put("action", "read")) }
        val orch = res?.optJSONObject("orchestrator") ?: res
        plannerModel = orch?.optJSONObject("planner")?.optString("model").orEmpty()
        plannerEffort = orch?.optJSONObject("planner")?.optString("effort").orEmpty()
        execModel = orch?.optJSONObject("executor")?.optString("model").orEmpty()
        execEffort = orch?.optJSONObject("executor")?.optString("effort").orEmpty()
        modelChoices = res?.optJSONArray("models").toObjectList().map {
            it.optString("id") to ModelLabelFormatter.format(it.optString("label", it.optString("id")))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(t(1273), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t(1274), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                if (modelChoices.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        UtaruActionButton(onClick = { plannerModel = "" }, selected = plannerModel.isEmpty()) { Text(t(1276), style = MaterialTheme.typography.labelSmall) }
                        modelChoices.forEach { (id, label) ->
                            UtaruActionButton(onClick = { plannerModel = id }, selected = plannerModel == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                } else {
                    UtaruInputField(value = plannerModel, onValueChange = { plannerModel = it }, placeholder = t(1276))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    effortChoices.forEach { (id, label) ->
                        UtaruActionButton(onClick = { plannerEffort = id }, selected = plannerEffort == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                    }
                }

                UtaruDivider()
                Text(t(1275), style = MaterialTheme.typography.labelLarge, color = winInk.fg)
                if (modelChoices.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        UtaruActionButton(onClick = { execModel = "" }, selected = execModel.isEmpty()) { Text(t(1276), style = MaterialTheme.typography.labelSmall) }
                        modelChoices.forEach { (id, label) ->
                            UtaruActionButton(onClick = { execModel = id }, selected = execModel == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                } else {
                    UtaruInputField(value = execModel, onValueChange = { execModel = it }, placeholder = t(1276))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    effortChoices.forEach { (id, label) ->
                        UtaruActionButton(onClick = { execEffort = id }, selected = execEffort == id) { Text(label, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        },
        confirmButton = {
            UtaruActionButton(accent = true, onClick = {
                val orch = JSONObject()
                    .put("planner", JSONObject().put("model", plannerModel).put("effort", plannerEffort))
                    .put("executor", JSONObject().put("model", execModel).put("effort", execEffort))
                scope.launch {
                    repo.runAuthed { b, tok -> repo.api.post(b, "profiles/orchestrator", tok, JSONObject().put("profile", profileId).put("action", "write").put("orchestrator", orch)) }
                    onDismiss()
                }
            }) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
        },
        dismissButton = { UtaruActionButton(onClick = onDismiss) { Text(t(12), style = MaterialTheme.typography.bodySmall) } },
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
    val targetProjects = remember { mutableStateMapOf<String, String>() }

    fun reload() {
        scope.launch {
            data = repo.runAuthed { b, tok -> repo.api.get(b, "recovery", tok) }
        }
    }
    LaunchedEffect(Unit) { reload() }

    // Server returns { issues, projects } — NOT items!
    val issues = remember(data) { data?.optJSONArray("issues").toObjectList() }
    val projects = remember(data) { data?.optJSONArray("projects").toStringList() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(t(701), style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (issues.isEmpty()) {
                    Text(t(702), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                } else {
                    issues.forEach { issue ->
                        val prof = issue.optString("profile")
                        val id = issue.optString("id")
                        val kind = issue.optString("kind")
                        val key = "$prof/$id"
                        val chosenProj = targetProjects[key] ?: issue.optString("project").ifBlank { projects.firstOrNull().orEmpty() }

                        UtaruPanelCard(cornerRadius = 7.dp, contentPadding = PaddingValues(9.dp)) {
                            Text(issue.optString("title", id), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg)
                            Text(issue.optString("reason", kind), style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                            if (projects.isNotEmpty()) {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    projects.forEach { pr ->
                                        UtaruActionButton(onClick = { targetProjects[key] = pr }, selected = chosenProj == pr, padding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)) {
                                            Text(pr, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UtaruActionButton(accent = true, onClick = {
                                    scope.launch {
                                        val body = JSONObject().put("profile", prof).put("id", id)
                                        if (kind.isNotBlank()) body.put("kind", kind)
                                        if (chosenProj.isNotBlank()) body.put("project", chosenProj)
                                        data = repo.runAuthed { b, tok -> repo.api.post(b, "recovery/fix", tok, body) }
                                        repo.refreshState()
                                    }
                                }) { Text(t(705), style = MaterialTheme.typography.labelSmall) }
                                UtaruActionButton(danger = true, onClick = {
                                    scope.launch {
                                        data = repo.runAuthed { b, tok -> repo.api.post(b, "recovery/delete", tok, JSONObject().put("profile", prof).put("id", id)) }
                                        repo.refreshState()
                                    }
                                }) { Text(t(29), style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (issues.isNotEmpty()) {
                UtaruActionButton(accent = true, onClick = {
                    val arr = JSONArray()
                    issues.forEach { issue ->
                        val prof = issue.optString("profile")
                        val id = issue.optString("id")
                        val kind = issue.optString("kind")
                        val chosenProj = targetProjects["$prof/$id"] ?: issue.optString("project").ifBlank { projects.firstOrNull().orEmpty() }
                        val entry = JSONObject().put("profile", prof).put("id", id)
                        if (kind.isNotBlank()) entry.put("kind", kind)
                        if (chosenProj.isNotBlank()) entry.put("project", chosenProj)
                        arr.put(entry)
                    }
                    scope.launch {
                        data = repo.runAuthed { b, tok -> repo.api.post(b, "recovery/fix-all", tok, JSONObject().put("items", arr)) }
                        repo.refreshState()
                    }
                }) { Text(t(706), style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { UtaruActionButton(onClick = onDismiss) { Text(t(27), style = MaterialTheme.typography.bodySmall) } },
    )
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
    val scope = rememberCoroutineScope()

    var data by remember { mutableStateOf<JSONObject?>(null) }
    var filterProfile by remember { mutableStateOf("") }
    var filterProject by remember { mutableStateOf("") }
    var filterTool by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            val body = JSONObject()
            if (filterProfile.isNotBlank()) body.put("profile", filterProfile)
            if (filterProject.isNotBlank()) body.put("project", filterProject)
            if (filterTool.isNotBlank()) body.put("tool", filterTool)
            data = repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, body) }
        }
    }
    LaunchedEffect(filterProfile, filterProject, filterTool) { reload() }

    // Server returns { events, profiles, projects, tools, unread, latest } — NOT entries!
    val events = remember(data) { data?.optJSONArray("events").toObjectList() }
    val latest = data?.optLong("latest", 0L) ?: 0L
    val projects = remember(data) { data?.optJSONArray("projects").toObjectList() }
    val tools = remember(data) { data?.optJSONArray("tools").toObjectList() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 640.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(t(1113), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (latest > 0L) {
                            UtaruActionButton(onClick = {
                                scope.launch {
                                    data = repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "read").put("through", latest)) }
                                    repo.refreshState()
                                }
                            }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(1117), style = MaterialTheme.typography.labelSmall) }
                            UtaruActionButton(danger = true, onClick = {
                                scope.launch {
                                    data = repo.runAuthed { b, tok -> repo.api.post(b, "security/log", tok, JSONObject().put("action", "clear").put("through", latest)) }
                                    repo.refreshState()
                                }
                            }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(1118), style = MaterialTheme.typography.labelSmall) }
                        }
                        UtaruIconBtn(onClick = onDismiss) { Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp)) }
                    }
                }

                // Filters
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    UtaruActionButton(onClick = { filterProject = "" }, selected = filterProject.isEmpty()) { Text(t(1115), style = MaterialTheme.typography.labelSmall) }
                    projects.forEach { pr ->
                        val name = pr.optString("name", pr.optString("id"))
                        UtaruActionButton(onClick = { filterProject = name }, selected = filterProject == name) { Text(name, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                if (tools.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        UtaruActionButton(onClick = { filterTool = "" }, selected = filterTool.isEmpty()) { Text(t(1116), style = MaterialTheme.typography.labelSmall) }
                        tools.forEach { tl ->
                            val key = tl.optString("key", tl.optString("id", tl.optString("name")))
                            UtaruActionButton(onClick = { filterTool = key }, selected = filterTool == key) { Text(tl.optString("name", key), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }
                UtaruDivider()

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (events.isEmpty()) {
                        Text(t(1122), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                    } else {
                        events.forEach { ev ->
                            val unread = ev.optBoolean("unread")
                            val stopped = ev.optBoolean("stopped")
                            val proj = ev.optString("project")
                            val prof = ev.optString("profile")
                            val chat = ev.optString("chat").takeIf { it.isNotBlank() }
                            val bot = ev.optString("bot").takeIf { it.isNotBlank() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .border(1.dp, if (unread) p.error else p.border, RoundedCornerShape(7.dp))
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${ev.optString("tool")} · $proj",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = winInk.fg,
                                    )
                                    Text(
                                        if (stopped) t(1121) else t(1120),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (stopped) p.error else p.warning,
                                    )
                                }
                                if (bot != null || (prof.isNotBlank() && proj.isNotBlank())) {
                                    UtaruActionButton(onClick = {
                                        onDismiss()
                                        if (bot != null) onJumpToBot(bot) else onJumpToChat(prof, proj, chat)
                                    }, padding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)) { Text(t(1129), style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
