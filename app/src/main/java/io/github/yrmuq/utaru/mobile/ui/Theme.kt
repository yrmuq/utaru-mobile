package io.github.yrmuq.utaru.mobile.ui

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil3.compose.AsyncImage
import io.github.yrmuq.utaru.mobile.R
import org.json.JSONObject
import kotlin.math.pow
import kotlin.math.roundToInt

@Immutable
data class SurfaceInk(
    val fg: Color,
    val muted: Color,
    val outline: Color,
)

@Immutable
data class UtaruThemeSpec(
    val id: String,
    val name: String,
    val mode: String, // "dark" or "light"
    val legacy: Boolean = false,
    val colors: Map<String, String> = emptyMap(),
    val backgroundImageUrl: String? = null,
    val backgroundMode: String = "stretch", // "stretch" or "tile"
)

@Immutable
data class UtaruPalette(
    val id: String,
    val isDark: Boolean,
    val background: Color,
    val header: Color,
    val sidebar: Color,
    val windows: Color,
    val status: Color,
    val menu: Color,
    val submenu: Color,
    val buttons: Color,
    val selected: Color,
    val lightText: Color,
    val darkText: Color,
    val lightMuted: Color,
    val darkMuted: Color,
    val accent: Color,
    val link: Color,
    val border: Color,
    val lightBorder: Color,
    val darkBorder: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val agentMessage: Color,
    val approval: Color,
    val vaultApproval: Color,
    val code: Color,
    val input: Color,
    val agentBordered: Boolean,
    val backgroundImageUrl: String? = null,
    val backgroundMode: String = "stretch",
    val isSilverBuiltIn: Boolean = false,
) {
    fun inkFor(surface: Color): SurfaceInk {
        val dark = IniThemeEngine.isDarkColor(surface)
        return SurfaceInk(
            fg = if (dark) lightText else darkText,
            muted = if (dark) lightMuted else darkMuted,
            outline = if (dark) lightBorder else darkBorder,
        )
    }

    // The web Light theme uses a different foreground from the mobile body text.
    fun activityColor(surface: Color = sidebar): Color =
        if (id.equals("light", true) && !IniThemeEngine.isDarkColor(surface)) Color(0xFF20283A)
        else inkFor(surface).fg

    val bgInk: SurfaceInk get() = inkFor(background)
    val headerInk: SurfaceInk get() = inkFor(header)
    val sidebarInk: SurfaceInk get() = inkFor(sidebar)
    val windowInk: SurfaceInk get() = inkFor(windows)
    val statusInk: SurfaceInk get() = inkFor(status)
    val menuInk: SurfaceInk get() = inkFor(menu)
    val submenuInk: SurfaceInk get() = inkFor(submenu)
    val buttonsInk: SurfaceInk get() = inkFor(buttons)
    val selectedInk: SurfaceInk get() = inkFor(selected)
    val agentInk: SurfaceInk get() = inkFor(agentMessage)
    val approvalInk: SurfaceInk get() = inkFor(approval)
    val vaultApprovalInk: SurfaceInk get() = inkFor(vaultApproval)
    val codeInk: SurfaceInk get() = inkFor(code)
    val inputInk: SurfaceInk get() = inkFor(input)
    val accentInk: SurfaceInk get() = inkFor(accent)
    val linkInk: SurfaceInk get() = inkFor(link)
    val successInk: SurfaceInk get() = inkFor(success)
    val warningInk: SurfaceInk get() = inkFor(warning)
    val errorInk: SurfaceInk get() = inkFor(error)

    val vaultBorder: Color get() = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)

    // Backwards-friendly aliases for cleaner call sites
    val surfaceRaised: Color get() = buttons
    val userBubble: Color get() = if (id.equals("dark", true)) buttons else accent
    val warningText: Color get() = if (isDark) warning else Color(0xFF914D0C)
    val assistantBubble: Color get() = agentMessage
    val codeBackground: Color get() = code
    val subtleText: Color get() = bgInk.muted
    val vaultBg: Color get() = vaultApproval
    val vaultAccent: Color get() = vaultBorder
    val warnBg: Color get() = approval
    val warnBorder: Color get() = warning
    val warnAccent: Color get() = warning
    val ok: Color get() = success
    val danger: Color get() = error
}

