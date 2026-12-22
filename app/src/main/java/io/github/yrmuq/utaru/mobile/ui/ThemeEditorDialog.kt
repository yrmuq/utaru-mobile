package io.github.yrmuq.utaru.mobile.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.yrmuq.utaru.mobile.data.AppUiState
import io.github.yrmuq.utaru.mobile.data.UtaruRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private val themeRegionLabels = listOf(
    "background" to 416,
    "header" to 417,
    "sidebar" to 417,
    "windows" to 417,
    "status" to 417,
    "menu" to 418,
    "submenu" to 610,
    "buttons" to 418,
    "selected" to 419,
    "accent" to 422,
    "link" to 611,
    "border" to 423,
    "light_text" to 604,
    "dark_text" to 605,
    "light_muted" to 606,
    "dark_muted" to 607,
    "light_border" to 608,
    "dark_border" to 609,
    "success" to 424,
    "warning" to 425,
    "error" to 426,
    "agent_message" to 428,
    "approval" to 425,
    "vault_approval" to 574,
    "code" to 429,
    "input" to 430,
)

/**
 * 26-region Utaru INI Theme Editor.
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
    var tone by remember { mutableStateOf("dark") } // dark (Black) or light (White)
    var editingId by remember { mutableStateOf<String?>(null) }
    val colors = remember { mutableStateMapOf<String, String>().apply { putAll(IniThemeEngine.darkDefaults) } }
    var selectedRegion by remember { mutableStateOf("background") }
    var useBgImage by remember { mutableStateOf(false) }
    var bgMode by remember { mutableStateOf("stretch") }
    var bgDataUrl by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    // HSV sliders synced to selectedRegion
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
            val mime = context.contentResolver.getType(uri) ?: "image/png"
            val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } } ?: return@launch
            if (bytes.size > 5 * 1024 * 1024) {
                repo.setError(t(565))
                return@launch
            }
            bgDataUrl = "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
        }
    }

    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.95f).heightIn(max = 660.dp),
            shape = RoundedCornerShape(10.dp),
            color = p.windows,
            border = BorderStroke(1.dp, p.border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(t(435), style = MaterialTheme.typography.titleSmall, color = winInk.fg)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UtaruActionButton(onClick = { repo.openThemeDemo(); onDismiss() }, padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(t(432), style = MaterialTheme.typography.labelSmall)
                        }
                        UtaruIconBtn(onClick = onDismiss) { Icon(Icons.Rounded.Close, t(741), tint = winInk.fg, modifier = Modifier.size(16.dp)) }
                    }
                }
                UtaruDivider()

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Clone from built-in or existing custom theme
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        UtaruActionButton(onClick = { editingId = null; tone = "dark"; colors.putAll(IniThemeEngine.darkDefaults) }) { Text(t(5), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { editingId = null; tone = "light"; colors.putAll(IniThemeEngine.lightDefaults) }) { Text(t(6), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { editingId = null; tone = "light"; colors.putAll(IniThemeEngine.silverDefaults) }) { Text(t(305), style = MaterialTheme.typography.labelSmall) }
                        state.appearance.themes.forEach { existing ->
                            UtaruActionButton(onClick = {
                                editingId = existing.id
                                themeName = existing.name
                                tone = existing.mode
                                val base = if (existing.mode == "light") IniThemeEngine.lightDefaults else IniThemeEngine.darkDefaults
                                colors.clear(); colors.putAll(base); colors.putAll(existing.colors)
                                useBgImage = existing.backgroundImageUrl != null
                                bgMode = existing.backgroundMode
                            }, selected = editingId == existing.id) { Text(existing.name, style = MaterialTheme.typography.labelSmall) }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        UtaruInputField(value = themeName, onValueChange = { themeName = it }, placeholder = t(413), modifier = Modifier.weight(1f))
                        UtaruActionButton(onClick = { tone = "dark" }, selected = tone == "dark") { Text(t(5), style = MaterialTheme.typography.labelSmall) }
                        UtaruActionButton(onClick = { tone = "light" }, selected = tone == "light") { Text(t(6), style = MaterialTheme.typography.labelSmall) }
                    }

                    // Active color picker (HSV + hex)
                    UtaruPanelCard(backgroundColor = p.buttons, cornerRadius = 8.dp, contentPadding = PaddingValues(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(IniThemeEngine.parseHex(colors[selectedRegion]))
                                    .border(1.dp, p.border, RoundedCornerShape(6.dp)),
                            )
                            Text(selectedRegion, style = UtaruMonoStyle.copy(fontWeight = FontWeight.Bold), color = p.buttonsInk.fg, modifier = Modifier.weight(1f))
                            UtaruInputField(
                                value = hexDraft,
                                onValueChange = {
                                    hexDraft = it
                                    if (IniThemeEngine.hexRegex.matches(it.trim())) {
                                        colors[selectedRegion] = it.trim().lowercase()
                                    }
                                },
                                monospace = true,
                                modifier = Modifier.size(width = 96.dp, height = 34.dp),
                            )
                        }
                        Text("${t(415)} (${hue.toInt()}°)", style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.muted)
                        Slider(value = hue, onValueChange = { hue = it; applyHsv() }, valueRange = 0f..360f)
                        Text("S ${(sat * 100).toInt()}% · V ${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = p.buttonsInk.muted)
                        Slider(value = sat, onValueChange = { sat = it; applyHsv() }, valueRange = 0f..1f)
                        Slider(value = value, onValueChange = { value = it; applyHsv() }, valueRange = 0f..1f)
                    }

                    // 26 color fields grid
                    themeRegionLabels.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { (key, labelId) ->
                                val hex = colors[key] ?: "#111319"
                                val sel = selectedRegion == key
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (sel) p.selected else p.buttons)
                                        .border(1.dp, if (sel) p.link else p.border, RoundedCornerShape(6.dp))
                                        .clickable { selectedRegion = key }
                                        .padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(IniThemeEngine.parseHex(hex))
                                            .border(1.dp, p.border, RoundedCornerShape(4.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(key, style = UtaruMonoStyle.copy(fontSize = 10.sp), color = if (sel) p.selectedInk.fg else p.buttonsInk.fg, maxLines = 1)
                                        Text(t(labelId), style = MaterialTheme.typography.labelSmall, color = if (sel) p.selectedInk.muted else p.buttonsInk.muted, maxLines = 1)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    // Optional background image
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(t(365), style = MaterialTheme.typography.bodySmall, color = winInk.fg)
                        Switch(checked = useBgImage, onCheckedChange = { useBgImage = it })
                    }
                    if (useBgImage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UtaruActionButton(onClick = { bgMode = "stretch" }, selected = bgMode == "stretch") { Text("Stretch", style = MaterialTheme.typography.labelSmall) }
                            UtaruActionButton(onClick = { bgMode = "tile" }, selected = bgMode == "tile") { Text("Tile", style = MaterialTheme.typography.labelSmall) }
                            UtaruActionButton(onClick = { imagePicker.launch("image/*") }) { Text(t(1339), style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                UtaruDivider()
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    UtaruActionButton(enabled = !saving, onClick = onDismiss) { Text(t(12), style = MaterialTheme.typography.bodySmall) }
                    UtaruActionButton(
                        enabled = !saving && themeName.isNotBlank(),
                        accent = true,
                        onClick = {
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
                                if (useBgImage && !bgDataUrl.isNullOrBlank()) {
                                    body.put("backgroundImage", JSONObject().put("dataUrl", bgDataUrl).put("mode", bgMode))
                                } else if (!useBgImage) {
                                    body.put("backgroundImage", JSONObject.NULL)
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
                    ) { Text(t(14), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}
