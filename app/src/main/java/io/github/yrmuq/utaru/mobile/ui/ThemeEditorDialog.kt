package io.github.yrmuq.utaru.mobile.ui

import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val themeRegionLabels = listOf(
    "background" to 416,
    "header" to 549,
    "sidebar" to 550,
    "windows" to 551,
    "status" to 552,
    "menu" to 546,
    "submenu" to 610,
    "approval" to 553,
    "vault_approval" to 697,
    "input" to 430,
    "code" to 429,
    "agent_message" to 428,
    "accent" to 422,
    "link" to 611,
    "warning" to 425,
    "success" to 424,
    "error" to 426,
    "light_text" to 604,
    "dark_text" to 605,
    "light_muted" to 606,
    "dark_muted" to 607,
    "border" to 423,
    "light_border" to 608,
    "dark_border" to 609,
    "buttons" to 418,
    "selected" to 419,
)

private val validBgImageExt = Regex("""\.(png|jpe?g|webp|gif|avif)$""", RegexOption.IGNORE_CASE)

/**
 * 26-region Utaru INI Theme Editor with live mini preview and exact server background payload.
 */
@Composable
fun ThemeEditorDialog(
    state: AppUiState,
    repo: UtaruRepository,
    onDismiss: () -> Unit,
) {
    val t = repo.i18n
    val p = LocalUtaruColors.current
    val winInk = p.windowInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var themeName by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("Black") } // "Black" (dark) or "White" (light)
    var editingId by remember { mutableStateOf<String?>(null) }
    val colors = remember { mutableStateMapOf<String, String>().apply { putAll(IniThemeEngine.darkDefaults) } }
    var selectedRegion by remember { mutableStateOf("background") }
    var useBgImage by remember { mutableStateOf(false) }
    var bgMode by remember { mutableStateOf("stretch") }
    var bgFileName by remember { mutableStateOf<String?>(null) }
    var bgRawBase64 by remember { mutableStateOf<String?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val currentColor = IniThemeEngine.parseHex(colors[selectedRegion])
    val initialHsv = remember(selectedRegion, colors[selectedRegion]) {
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(
            (currentColor.red * 255).toInt(),
            (currentColor.green * 255).toInt(),
            (currentColor.blue * 255).toInt(),
            hsv,
        )
        hsv
    }
    var hue by remember(selectedRegion) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(selectedRegion) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(selectedRegion) { mutableFloatStateOf(initialHsv[2]) }
    var hexDraft by remember(selectedRegion, colors[selectedRegion]) { mutableStateOf(colors[selectedRegion].orEmpty()) }

    fun applyHsv() {
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
        val hex = String.format("#%06x", 0xFFFFFF and argb)
        colors[selectedRegion] = hex
        hexDraft = hex
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            localError = null
            val mime = context.contentResolver.getType(uri) ?: "image/png"
            var resolvedName = ""
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) resolvedName = c.getString(0).orEmpty()
            }
            if (!validBgImageExt.containsMatchIn(resolvedName)) {
                val ext = when {
                    mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                    mime.contains("webp") -> "webp"
                    mime.contains("gif") -> "gif"
                    mime.contains("avif") -> "avif"
                    else -> "png"
                }
                resolvedName = "background.$ext"
            }
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return@launch
            if (bytes.size > 5 * 1024 * 1024) {
                localError = t(565)
                return@launch
            }
            bgFileName = resolvedName
            bgRawBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }

    val canSave = !saving && (editingId != null || themeName.isNotBlank())

    UtaruModalDialog(
        title = t(435),
        onDismiss = { if (!saving) onDismiss() },
        closeContentDescription = t(741),
        maxHeight = 680.dp,
        headerActions = {
            UtaruActionButton(
                onClick = { repo.openThemeDemo(); onDismiss() },
                padding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
            ) {
                Text(t(432), style = MaterialTheme.typography.labelSmall)
            }
        },
        footer = {
            UtaruActionButton(
                enabled = !saving,
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            ) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
            UtaruActionButton(
                enabled = canSave,
                accent = true,
                onClick = {
                    if (useBgImage && bgFileName.isNullOrBlank()) {
                        localError = t(566)
                        return@UtaruActionButton
                    }
                    localError = null
                    saving = true
                    scope.launch {
                        val colorsJson = JSONObject()
                        IniThemeEngine.allColorKeys.forEach { k ->
                            colors[k]?.takeIf { IniThemeEngine.hexRegex.matches(it) }?.let { colorsJson.put(k, it) }
                        }
                        val body = JSONObject()
                            .put("name", themeName.trim())
                            .put("tone", tone)
                            .put("colors", colorsJson)
                        editingId?.let { body.put("id", it) }
                        if (useBgImage) {
                            val bgObj = JSONObject()
                                .put("enabled", true)
                                .put("fileName", bgFileName)
                                .put("mode", bgMode)
                            if (!bgRawBase64.isNullOrBlank()) {
                                bgObj.put("data", bgRawBase64)
                            }
                            body.put("backgroundImage", bgObj)
                        } else {
                            body.put("backgroundImage", JSONObject().put("enabled", false))
                        }
                        val saved = repo.runAuthed { b, tok -> repo.api.post(b, "appearance/themes", tok, body) }
                        saving = false
                        if (saved != null) {
                            repo.refreshAppearance(refresh = true)
                            val newId = saved.optString("id").takeIf { it.isNotBlank() }
                            if (newId != null) repo.updateTheme(newId)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
        },
    ) {
        // Live mini preview strip
        val pvHeader = IniThemeEngine.parseHex(colors["header"])
        val pvBg = IniThemeEngine.parseHex(colors["background"])
        val pvSidebar = IniThemeEngine.parseHex(colors["sidebar"])
        val pvAgent = IniThemeEngine.parseHex(colors["agent_message"])
        val pvAccent = IniThemeEngine.parseHex(colors["accent"])
        val pvBorder = IniThemeEngine.parseHex(colors["border"])
        val pvLink = IniThemeEngine.parseHex(colors["link"])
        val pvTextLight = IniThemeEngine.parseHex(colors["light_text"])
        val pvTextDark = IniThemeEngine.parseHex(colors["dark_text"])
        val headerFg = if (IniThemeEngine.isDarkColor(pvHeader)) pvTextLight else pvTextDark
        val agentFg = if (IniThemeEngine.isDarkColor(pvAgent)) pvTextLight else pvTextDark
        val accentFg = if (IniThemeEngine.isDarkColor(pvAccent)) pvTextLight else pvTextDark

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, pvBorder, RoundedCornerShape(10.dp)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().background(pvHeader).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Utaru", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = headerFg)
                Text(themeName.ifBlank { t(436) }, style = MaterialTheme.typography.labelSmall, color = pvLink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(modifier = Modifier.fillMaxWidth().height(54.dp).background(pvBg)) {
                Box(modifier = Modifier.width(42.dp).height(54.dp).background(pvSidebar).border(0.5.dp, pvBorder))
                Column(
                    modifier = Modifier.weight(1f).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(pvAgent)
                            .border(0.5.dp, pvBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text("Hello", fontSize = 10.sp, color = agentFg)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(pvAccent)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text("OK", fontSize = 10.sp, color = accentFg)
                        }
                    }
                }
            }
        }

        // Source preset selector (new from built-in or edit existing custom)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            UtaruActionButton(
                onClick = {
                    editingId = null; themeName = ""; tone = "Black"
                    colors.putAll(IniThemeEngine.darkDefaults)
                    useBgImage = false; bgFileName = null; bgRawBase64 = null
                },
                selected = editingId == null && tone == "Black",
            ) { Text(t(5), style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(
                onClick = {
                    editingId = null; themeName = ""; tone = "White"
                    colors.putAll(IniThemeEngine.lightDefaults)
                    useBgImage = false; bgFileName = null; bgRawBase64 = null
                },
                selected = editingId == null && tone == "White",
            ) { Text(t(6), style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(
                onClick = {
                    editingId = null; themeName = ""; tone = "White"
                    colors.putAll(IniThemeEngine.silverDefaults)
                    useBgImage = false; bgFileName = null; bgRawBase64 = null
                },
            ) { Text(t(305), style = MaterialTheme.typography.labelSmall) }
            state.appearance.themes.forEach { existing ->
                val label = if (existing.legacy) "${existing.name} (${t(568)})" else existing.name
                UtaruActionButton(
                    onClick = {
                        editingId = existing.id
                        themeName = existing.name
                        tone = if (existing.mode == "light") "White" else "Black"
                        val base = if (existing.mode == "light") IniThemeEngine.lightDefaults else IniThemeEngine.darkDefaults
                        colors.clear(); colors.putAll(base); colors.putAll(existing.colors)
                        useBgImage = !existing.backgroundImageUrl.isNullOrBlank()
                        bgMode = existing.backgroundMode
                        bgFileName = existing.backgroundImageUrl?.substringAfterLast('/')?.substringBefore('?')
                        bgRawBase64 = null
                    },
                    selected = editingId == existing.id,
                ) { Text(label, style = MaterialTheme.typography.labelSmall) }
            }
        }

        // Theme name (only shown when creating a new theme, matching web) + Tone selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (editingId == null) {
                UtaruInputField(value = themeName, onValueChange = { themeName = it }, placeholder = t(413), modifier = Modifier.weight(1f))
            } else {
                Text(themeName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = winInk.fg, modifier = Modifier.weight(1f))
            }
            UtaruActionButton(onClick = { tone = "Black" }, selected = tone == "Black") { Text(t(556).ifBlank { t(5) }, style = MaterialTheme.typography.labelSmall) }
            UtaruActionButton(onClick = { tone = "White" }, selected = tone == "White") { Text(t(557).ifBlank { t(6) }, style = MaterialTheme.typography.labelSmall) }
        }

        // Active color picker (HSV + hex)
        val selectedLabelId = themeRegionLabels.firstOrNull { it.first == selectedRegion }?.second ?: 416
        UtaruPanelCard(backgroundColor = p.buttons, cornerRadius = 10.dp, contentPadding = PaddingValues(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(IniThemeEngine.parseHex(colors[selectedRegion]))
                        .border(1.dp, p.border, RoundedCornerShape(7.dp)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(t(selectedLabelId), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = p.buttonsInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(selectedRegion, style = UtaruMonoStyle.copy(fontSize = 10.sp), color = p.buttonsInk.muted)
                }
                UtaruInputField(
                    value = hexDraft,
                    onValueChange = {
                        hexDraft = it
                        if (IniThemeEngine.hexRegex.matches(it.trim())) {
                            colors[selectedRegion] = it.trim().lowercase()
                        }
                    },
                    monospace = true,
                    modifier = Modifier.width(102.dp),
                )
            }
            Text("${t(415)} (${hue.toInt()}°)", style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.muted)
            Slider(value = hue, onValueChange = { hue = it; applyHsv() }, valueRange = 0f..360f)
            Text("S ${(sat * 100).toInt()}% · V ${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.muted)
            Slider(value = sat, onValueChange = { sat = it; applyHsv() }, valueRange = 0f..1f)
            Slider(value = value, onValueChange = { value = it; applyHsv() }, valueRange = 0f..1f)
        }

        // 26 color regions grid
        themeRegionLabels.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { (key, labelId) ->
                    val hex = colors[key] ?: "#111319"
                    val sel = selectedRegion == key
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) p.selected else p.buttons)
                            .border(1.dp, if (sel) p.link else p.border, RoundedCornerShape(8.dp))
                            .clickable { selectedRegion = key }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(IniThemeEngine.parseHex(hex))
                                .border(1.dp, p.border, RoundedCornerShape(4.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t(labelId), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = if (sel) p.selectedInk.fg else p.buttonsInk.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(hex, style = UtaruMonoStyle.copy(fontSize = 10.sp), color = if (sel) p.selectedInk.muted else p.buttonsInk.muted, maxLines = 1)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // Background image section (matching server schema!)
        UtaruSwitchRow(
            label = t(558),
            checked = useBgImage,
            onCheckedChange = { useBgImage = it; localError = null },
        )
        if (useBgImage) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                UtaruActionButton(onClick = { bgMode = "stretch" }, selected = bgMode == "stretch", modifier = Modifier.weight(1f)) {
                    Text(t(560), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                UtaruActionButton(onClick = { bgMode = "tile" }, selected = bgMode == "tile", modifier = Modifier.weight(1f)) {
                    Text(t(561), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                UtaruActionButton(onClick = { imagePicker.launch("image/*") }) {
                    Text(t(563), style = MaterialTheme.typography.labelSmall)
                }
                Text(
                    text = bgFileName ?: t(564),
                    style = MaterialTheme.typography.labelSmall,
                    color = winInk.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (!localError.isNullOrBlank()) {
            Text(localError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = p.error)
        }
    }
}