object IniThemeEngine {
    val hexRegex = Regex("^#[0-9a-fA-F]{6}$")

    val allColorKeys = listOf(
        "background", "header", "sidebar", "windows", "status",
        "menu", "submenu", "buttons", "selected",
        "light_text", "dark_text", "light_muted", "dark_muted",
        "accent", "link", "border", "light_border", "dark_border",
        "success", "warning", "error",
        "agent_message", "approval", "vault_approval", "code", "input",
    )

    val darkDefaults = linkedMapOf(
        "background" to "#19191b",
        "header" to "#222224",
        "sidebar" to "#232325",
        "windows" to "#28282b",
        "status" to "#202022",
        "menu" to "#2c2c2f",
        "submenu" to "#323235",
        "buttons" to "#353538",
        "selected" to "#444448",
        "light_text" to "#f0f0f1",
        "dark_text" to "#222224",
        "light_muted" to "#b3b3b8",
        "dark_muted" to "#57575c",
        "accent" to "#454957",
        "link" to "#a9c2ff",
        "border" to "#414145",
        "light_border" to "#dcdce0",
        "dark_border" to "#37373a",
        "success" to "#4ade80",
        "warning" to "#ff922b",
        "error" to "#ff9ca4",
        "agent_message" to "#232325",
        "approval" to "#2c2c2f",
        "vault_approval" to "#353539",
        "code" to "#131315",
        "input" to "#28282b",
    )

    val lightDefaults = linkedMapOf(
        "background" to "#e0e4e9",
        "header" to "#e7ebef",
        "sidebar" to "#f4f6f9",
        "windows" to "#edf0f4",
        "status" to "#f1f3f8",
        "menu" to "#f1f3f8",
        "submenu" to "#f1f3f8",
        "buttons" to "#dfe4eb",
        "selected" to "#dce5fc",
        "light_text" to "#e4e6ed",
        "dark_text" to "#17243a",
        "light_muted" to "#a2aab9",
        "dark_muted" to "#4c5d73",
        "accent" to "#ccdafa",
        "link" to "#2a54c9",
        "border" to "#c1c9d4",
        "light_border" to "#d6dce8",
        "dark_border" to "#283042",
        "success" to "#066648",
        "warning" to "#ff922b",
        "error" to "#ae263d",
        "agent_message" to "#f4f6f9",
        "approval" to "#f1f3f8",
        "vault_approval" to "#e8f4ff",
        "code" to "#edf2fb",
        "input" to "#edf0f4",
    )

    val silverDefaults = linkedMapOf(
        "background" to "#f0f1f4",
        "header" to "#e1e4e9",
        "sidebar" to "#e1e4e9",
        "windows" to "#e1e4e9",
        "status" to "#e1e4e9",
        "menu" to "#eff0f3",
        "submenu" to "#e1e4e9",
        "buttons" to "#eff0f3",
        "selected" to "#d6deed",
        "light_text" to "#e4e6ed",
        "dark_text" to "#20232a",
        "light_muted" to "#a2aab9",
        "dark_muted" to "#455160",
        "accent" to "#ccdaf1",
        "link" to "#305891",
        "border" to "#a7afba",
        "light_border" to "#d6dce8",
        "dark_border" to "#252b36",
        "success" to "#22c55e",
        "warning" to "#ff922b",
        "error" to "#a81e40",
        "agent_message" to "#fbfcfe",
        "approval" to "#fbfcfe",
        "vault_approval" to "#e6f1fc",
        "code" to "#e5e9f0",
        "input" to "#fafbfd",
    )

