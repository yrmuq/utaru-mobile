package io.github.yrmuq.utaru.mobile.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class UtaruExtraColors(
    val sidebar: Color,
    val surfaceRaised: Color,
    val userBubble: Color,
    val assistantBubble: Color,
    val codeBackground: Color,
    val border: Color,
    val subtleText: Color,
    val vaultBg: Color,
    val vaultBorder: Color,
    val vaultAccent: Color,
    val warnBg: Color,
    val warnBorder: Color,
    val warnAccent: Color,
    val ok: Color,
    val danger: Color,
    val isDark: Boolean,
)

private val DarkPalette = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF0B162C),
    primaryContainer = Color(0xFF303E69),
    onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Color(0xFF9FB2D9),
    onSecondary = Color(0xFF10192A),
    secondaryContainer = Color(0xFF232836),
    onSecondaryContainer = Color(0xFFE0E6F2),
    background = Color(0xFF111319),
    onBackground = Color(0xFFE8ECF4),
    surface = Color(0xFF17191F),
    onSurface = Color(0xFFE8ECF4),
    surfaceVariant = Color(0xFF1F232C),
    onSurfaceVariant = Color(0xFF9AA3B5),
    outline = Color(0xFF2E3442),
    outlineVariant = Color(0xFF242936),
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF2C0909),
)

private val DarkExtra = UtaruExtraColors(
    sidebar = Color(0xFF13151B),
    surfaceRaised = Color(0xFF1D2028),
    userBubble = Color(0xFF27345A),
    assistantBubble = Color(0xFF191C24),
    codeBackground = Color(0xFF0D0F14),
    border = Color(0xFF2B3140),
    subtleText = Color(0xFF8F99AD),
    vaultBg = Color(0xFF13223D),
    vaultBorder = Color(0xFF2E5496),
    vaultAccent = Color(0xFF7BB1FF),
    warnBg = Color(0xFF2D2312),
    warnBorder = Color(0xFF8A621C),
    warnAccent = Color(0xFFF6C25A),
    ok = Color(0xFF53C98C),
    danger = Color(0xFFFF7A7A),
    isDark = true,
)

private val LightPalette = lightColorScheme(
    primary = Color(0xFF2F5AC7),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFE0FC),
    onPrimaryContainer = Color(0xFF0E2356),
    secondary = Color(0xFF4F5E7B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6ECF7),
    onSecondaryContainer = Color(0xFF1C2740),
    background = Color(0xFFFAFBFF),
    onBackground = Color(0xFF141824),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141824),
    surfaceVariant = Color(0xFFEDF1F9),
    onSurfaceVariant = Color(0xFF535E73),
    outline = Color(0xFFCDD5E5),
    outlineVariant = Color(0xFFE1E6F0),
    error = Color(0xFFC93737),
    onError = Color(0xFFFFFFFF),
)

private val LightExtra = UtaruExtraColors(
    sidebar = Color(0xFFF2F5FB),
    surfaceRaised = Color(0xFFFFFFFF),
    userBubble = Color(0xFFCFE0FC),
    assistantBubble = Color(0xFFF2F5FA),
    codeBackground = Color(0xFFEAEFF8),
    border = Color(0xFFD5DCEA),
    subtleText = Color(0xFF5B667D),
    vaultBg = Color(0xFFEBF2FF),
    vaultBorder = Color(0xFF6B9BFF),
    vaultAccent = Color(0xFF1F54C9),
    warnBg = Color(0xFFFFF6E3),
    warnBorder = Color(0xFFE0B152),
    warnAccent = Color(0xFF9A6600),
    ok = Color(0xFF1B8A55),
    danger = Color(0xFFC93737),
    isDark = false,
)

private val SilverPalette = lightColorScheme(
    primary = Color(0xFF2E54A3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCDAF1),
    onPrimaryContainer = Color(0xFF132445),
    secondary = Color(0xFF4C576B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8DEE8),
    onSecondaryContainer = Color(0xFF1A2230),
    background = Color(0xFFE1E4E9),
    onBackground = Color(0xFF171B24),
    surface = Color(0xFFECEFF3),
    onSurface = Color(0xFF171B24),
    surfaceVariant = Color(0xFFD8DCE3),
    onSurfaceVariant = Color(0xFF495264),
    outline = Color(0xFFB5BCC9),
    outlineVariant = Color(0xFFCBD1DC),
    error = Color(0xFFB83232),
    onError = Color(0xFFFFFFFF),
)

private val SilverExtra = UtaruExtraColors(
    sidebar = Color(0xFFD6DAE1),
    surfaceRaised = Color(0xFFF1F3F6),
    userBubble = Color(0xFFCCDAF1),
    assistantBubble = Color(0xFFE9ECEF),
    codeBackground = Color(0xFFDADFE6),
    border = Color(0xFFBCC3CF),
    subtleText = Color(0xFF4E5768),
    vaultBg = Color(0xFFDCE7FA),
    vaultBorder = Color(0xFF5D89DA),
    vaultAccent = Color(0xFF1F4EA8),
    warnBg = Color(0xFFF3E9D3),
    warnBorder = Color(0xFFC99D44),
    warnAccent = Color(0xFF8A5C00),
    ok = Color(0xFF1E7E4D),
    danger = Color(0xFFB83232),
    isDark = false,
)

val LocalUtaruColors = staticCompositionLocalOf { DarkExtra }

private val UtaruTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp),
)

val UtaruMonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.5.sp,
    lineHeight = 18.sp,
)

@Composable
fun UtaruTheme(
    themePreference: String,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val pair: Pair<ColorScheme, UtaruExtraColors> = when (themePreference) {
        "dark" -> DarkPalette to DarkExtra
        "light" -> LightPalette to LightExtra
        "silver" -> SilverPalette to SilverExtra
        else -> if (systemDark) DarkPalette to DarkExtra else LightPalette to LightExtra
    }
    CompositionLocalProvider(LocalUtaruColors provides pair.second) {
        MaterialTheme(
            colorScheme = pair.first,
            typography = UtaruTypography,
            content = content,
        )
    }
}
