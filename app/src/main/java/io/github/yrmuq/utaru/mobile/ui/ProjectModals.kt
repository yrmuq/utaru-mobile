package io.github.yrmuq.utaru.mobile.ui

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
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
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.StateSnapshot
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toObjectList
import io.github.yrmuq.utaru.mobile.data.JsonParsers.toStringList
import io.github.yrmuq.utaru.mobile.data.ProfileItem
import io.github.yrmuq.utaru.mobile.data.ProjectItem
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import io.github.yrmuq.utaru.mobile.data.UtaruUrls
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun AccountEditorDialog(
    repo: UtaruRepository,
    editing: ProfileItem?,
    onLogout: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()
    val baseUrl = repo.currentBaseUrl()

    var provider by remember { mutableStateOf(editing?.provider ?: "antigravity") }
    var label by remember { mutableStateOf(editing?.label.orEmpty()) }
    var avatar by remember { mutableStateOf(editing?.avatar) }
    val defaultProviderHex = providerAccent(provider)
    var accent by remember {
        mutableStateOf(
            editing?.accent?.takeIf { it.isNotBlank() } ?: defaultProviderHex,
        )
    }
    var customColor by remember {
        mutableStateOf(
            !editing?.accent.isNullOrBlank() &&
                !editing!!.accent.equals(defaultProviderHex, ignoreCase = true),
        )
    }
    var saving by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    val isRu = t.code == "ru"

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f),
            shape = RoundedCornerShape(16.dp),
            color = p.windows,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (editing == null) t(10) else t(275),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = winInk.fg,
                )

                if (editing == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("antigravity", "codex", "grok").forEach { id ->
                            UtaruActionButton(
                                onClick = {
                                    provider = id
                                    if (!customColor) accent = providerAccent(id)
                                },
                                selected = provider == id,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                UtaruProviderBadge(id, size = 16.dp)
                                Text(providerName(id), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Account row: square avatar picker + equal-height account name input
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isRu) "Аккаунт" else "Account",
                        style = MaterialTheme.typography.bodySmall,
                        color = winInk.muted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.input)
                                .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                .clickable { showEmojiPicker = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            UtaruAccountAvatar(avatar, provider, baseUrl, size = 28.dp)
                        }
                        UtaruInputField(
                            value = label,
                            onValueChange = { label = it },
                            placeholder = "Work",
                            shape = RoundedCornerShape(8.dp),
                            verticalPadding = 0.dp,
                            modifier = Modifier.weight(1f).height(44.dp),
                        )
                    }
                }

                // Color row: square swatch picker + equal-height hex input + reset trash icon
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isRu) "Цвет" else "Color",
                        style = MaterialTheme.typography.bodySmall,
                        color = winInk.muted,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val previewColor = IniThemeEngine.parseHex(accent)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(p.input)
                                .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                .clickable { showColorPicker = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(previewColor)
                                    .border(1.dp, p.border, CircleShape),
                            )
                        }
                        UtaruInputField(
                            value = accent,
                            onValueChange = { next ->
                                accent = next
                                customColor = !next.trim().equals(defaultProviderHex, ignoreCase = true)
                            },
                            placeholder = defaultProviderHex,
                            monospace = true,
                            shape = RoundedCornerShape(8.dp),
                            verticalPadding = 0.dp,
                            modifier = Modifier.weight(1f).height(44.dp),
                        )
                        if (customColor) {
                            UtaruIconBtn(
                                danger = true,
                                onClick = {
                                    accent = defaultProviderHex
                                    customColor = false
                                },
                                size = 44.dp,
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = if (isRu) "Сбросить цвет" else "Reset color",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                if (editing != null && (onLogout != null || onDelete != null)) {
                    UtaruDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onLogout != null) {
                            UtaruActionButton(
                                enabled = !saving,
                                danger = true,
                                onClick = onLogout,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (isRu) "Выйти" else "Sign out",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (onDelete != null) {
                            UtaruActionButton(
                                enabled = !saving,
                                danger = true,
                                onClick = onDelete,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (isRu) "Удалить" else "Delete",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                val hasChanges = if (editing == null) {
                    true
                } else {
                    val normalizedAvatar = avatar?.trim()?.takeIf { it.isNotEmpty() }
                    val initialAvatar = editing.avatar?.trim()?.takeIf { it.isNotEmpty() }
                    val normalizedAccent = if (!customColor || accent.trim().equals(defaultProviderHex, ignoreCase = true)) {
                        null
                    } else {
                        accent.trim().lowercase()
                    }
                    val initialAccent = editing.accent?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
                    label.trim() != editing.label ||
                        normalizedAvatar != initialAvatar ||
                        normalizedAccent != initialAccent
                }

                if (hasChanges) {
                    UtaruDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruActionButton(
                            enabled = !saving && label.isNotBlank() && (!customColor || IniThemeEngine.hexRegex.matches(accent.trim())),
                            accent = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                saving = true
                                scope.launch {
                                    val normalizedAccent = accent.trim().lowercase()
                                    val accentValue: Any = if (!customColor || normalizedAccent.equals(defaultProviderHex, ignoreCase = true)) {
                                        JSONObject.NULL
                                    } else {
                                        normalizedAccent
                                    }
                                    val body = JSONObject()
                                        .put("label", label.trim())
                                        .put("avatar", avatar ?: JSONObject.NULL)
                                        .put("accent", accentValue)
                                    val res = if (editing == null) {
                                        body.put("provider", provider)
                                        repo.runAuthed { b, tok -> repo.api.post(b, "profiles", tok, body) }
                                    } else {
                                        body.put("profile", editing.id)
                                        repo.runAuthed { b, tok -> repo.api.post(b, "profiles/edit", tok, body) }
                                    }
                                    saving = false
                                    if (res != null) {
                                        repo.refreshState()
                                        onSaved()
                                    }
                                }
                            },
                        ) {
                            Text(
                                text = if (editing == null) t(299) else t(14),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        UtaruActionButton(
                            enabled = !saving,
                            modifier = Modifier.weight(1f),
                            onClick = onDismiss,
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

    if (showEmojiPicker) {
        EmojiPickerDialog(
            currentEmoji = avatar,
            isRu = isRu,
            onSelect = { picked ->
                avatar = picked
                showEmojiPicker = false
            },
            onDismiss = { showEmojiPicker = false },
        )
    }

    if (showColorPicker) {
        AccountColorPickerDialog(
            initialHex = accent,
            isRu = isRu,
            t = t,
            onPick = { pickedHex ->
                accent = pickedHex
                customColor = !pickedHex.equals(defaultProviderHex, ignoreCase = true)
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false },
        )
    }
}

@Composable
private fun AccountColorPickerDialog(
    initialHex: String,
    isRu: Boolean,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val startColor = IniThemeEngine.parseHex(initialHex)
    val startHsv = remember(initialHex) {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (startColor.red * 255).toInt(),
            (startColor.green * 255).toInt(),
            (startColor.blue * 255).toInt(),
            hsv,
        )
        hsv
    }
    var hue by remember(initialHex) { mutableFloatStateOf(startHsv[0]) }
    var sat by remember(initialHex) { mutableFloatStateOf(startHsv[1]) }
    var value by remember(initialHex) { mutableFloatStateOf(startHsv[2]) }
    var hexDraft by remember(initialHex) {
        val argb = android.graphics.Color.HSVToColor(startHsv)
        mutableStateOf(String.format("#%06x", 0xFFFFFF and argb))
    }

    fun syncFromHsv() {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
        hexDraft = String.format("#%06x", 0xFFFFFF and argb)
    }

    val liveColor = IniThemeEngine.parseHex(hexDraft)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(if (isRu) "Выбор цвета" else "Pick color", style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(liveColor)
                        .border(1.dp, p.border, RoundedCornerShape(8.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (isRu) "Оттенок" else "Hue", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruPillSlider(
                        value = hue,
                        onValueChange = { hue = it; syncFromHsv() },
                        valueRange = 0f..360f,
                        activeTrackColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))),
                    )
                    Text(if (isRu) "Насыщенность" else "Saturation", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruPillSlider(
                        value = sat,
                        onValueChange = { sat = it; syncFromHsv() },
                        valueRange = 0f..1f,
                        activeTrackColor = liveColor,
                    )
                    Text(if (isRu) "Яркость" else "Brightness", style = MaterialTheme.typography.labelSmall, color = winInk.muted)
                    UtaruPillSlider(
                        value = value,
                        onValueChange = { value = it; syncFromHsv() },
                        valueRange = 0f..1f,
                        activeTrackColor = liveColor,
                    )
                }
                UtaruInputField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        hexDraft = raw
                        val trimmed = raw.trim()
                        if (IniThemeEngine.hexRegex.matches(trimmed)) {
                            val parsed = IniThemeEngine.parseHex(trimmed)
                            val hsv = FloatArray(3)
                            android.graphics.Color.RGBToHSV(
                                (parsed.red * 255).toInt(),
                                (parsed.green * 255).toInt(),
                                (parsed.blue * 255).toInt(),
                                hsv,
                            )
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                        }
                    },
                    placeholder = "#3b82f6",
                    monospace = true,
                )
            }
        },
        confirmButton = {
            UtaruActionButton(
                enabled = IniThemeEngine.hexRegex.matches(hexDraft.trim()),
                accent = true,
                onClick = { onPick(hexDraft.trim().lowercase()) },
            ) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
        },
        dismissButton = {
            UtaruActionButton(onClick = onDismiss) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
        },
    )
}

@Composable
fun ExactNameDeleteDialog(
    title: String,
    warning: String,
    expectedName: String,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    var typed by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.windows,
        titleContentColor = winInk.fg,
        textContentColor = winInk.fg,
        title = { Text(title, style = MaterialTheme.typography.titleSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(warning, style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                Text(t(28, "name" to expectedName), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                UtaruInputField(value = typed, onValueChange = { typed = it }, placeholder = expectedName)
            }
        },
        confirmButton = {
            UtaruActionButton(
                enabled = typed.trim() == expectedName,
                danger = true,
                onClick = { onConfirm(typed.trim()) },
            ) { Text(t(29), style = MaterialTheme.typography.bodySmall) }
        },
        dismissButton = {
            UtaruActionButton(onClick = onDismiss) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
        },
    )
}

internal fun projectPolicyBody(project: String, policy: JSONObject, revision: String?): JSONObject =
    JSONObject().put("project", project).put("policy", policy).apply {
        if (revision != null) put("revision", revision)
    }

/**
 * Unified 4-tab Project Settings dialog matching web: General | Tools | Skills | Plugins.
 */
@Composable
fun ProjectSettingsDialog(
    project: ProjectItem,
    state: AppUiState,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var saved by remember { mutableStateOf(project) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("general") }
    var renameText by remember { mutableStateOf(project.name) }
    var noteText by remember { mutableStateOf(project.note) }
    var bindProfile by remember { mutableStateOf(project.profile) }
    var bindList by remember { mutableStateOf(project.list) }

    var catalog by remember { mutableStateOf<JSONObject?>(null) }
    val selectedTools = remember { mutableStateListOf<String>() }
    val selectedSkills = remember { mutableStateListOf<String>() }
    val selectedPlugins = remember { mutableStateListOf<String>() }
    var skillsWrite by remember { mutableStateOf(false) }
    var pluginsWrite by remember { mutableStateOf(false) }
    var initialTools by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initialSkills by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initialPlugins by remember { mutableStateOf<Set<String>>(emptySet()) }
    var initialSkillsWrite by remember { mutableStateOf(false) }
    var initialPluginsWrite by remember { mutableStateOf(false) }
    var policyLoaded by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loadAttempt by remember { mutableStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewPlugin by remember { mutableStateOf<Pair<String, JSONObject>?>(null) }
    var saving by remember { mutableStateOf(false) }
    val isRu = t.code == "ru"

    val remote = state.state.remotes[saved.name]
    var remoteBusy by remember(project.name) { mutableStateOf(false) }
    var remoteError by remember(project.name) { mutableStateOf<String?>(null) }
    var remoteUnknown by remember(project.name) { mutableStateOf(false) }

    LaunchedEffect(project.name, loadAttempt, saving) {
        if (saving || policyLoaded) return@LaunchedEffect
        loadError = null
        var problem: String? = null
        val res = repo.runAuthed(onError = { problem = it }) { b, tok -> repo.api.get(b, "policy?project=${UtaruUrls.encodeSegment(saved.name)}", tok) }
        if (res != null && res.optJSONObject("policy") != null && res.optJSONObject("catalog") != null) {
            revision = res.optString("revision").takeIf { !res.isNull("revision") && it.isNotBlank() }
            catalog = res.optJSONObject("catalog")
            val pol = res.optJSONObject("policy")
            val loadedTools = pol?.optJSONArray("tools").toStringList()
            val loadedSkills = pol?.optJSONArray("skills").toStringList()
            val loadedPlugins = pol?.optJSONArray("plugins").toStringList()
            val loadedSkillsWrite = pol?.optBoolean("skillsWrite", false) == true
            val loadedPluginsWrite = pol?.optBoolean("pluginsWrite", false) == true
            selectedTools.clear(); selectedTools.addAll(loadedTools)
            selectedSkills.clear(); selectedSkills.addAll(loadedSkills)
            selectedPlugins.clear(); selectedPlugins.addAll(loadedPlugins)
            skillsWrite = loadedSkillsWrite
            pluginsWrite = loadedPluginsWrite
            initialTools = loadedTools.toSet()
            initialSkills = loadedSkills.toSet()
            initialPlugins = loadedPlugins.toSet()
            initialSkillsWrite = loadedSkillsWrite
            initialPluginsWrite = loadedPluginsWrite
            policyLoaded = true
        } else loadError = problem ?: t(13)
    }

    val policyChanged = policyLoaded && (
        selectedTools.toSet() != initialTools ||
            selectedSkills.toSet() != initialSkills ||
            selectedPlugins.toSet() != initialPlugins ||
            skillsWrite != initialSkillsWrite ||
            pluginsWrite != initialPluginsWrite
        )
    val hasChanges = renameText.trim() != saved.name || noteText.trim() != saved.note ||
        bindProfile != saved.profile || bindList != saved.list || policyChanged

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 620.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header + tabs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        t(20, "name" to saved.name),
                        style = MaterialTheme.typography.titleSmall,
                        color = winInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    UtaruIconBtn(onClick = { if (!saving) onDismiss() }, size = 26.dp) {
                        Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    UtaruGlidingTabDock(
                        tabs = listOf(
                            "general" to t(1167),
                            "tools" to t(574),
                            "skills" to t(744),
                            "plugins" to t(960),
                        ),
                        selected = tab,
                        onSelect = { tab = it },
                    )
                }
                UtaruDivider()

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (saving || (tab != "general" && !policyLoaded && loadError == null)) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = p.link)
                    } else if (tab != "general" && !policyLoaded) {
                        Text(loadError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.error)
                        UtaruActionButton(onClick = { loadAttempt++ }) { Text(t(2400)) }
                    } else when (tab) {
                        "general" -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t(1168), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                                UtaruInputField(value = renameText, onValueChange = { renameText = it })
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t(1210), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                                UtaruInputField(value = noteText, onValueChange = { noteText = it }, placeholder = t(1210))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t(19), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    UtaruActionButton(
                                        onClick = { bindProfile = null; bindList = null },
                                        selected = bindProfile == null && bindList == null,
                                    ) {
                                        Text(t(17), style = MaterialTheme.typography.bodySmall)
                                    }
                                    state.state.profiles.forEach { prof ->
                                        UtaruActionButton(
                                            onClick = { bindProfile = prof.id; bindList = null },
                                            selected = bindProfile == prof.id,
                                        ) {
                                            Text(prof.label, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            if (state.state.projectLists.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(t(1211), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        UtaruActionButton(
                                            onClick = { bindList = null },
                                            selected = bindList == null,
                                        ) {
                                            Text("—", style = MaterialTheme.typography.bodySmall)
                                        }
                                        state.state.projectLists.forEach { pl ->
                                            UtaruActionButton(
                                                onClick = { bindProfile = null; bindList = pl.id },
                                                selected = bindProfile == null && bindList == pl.id,
                                            ) {
                                                Text(pl.name, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }

                            UtaruDivider()

                            // Grok Build does not provide the remote control service used by this dialog.
                            if (state.state.profiles.none { it.id == saved.profile && it.provider == "grok" }) Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val remStatus = if (remoteUnknown) "unknown" else state.state.remoteStatusFor(saved.name)
                                val remEnabled = remStatus == "enabled" || remStatus == "starting"
                                val remLabel = when (remStatus) {
                                    "enabled" -> t(62)
                                    "starting" -> t(63)
                                    "stopping" -> t(76)
                                    "unknown" -> t(1061)
                                    else -> t(61)
                                }
                                UtaruActionButton(
                                    enabled = !remoteBusy && remStatus != "stopping",
                                    danger = remEnabled,
                                    onClick = {
                                        remoteBusy = true
                                        remoteError = null
                                        scope.launch {
                                            val toggling = remStatus != "unknown"
                                            val result = if (!toggling) null else repo.runAuthed(onError = { remoteError = it }) { b, tok ->
                                                repo.api.post(b, "projects/remote", tok, JSONObject().put("project", saved.name).put("enabled", !remEnabled))
                                            }
                                            val refreshed = repo.refreshState()?.remoteStatusFor(saved.name)
                                            remoteUnknown = refreshed == null || refreshed == "unknown"
                                            if (toggling && remoteError == null) {
                                                val expected = if (remEnabled) setOf("disabled", "stopping") else setOf("enabled", "starting")
                                                if (result?.optString("status") !in expected || refreshed !in expected) remoteError = t(2415)
                                            }
                                            remoteBusy = false
                                        }
                                    },
                                ) { Text(if (remoteBusy) t(378) else remLabel, style = MaterialTheme.typography.bodySmall) }

                                if (remStatus == "enabled" && !remote?.url.isNullOrBlank()) {
                                    UtaruActionButton(onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, remote.url.toUri())) }
                                    }) {
                                        Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(14.dp))
                                        Text(t(75), style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                UtaruActionButton(danger = true, onClick = { showDeleteConfirm = true }) {
                                    Text(t(294), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (remoteUnknown || state.state.remoteStatusFor(saved.name) == "unknown") {
                                Text(t(2416), color = p.warningText, style = MaterialTheme.typography.bodySmall)
                            } else if (remote?.status == "failed") {
                                Text(remote.error.ifBlank { t(2415) }, color = p.error, style = MaterialTheme.typography.bodySmall)
                            }
                            remoteError?.let { FormError(it) { remoteError = null } }
                        }

                        "tools" -> {
                            val toolsArr = catalog?.optJSONArray("tools").toObjectList()
                            val allKeys = toolsArr.mapNotNull { it.optString("key").takeIf(String::isNotBlank) }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UtaruActionButton(onClick = { selectedTools.clear(); selectedTools.addAll(allKeys) }) {
                                    Text(t(1110), style = MaterialTheme.typography.labelMedium)
                                }
                                UtaruActionButton(onClick = { selectedTools.clear() }) {
                                    Text(t(1111), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            val grouped = toolsArr.groupBy { it.optString("group", it.optString("key").substringBefore(':')) }
                            grouped.forEach { (grp, entries) ->
                                Text(if (grp == "hass") t(2465) else grp.uppercase(), style = MaterialTheme.typography.labelMedium, color = p.link)
                                if (grp == "hass") Text(t(2485), style = MaterialTheme.typography.bodySmall, color = p.windowInk.muted)
                                entries.forEach { item ->
                                    val key = item.optString("key")
                                    val label = hassPermissionText(key)?.let { t(it) } ?: item.optString("name", key)
                                    if (key.isNotBlank()) {
                                        PolicyToggleRow(label = label, subtitle = if (grp == "hass") "" else key, checked = key in selectedTools) { checked ->
                                            if (checked) { if (key !in selectedTools) selectedTools.add(key) }
                                            else selectedTools.remove(key)
                                        }
                                    }
                                }
                            }
                        }

                        "skills" -> {
                            PolicyToggleRow(
                                label = t(1406),
                                checked = skillsWrite,
                                onCheckedChange = { skillsWrite = it },
                            )
                            UtaruDivider()
                            val skillsArr = catalog?.optJSONArray("skills").toObjectList()
                            val allKeys = skillsArr.mapNotNull { it.optString("key").takeIf(String::isNotBlank) }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UtaruActionButton(onClick = { selectedSkills.clear(); selectedSkills.addAll(allKeys) }) {
                                    Text(t(1110), style = MaterialTheme.typography.labelMedium)
                                }
                                UtaruActionButton(onClick = { selectedSkills.clear() }) {
                                    Text(t(1111), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            skillsArr.forEach { item ->
                                val key = item.optString("key")
                                val label = item.optString("name", key)
                                if (key.isNotBlank()) {
                                    PolicyToggleRow(label = label, subtitle = item.optString("description"), checked = key in selectedSkills) { checked ->
                                        if (checked) { if (key !in selectedSkills) selectedSkills.add(key) }
                                        else selectedSkills.remove(key)
                                    }
                                }
                            }
                        }

                        "plugins" -> {
                            PolicyToggleRow(
                                label = t(1408),
                                checked = pluginsWrite,
                                onCheckedChange = { pluginsWrite = it },
                            )
                            UtaruDivider()
                            val pluginsArr = catalog?.optJSONArray("plugins").toObjectList()
                            val allKeys = pluginsArr.mapNotNull { it.optString("key").takeIf(String::isNotBlank) }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                UtaruActionButton(onClick = { selectedPlugins.clear(); selectedPlugins.addAll(allKeys) }) {
                                    Text(t(1110), style = MaterialTheme.typography.labelMedium)
                                }
                                UtaruActionButton(onClick = { selectedPlugins.clear() }) {
                                    Text(t(1111), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            pluginsArr.forEach { item ->
                                val key = item.optString("key")
                                val label = item.optString("name", key)
                                val hasHooks = item.optBoolean("hasHooks")
                                val hasMcp = item.optBoolean("hasMcp")
                                val warnBadge = listOfNotNull(
                                    if (hasHooks) t(1290) else null,
                                    if (hasMcp) t(1291) else null,
                                ).joinToString(" · ")
                                if (key.isNotBlank()) {
                                    PolicyToggleRow(
                                        label = label,
                                        subtitle = warnBadge.ifBlank { item.optString("description") },
                                        subtitleWarn = warnBadge.isNotBlank(),
                                        checked = key in selectedPlugins,
                                        trailingAction = {
                                            UtaruIconBtn(
                                                onClick = {
                                                    scope.launch {
                                                        val pv = repo.runAuthed { b, tok ->
                                                            repo.api.post(b, "plugins", tok, JSONObject().put("action", "preview").put("id", key))
                                                        }
                                                        if (pv != null) previewPlugin = label to pv
                                                    }
                                                },
                                                size = 30.dp,
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Visibility,
                                                    contentDescription = t(966),
                                                    tint = winInk.muted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        },
                                    ) { checked ->
                                        if (checked) { if (key !in selectedPlugins) selectedPlugins.add(key) }
                                        else selectedPlugins.remove(key)
                                    }
                                }
                            }
                        }
                    }
                }

                saveError?.let { FormError(it) { saveError = null } }
                if (hasChanges) {
                    UtaruDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        UtaruActionButton(
                            enabled = !saving && renameText.isNotBlank(),
                            accent = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                saving = true
                                saveError = null
                                val target = saved.copy(
                                    name = renameText.trim(),
                                    note = noteText.trim(),
                                    profile = bindProfile,
                                    list = bindList.takeIf { bindProfile == null },
                                )
                                val policy = if (policyChanged) JSONObject()
                                    .put("tools", JSONArray(selectedTools))
                                    .put("skills", JSONArray(selectedSkills))
                                    .put("plugins", JSONArray(selectedPlugins))
                                    .put("skillsWrite", skillsWrite)
                                    .put("pluginsWrite", pluginsWrite) else null

                                scope.launch {
                                    suspend fun submit(path: String, body: JSONObject): Boolean {
                                        var error: String? = null
                                        val res = repo.runAuthed(onError = { error = it }) { b, tok ->
                                            repo.api.post(b, path, tok, body)
                                        }
                                        if (res != null && res.optBoolean("ok", true)) return true
                                        val detail = error ?: t(13)
                                        saveError = if (path == "policy") t(2496) + " " + detail else detail
                                        return false
                                    }
                                    try {
                                        if (target.name != saved.name) {
                                            val rename = JSONObject().put("name", saved.name).put("newName", target.name)
                                            if (!submit("projects/rename", rename)) return@launch
                                            saved = saved.copy(name = target.name)
                                        }
                                        if (target.note != saved.note) {
                                            val note = JSONObject().put("name", target.name).put("note", target.note)
                                            if (!submit("projects/note", note)) return@launch
                                            saved = saved.copy(note = target.note)
                                        }
                                        if (target.profile != saved.profile || target.list != saved.list) {
                                            val binding = JSONObject().put("name", target.name)
                                                .put("profile", target.profile ?: JSONObject.NULL)
                                                .put("list", target.list ?: JSONObject.NULL)
                                            if (!submit("projects/bind", binding)) return@launch
                                            saved = saved.copy(profile = target.profile, list = target.list)
                                        }
                                        if (policy != null && !submit("policy", projectPolicyBody(target.name, policy, revision))) {
                                            return@launch
                                        }
                                    } finally {
                                        try { repo.refreshState() } finally { saving = false }
                                    }
                                    onDismiss()
                                }
                            },
                        ) {
                            Text(
                                text = t(14),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        UtaruActionButton(
                            enabled = !saving,
                            modifier = Modifier.weight(1f),
                            onClick = onDismiss,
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

    if (showDeleteConfirm) {
        ExactNameDeleteDialog(
            title = t(21, "name" to saved.name),
            warning = t(22, "count" to project.chats.size),
            expectedName = saved.name,
            t = t,
            onConfirm = { exact ->
                showDeleteConfirm = false
                scope.launch {
                    val res = repo.runAuthed { b, tok ->
                        repo.api.post(b, "projects/delete", tok, JSONObject().put("name", saved.name).put("confirm", exact))
                    }
                    if (res != null) {
                        repo.refreshState()
                        onDismiss()
                    }
                }
            },
            onDismiss = { showDeleteConfirm = false },
        )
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

@Composable
internal fun PluginPreviewDialog(
    title: String,
    preview: JSONObject,
    t: io.github.yrmuq.utaru.mobile.data.I18n,
    onDismiss: () -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val hookCommands = remember(preview) { preview.optJSONArray("hookCommands").toObjectList() }
    val mcpServers = remember(preview) { preview.optJSONArray("mcpServers").toObjectList() }
    val pvFiles = remember(preview) { preview.optJSONArray("files").toObjectList() }
    val hasHooks = preview.optBoolean("hasHooks")
    val portableHooks = preview.optBoolean("portableHooks")
    val hasMcp = preview.optBoolean("hasMcp")
    val mcpNames = remember(preview) { preview.optJSONArray("mcpNames").toStringList() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 640.dp),
            shape = RoundedCornerShape(16.dp),
            color = p.windows,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title.ifBlank { preview.optString("name", t(966)) },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = winInk.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    UtaruIconBtn(onClick = onDismiss, size = 30.dp) {
                        Icon(Icons.Rounded.Close, t(27), tint = winInk.fg, modifier = Modifier.size(18.dp))
                    }
                }

                if (hasHooks || hasMcp) {
                    val badges = buildList {
                        if (hasHooks) add(t(if (portableHooks) 1336 else 1290))
                        if (hasMcp) {
                            val suffix = if (mcpNames.isNotEmpty()) " (${mcpNames.joinToString(", ")})" else ""
                            add(t(1291) + suffix)
                        }
                    }
                    Text(
                        text = badges.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.warningText,
                    )
                }

                UtaruDivider()

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (hookCommands.isNotEmpty()) {
                        Text(
                            text = t(1411),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = p.warningText,
                        )
                        hookCommands.forEach { cmdObj ->
                            val event = cmdObj.optString("event")
                            val matcher = cmdObj.optString("matcher")
                            val cmd = cmdObj.optString("command")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.input)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val header = listOf(event, matcher).filter { it.isNotBlank() }.joinToString(" · ")
                                if (header.isNotBlank()) {
                                    Text(
                                        text = header,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.inputInk.muted,
                                    )
                                }
                                Text(
                                    text = cmd,
                                    style = UtaruMonoStyle.copy(fontSize = 11.5.sp),
                                    color = p.inputInk.fg,
                                )
                            }
                        }
                    }

                    if (mcpServers.isNotEmpty()) {
                        Text(
                            text = t(1412),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = p.link,
                        )
                        mcpServers.forEach { srv ->
                            val srvName = srv.optString("name")
                            val target = srv.optString("command").ifBlank { srv.optString("url") }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.input)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = srvName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = p.inputInk.muted,
                                )
                                if (target.isNotBlank()) {
                                    Text(
                                        text = target,
                                        style = UtaruMonoStyle.copy(fontSize = 11.5.sp),
                                        color = p.inputInk.fg,
                                    )
                                }
                            }
                        }
                    }

                    if (pvFiles.isNotEmpty()) {
                        pvFiles.forEach { f ->
                            Text(
                                text = f.optString("path"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = winInk.fg,
                            )
                            Text(
                                text = f.optString("text"),
                                style = UtaruMonoStyle.copy(fontSize = 11.sp),
                                color = p.inputInk.fg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(p.input)
                                    .border(1.dp, p.border, RoundedCornerShape(8.dp))
                                    .padding(9.dp),
                            )
                        }
                    } else if (hookCommands.isEmpty() && mcpServers.isEmpty()) {
                        val rules = preview.optString("rules", preview.optString("content"))
                        Text(
                            text = rules.ifBlank { preview.toString(2) },
                            style = UtaruMonoStyle.copy(fontSize = 11.sp),
                            color = winInk.muted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyToggleRow(
    label: String,
    subtitle: String = "",
    subtitleWarn: Boolean = false,
    checked: Boolean,
    trailingAction: (@Composable () -> Unit)? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = winInk.fg)
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (subtitleWarn) p.warning else winInk.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailingAction?.invoke()
        UtaruPillSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Full Project Diff viewer matching web #project-diff-dialog:
 * branch badge, file filter (substring, f:path, -f:path), file list with A/M/D + stats,
 * and syntax-highlighted unified diff hunks.
 */
@Composable
fun ProjectDiffDialog(
    projectName: String,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    var loading by remember { mutableStateOf(true) }
    var diffData by remember { mutableStateOf<JSONObject?>(null) }
    var filterText by remember { mutableStateOf("") }
    var selectedPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(projectName) {
        loading = true
        diffData = repo.runAuthed { b, tok ->
            repo.api.post(b, "projects/diff", tok, JSONObject().put("project", projectName))
        }
        loading = false
    }

    val files = remember(diffData) { diffData?.optJSONArray("files").toObjectList() }
    val filteredFiles = remember(files, filterText) {
        val q = filterText.trim()
        if (q.isEmpty()) files
        else {
            val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
            files.filter { f ->
                val path = f.optString("path").lowercase()
                val diff = f.optString("diff").lowercase()
                tokens.all { tok ->
                    when {
                        tok.startsWith("-f:", true) -> !path.contains(tok.substring(3).lowercase())
                        tok.startsWith("f:", true) -> path.contains(tok.substring(2).lowercase())
                        else -> path.contains(tok.lowercase()) || diff.contains(tok.lowercase())
                    }
                }
            }
        }
    }
    val currentFile = filteredFiles.firstOrNull { it.optString("path") == selectedPath } ?: filteredFiles.firstOrNull()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.95f),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(t(1228), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    val branch = diffData?.optString("branch").orEmpty()
                    if (branch.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.selected)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(branch, style = MaterialTheme.typography.labelSmall, color = p.selectedInk.fg)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    UtaruIconBtn(onClick = onDismiss, size = 26.dp) {
                        Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp))
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    UtaruInputField(value = filterText, onValueChange = { filterText = it }, placeholder = t(1229))
                }
                UtaruDivider()

                when {
                    loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(t(1206), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        }
                    }
                    diffData?.optBoolean("isGit", true) == false -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(t(1230), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        }
                    }
                    filteredFiles.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(t(1231), style = MaterialTheme.typography.bodySmall, color = winInk.muted)
                        }
                    }
                    else -> {
                        // Top file strip (max 34% height) + bottom diff view
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp).padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            items(filteredFiles, key = { it.optString("path") }) { f ->
                                val path = f.optString("path")
                                val status = f.optString("status", "M")
                                val added = f.optInt("added", f.optInt("additions", 0))
                                val deleted = f.optInt("deleted", f.optInt("deletions", 0))
                                val isSelected = path == currentFile?.optString("path")
                                val stColor = when (status) {
                                    "A", "?" -> p.success
                                    "D" -> p.error
                                    else -> p.warning
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) p.selected else Color.Transparent)
                                        .clickable { selectedPath = path }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(status, style = UtaruMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = stColor)
                                    Text(
                                        path,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) p.selectedInk.fg else winInk.fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (added > 0) Text("+$added", style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.success)
                                    if (deleted > 0) Text("-$deleted", style = UtaruMonoStyle.copy(fontSize = 11.sp), color = p.error)
                                }
                            }
                        }
                        UtaruDivider()
                        val rawDiff = currentFile?.optString("diff").orEmpty()
                        val lines = remember(rawDiff) { rawDiff.lines() }
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .background(p.code)
                                .horizontalScroll(rememberScrollState())
                                .padding(8.dp),
                        ) {
                            items(lines) { line ->
                                val (bg, fg) = when {
                                    line.startsWith("+++") || line.startsWith("---") -> Color.Transparent to p.codeInk.muted
                                    line.startsWith("+") -> p.success.copy(alpha = 0.16f) to p.codeInk.fg
                                    line.startsWith("-") -> p.error.copy(alpha = 0.16f) to p.codeInk.fg
                                    line.startsWith("@@") -> p.accent.copy(alpha = 0.25f) to p.link
                                    else -> Color.Transparent to p.codeInk.fg
                                }
                                Text(
                                    text = line.ifEmpty { " " },
                                    style = UtaruMonoStyle.copy(fontSize = 11.5.sp),
                                    color = fg,
                                    modifier = Modifier.background(bg).padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun StateSnapshot.remoteStatusFor(project: String): String {
    val entry = remotes[project] ?: return if (remotesKnown) "disabled" else "unknown"
    return when (entry.status) {
        "enabled", "starting", "stopping", "failed", "disabled" -> entry.status
        else -> "unknown"
    }
}