    fun parseHex(hex: String?, fallback: Color = Color(0xFF111319)): Color {
        if (hex == null || !hexRegex.matches(hex.trim())) return fallback
        val v = hex.trim().substring(1).toLongOrNull(16) ?: return fallback
        return Color(0xFF000000L or v)
    }

    fun toHex(color: Color): String {
        val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
        val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
        val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
        return "#%02x%02x%02x".format(r, g, b)
    }

    fun relativeLuminance(color: Color): Double {
        fun lin(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.04045) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin(color.red) + 0.7152 * lin(color.green) + 0.0722 * lin(color.blue)
    }

    fun isDarkColor(color: Color): Boolean = relativeLuminance(color) < 0.179

    fun isDarkHex(hex: String): Boolean? {
        if (!hexRegex.matches(hex.trim())) return null
        return isDarkColor(parseHex(hex))
    }

    fun parseIni(raw: String, id: String, name: String): UtaruThemeSpec {
        val colors = LinkedHashMap<String, String>()
        var mode = "dark"
        var bgImage: String? = null
        var bgMode = "stretch"
        var hasThemeLine = false
        var hasLegacyKey = false
        val legacyKeys = setOf("panel", "user_message", "text", "muted", "controls", "accent_old")

        for (line in raw.removePrefix("\uFEFF").lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith(";") || trimmed.startsWith("#")) continue
            val eq = trimmed.indexOf('=')
            if (eq <= 0) continue
            val k = trimmed.substring(0, eq).trim().lowercase()
            val v = trimmed.substring(eq + 1).trim()
            when (k) {
                "theme" -> {
                    hasThemeLine = true
                    mode = if (v.equals("White", ignoreCase = true) || v.equals("light", ignoreCase = true)) "light" else "dark"
                }
                "background_image" -> if (v.isNotBlank()) bgImage = v
                "background_mode" -> if (v.equals("tile", ignoreCase = true)) bgMode = "tile" else bgMode = "stretch"
                else -> {
                    if (k in legacyKeys) hasLegacyKey = true
                    if (hexRegex.matches(v)) colors[k] = v.lowercase()
                }
            }
        }
        val legacy = !hasThemeLine || !colors.containsKey("link") || hasLegacyKey
        return UtaruThemeSpec(
            id = id,
            name = name,
            mode = mode,
            legacy = legacy,
            colors = colors,
            backgroundImageUrl = bgImage,
            backgroundMode = bgMode,
        )
    }

    fun parseThemeJson(o: JSONObject, baseUrl: String? = null): UtaruThemeSpec {
        val id = o.optString("id")
        val name = o.optString("name", id)
        val toneRaw = o.optString("mode", o.optString("tone", "dark"))
        val mode = if (toneRaw.equals("light", true) || toneRaw.equals("white", true)) "light" else "dark"
        val legacy = o.optBoolean("legacy", false)
        val colors = LinkedHashMap<String, String>()
        val cObj = o.optJSONObject("colors")
        if (cObj != null) {
            for (k in cObj.keys()) {
                val v = cObj.optString(k)
                if (hexRegex.matches(v)) colors[k] = v.lowercase()
            }
        }
        val bgObj = o.optJSONObject("backgroundImage")
        val rawUrl = bgObj?.optString("url").orEmpty().takeIf { it.isNotBlank() }
        val resolvedBgUrl = when {
            rawUrl == null -> null
            rawUrl.startsWith("https://") || rawUrl.startsWith("data:") -> rawUrl
            rawUrl.startsWith("/theme-images/") && !baseUrl.isNullOrBlank() ->
                "${baseUrl.trimEnd('/')}/api/v1/assets/${rawUrl.trimStart('/')}"
            else -> null
        }
        val bgMode = bgObj?.optString("mode", "stretch")?.takeIf { it == "tile" } ?: "stretch"
        return UtaruThemeSpec(
            id = id,
            name = name,
            mode = mode,
            legacy = legacy,
            colors = colors,
            backgroundImageUrl = resolvedBgUrl,
            backgroundMode = bgMode,
        )
    }

    fun resolvePalette(
        themePreference: String,
        systemDark: Boolean,
        customThemes: List<UtaruThemeSpec> = emptyList(),
        builtInOverrides: List<UtaruThemeSpec> = emptyList(),
    ): UtaruPalette {
        val selected = when {
            themePreference == "auto" || themePreference.isBlank() -> if (systemDark) "dark" else "light"
            else -> themePreference
        }

        val customTheme = customThemes.firstOrNull { it.id == selected && !it.legacy }
        val spec = customTheme ?: builtInOverrides.firstOrNull { it.id.equals(selected, ignoreCase = true) }

        val isSilver = selected.equals("silver", ignoreCase = true)
        val isDark = when {
            selected.equals("dark", ignoreCase = true) -> true
            selected.equals("light", ignoreCase = true) || isSilver -> false
            spec != null -> spec.mode != "light"
            else -> systemDark
        }

        val base = when {
            isSilver -> silverDefaults
            isDark -> darkDefaults
            else -> lightDefaults
        }
        // Keep the mobile defaults on older servers while retaining configured wallpapers.
        val mobileDefaults = selected.equals("light", true) || selected.equals("dark", true)
        val custom = if (mobileDefaults && customTheme == null) emptyMap() else spec?.colors.orEmpty()

        fun hex(key: String, fallbackKey: String? = null): String {
            custom[key]?.takeIf { hexRegex.matches(it) }?.let { return it }
            if (fallbackKey != null) {
                custom[fallbackKey]?.takeIf { hexRegex.matches(it) }?.let { return it }
            }
            return base[key] ?: darkDefaults[key] ?: "#111319"
        }

        // Exact fallback rules from theme specification
        val backgroundHex = hex("background")
        val inputHex = hex("input")
        val buttonsHex = hex("buttons")
        val menuHex = hex("menu", "buttons")
        val submenuHex = hex("submenu", "input")
        val agentHex = hex("agent_message", "background")

        return UtaruPalette(
            id = selected,
            isDark = isDark,
            background = parseHex(backgroundHex),
            header = parseHex(hex("header")),
            sidebar = parseHex(hex("sidebar")),
            windows = parseHex(hex("windows")),
            status = parseHex(hex("status")),
            menu = parseHex(menuHex),
            submenu = parseHex(submenuHex),
            buttons = parseHex(buttonsHex),
            selected = parseHex(hex("selected")),
            lightText = parseHex(hex("light_text")),
            darkText = parseHex(hex("dark_text")),
            lightMuted = parseHex(hex("light_muted")),
            darkMuted = parseHex(hex("dark_muted")),
            accent = parseHex(hex("accent")),
            link = parseHex(hex("link")),
            border = parseHex(hex("border")),
            lightBorder = parseHex(hex("light_border")),
            darkBorder = parseHex(hex("dark_border")),
            success = parseHex(hex("success")),
            warning = Color(0xFFFF922B),
            error = parseHex(hex("error")),
            agentMessage = parseHex(agentHex),
            approval = parseHex(hex("approval")),
            vaultApproval = parseHex(hex("vault_approval")),
            code = parseHex(hex("code")),
            input = parseHex(inputHex),
            agentBordered = !backgroundHex.equals(agentHex, ignoreCase = true),
            backgroundImageUrl = spec?.backgroundImageUrl,
            backgroundMode = spec?.backgroundMode ?: "stretch",
            isSilverBuiltIn = isSilver && spec?.backgroundImageUrl == null,
        )
    }

    fun fromDynamicColorScheme(scheme: ColorScheme, isDark: Boolean): UtaruPalette = UtaruPalette(
        id = if (isDark) "material-dark" else "material-light",
        isDark = isDark,
        background = scheme.background,
        header = scheme.surfaceContainer,
        sidebar = scheme.surfaceContainerLow,
        windows = scheme.surfaceContainer,
        status = scheme.surfaceContainerHigh,
        menu = scheme.surfaceContainerHigh,
        submenu = scheme.surfaceContainerHighest,
        buttons = scheme.secondaryContainer,
        selected = scheme.primaryContainer,
        lightText = if (isDark) scheme.onSurface else Color(0xFFE6E8F0),
        darkText = if (!isDark) scheme.onSurface else Color(0xFF1A1C22),
        lightMuted = if (isDark) scheme.onSurfaceVariant else Color(0xFFA8B0C0),
        darkMuted = if (!isDark) scheme.onSurfaceVariant else Color(0xFF495162),
        accent = scheme.primaryContainer,
        link = scheme.primary,
        border = scheme.outlineVariant,
        lightBorder = Color(0xFFD0D5E2),
        darkBorder = Color(0xFF323846),
        success = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
        warning = Color(0xFFFF922B),
        error = scheme.error,
        agentMessage = scheme.surfaceContainerLow,
        approval = scheme.surfaceContainerHigh,
        vaultApproval = scheme.tertiaryContainer,
        code = if (isDark) scheme.surfaceContainerLowest else scheme.surfaceContainerHigh,
        input = scheme.surfaceContainerHigh,
        agentBordered = true,
        backgroundImageUrl = null,
        backgroundMode = "stretch",
        isSilverBuiltIn = false,
    )

    fun toIni(p: UtaruPalette): String {
        val entries = linkedMapOf(
            "background" to p.background,
            "header" to p.header,
            "sidebar" to p.sidebar,
            "windows" to p.windows,
            "status" to p.status,
            "menu" to p.menu,
            "submenu" to p.submenu,
            "buttons" to p.buttons,
            "selected" to p.selected,
            "light_text" to p.lightText,
            "dark_text" to p.darkText,
            "light_muted" to p.lightMuted,
            "dark_muted" to p.darkMuted,
            "accent" to p.accent,
            "link" to p.link,
            "border" to p.border,
            "light_border" to p.lightBorder,
            "dark_border" to p.darkBorder,
            "success" to p.success,
            "warning" to p.warning,
            "error" to p.error,
            "agent_message" to p.agentMessage,
            "approval" to p.approval,
            "vault_approval" to p.vaultApproval,
            "code" to p.code,
            "input" to p.input,
        )
        return buildString {
            appendLine("theme = ${if (p.isDark) "Black" else "White"}")
            entries.forEach { (key, color) ->
                appendLine("$key = ${toHex(color)}")
            }
        }
    }

    fun exportMaterialYouIni(context: Context, dark: Boolean): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return toIni(fromDynamicColorScheme(scheme, isDark = dark))
    }

    fun toColorScheme(p: UtaruPalette): ColorScheme = if (p.isDark) {
        darkColorScheme(
            primary = p.link,
            onPrimary = p.inkFor(p.link).fg,
            primaryContainer = p.accent,
            onPrimaryContainer = p.accentInk.fg,
            secondary = p.buttons,
            onSecondary = p.buttonsInk.fg,
            secondaryContainer = p.selected,
            onSecondaryContainer = p.selectedInk.fg,
            background = p.background,
            onBackground = p.bgInk.fg,
            surface = p.windows,
            onSurface = p.windowInk.fg,
            surfaceVariant = p.buttons,
            onSurfaceVariant = p.windowInk.muted,
            outline = p.border,
            outlineVariant = p.border.copy(alpha = 0.6f),
            error = p.error,
            onError = p.errorInk.fg,
        )
    } else {
        lightColorScheme(
            primary = p.link,
            onPrimary = p.inkFor(p.link).fg,
            primaryContainer = p.accent,
            onPrimaryContainer = p.accentInk.fg,
            secondary = p.buttons,
            onSecondary = p.buttonsInk.fg,
            secondaryContainer = p.selected,
            onSecondaryContainer = p.selectedInk.fg,
            background = p.background,
            onBackground = p.bgInk.fg,
            surface = p.windows,
            onSurface = p.windowInk.fg,
            surfaceVariant = p.buttons,
            onSurfaceVariant = p.windowInk.muted,
            outline = p.border,
            outlineVariant = p.border.copy(alpha = 0.6f),
            error = p.error,
            onError = p.errorInk.fg,
        )
    }
}

object UtaruFonts {
    val JetBrainsMono = FontFamily(
        Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
        Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
        Font(R.font.jetbrains_mono_semibold, FontWeight.Bold),
    )

    val FiraCode = FontFamily(
        Font(R.font.fira_code_regular, FontWeight.Normal),
        Font(R.font.fira_code_regular, FontWeight.SemiBold),
        Font(R.font.fira_code_regular, FontWeight.Bold),
    )

    fun resolveChatFont(fontName: String): FontFamily = when {
        fontName.equals("Fira Code", ignoreCase = true) -> FiraCode
        fontName.equals("System", ignoreCase = true) -> FontFamily.Default
        fontName.equals("Monospace", ignoreCase = true) -> FontFamily.Monospace
        else -> JetBrainsMono
    }
}

@Immutable
data class UtaruChatTypography(
    val fontFamily: FontFamily = UtaruFonts.JetBrainsMono,
    val fontSizeSp: Int = 15,
    val codeSizeSp: Int = 13,
    val metaSizeSp: Int = 13,
) {
    val body: TextStyle
        get() = TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * 1.52f).sp,
        )

    val workTitle: TextStyle
        get() = TextStyle(
            fontFamily = fontFamily,
            fontSize = (fontSizeSp - 1).coerceAtLeast(11).sp,
            lineHeight = ((fontSizeSp - 1).coerceAtLeast(11) * 1.4f).sp,
        )

    val workCode: TextStyle
        get() = TextStyle(
            fontFamily = fontFamily,
            fontSize = codeSizeSp.sp,
            lineHeight = (codeSizeSp * 1.45f).sp,
        )

    val meta: TextStyle
        get() = TextStyle(
            fontFamily = fontFamily,
            fontSize = metaSizeSp.sp,
            lineHeight = (metaSizeSp * 1.3f).sp,
        )
}

val LocalUtaruColors = staticCompositionLocalOf {
    IniThemeEngine.resolvePalette("dark", systemDark = true)
}

val LocalUtaruChatTypography = staticCompositionLocalOf {
    UtaruChatTypography()
}

private fun buildUiTypography(m: DevMetrics) = Typography(
    titleLarge = TextStyle(fontSize = m.uiTitleLarge.sp, fontWeight = FontWeight.SemiBold, lineHeight = (m.uiTitleLarge * 1.3f).sp),
    titleMedium = TextStyle(fontSize = m.uiTitleMedium.sp, fontWeight = FontWeight.SemiBold, lineHeight = (m.uiTitleMedium * 1.32f).sp),
    titleSmall = TextStyle(fontSize = m.uiTitleSmall.sp, fontWeight = FontWeight.SemiBold, lineHeight = (m.uiTitleSmall * 1.32f).sp),
    bodyLarge = TextStyle(fontSize = m.uiBodyLarge.sp, lineHeight = (m.uiBodyLarge * 1.4f).sp),
    bodyMedium = TextStyle(fontSize = m.uiBodyMedium.sp, lineHeight = (m.uiBodyMedium * 1.38f).sp),
    bodySmall = TextStyle(fontSize = m.uiBodySmall.sp, lineHeight = (m.uiBodySmall * 1.35f).sp),
    labelLarge = TextStyle(fontSize = m.uiBodySmall.sp, fontWeight = FontWeight.SemiBold, lineHeight = (m.uiBodySmall * 1.32f).sp),
    labelMedium = TextStyle(fontSize = (m.uiLabelText + 1).sp, fontWeight = FontWeight.Medium, lineHeight = ((m.uiLabelText + 1) * 1.3f).sp),
    labelSmall = TextStyle(fontSize = m.uiLabelText.sp, fontWeight = FontWeight.Medium, lineHeight = (m.uiLabelText * 1.3f).sp),
)

val UtaruMonoStyle = TextStyle(
    fontFamily = UtaruFonts.JetBrainsMono,
    fontSize = 13.sp,
    lineHeight = 18.sp,
)

@Composable
fun UtaruTheme(
    themePreference: String,
    customThemes: List<UtaruThemeSpec> = emptyList(),
    builtInThemes: List<UtaruThemeSpec> = emptyList(),
    syncDeviceTheme: Boolean = false,
    lightThemePreference: String = "light",
    darkThemePreference: String = "dark",
    materialYou: Boolean = false,
    chatFont: String = "System",
    chatFontSizeSp: Int = 15,
    devMetrics: DevMetrics = DevMetrics.Defaults,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val followDevice = syncDeviceTheme || themePreference.equals("auto", ignoreCase = true)
    val effectiveTheme = if (followDevice) {
        if (systemDark) darkThemePreference.ifBlank { "dark" } else lightThemePreference.ifBlank { "light" }
    } else {
        themePreference
    }
    val basePalette = IniThemeEngine.resolvePalette(effectiveTheme, systemDark, customThemes, builtInThemes)
    val isDarkResolved = if (followDevice) systemDark else basePalette.isDark
    val useDynamic = materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicScheme = if (useDynamic) {
        if (isDarkResolved) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null
    val palette = if (dynamicScheme != null) {
        IniThemeEngine.fromDynamicColorScheme(dynamicScheme, isDarkResolved)
    } else {
        basePalette
    }
    val scheme = dynamicScheme ?: IniThemeEngine.toColorScheme(palette)
    val effectiveBodySp = if (devMetrics.isModified("chatBodyText")) devMetrics.chatBodyText else chatFontSizeSp
    val chatTypo = UtaruChatTypography(
        fontFamily = UtaruFonts.resolveChatFont(chatFont),
        fontSizeSp = effectiveBodySp.coerceIn(10, 26),
        codeSizeSp = devMetrics.chatCodeText.coerceIn(9, 22),
        metaSizeSp = devMetrics.chatMetaText.coerceIn(9, 20),
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !IniThemeEngine.isDarkColor(palette.header)
                controller.isAppearanceLightNavigationBars = !IniThemeEngine.isDarkColor(palette.background)
            }
        }
    }

    CompositionLocalProvider(
        LocalUtaruColors provides palette,
        LocalUtaruMetrics provides devMetrics,
        LocalUtaruChatTypography provides chatTypo,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = buildUiTypography(devMetrics),
            content = content,
        )
    }
}

/**
 * Paints the workspace/chat backdrop with the active theme's background color and optional
 * background image (built-in Silver gradient or server custom theme image in stretch/tile mode).
 */
@Composable
fun UtaruBackgroundBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val p = LocalUtaruColors.current
    Box(modifier = modifier.background(p.background)) {
        when {
            p.isSilverBuiltIn -> {
                if (p.backgroundMode == "tile") {
                    val bitmap = ImageBitmap.imageResource(R.drawable.bg_silver)
                    val brush = ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
                    Box(modifier = Modifier.fillMaxSize().background(brush))
                } else {
                    Image(
                        painter = painterResource(R.drawable.bg_silver),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            !p.backgroundImageUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = p.backgroundImageUrl,
                    contentDescription = null,
                    contentScale = if (p.backgroundMode == "tile") ContentScale.Crop else ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        content()
    }
}
