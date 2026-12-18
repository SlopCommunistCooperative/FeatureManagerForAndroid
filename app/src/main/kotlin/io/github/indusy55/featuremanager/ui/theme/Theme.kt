package io.github.indusy55.featuremanager.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.indusy55.featuremanager.data.AppearanceSettings
import io.github.indusy55.featuremanager.data.ThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.defaultTextStyles

/**
 * Calmer Miuix scale: page titles stay under 26sp, card titles 16sp, body 14-15sp,
 * and captions never drop below 12sp. Line heights are explicit to keep rows airy.
 */
private val AppTextStyles = defaultTextStyles(
    main = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    paragraph = TextStyle(fontSize = 15.sp, lineHeight = 23.sp),
    body1 = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    body2 = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    button = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    footnote1 = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    footnote2 = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    headline1 = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    headline2 = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    subtitle = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    title1 = TextStyle(fontSize = 26.sp, lineHeight = 34.sp),
    title2 = TextStyle(fontSize = 22.sp, lineHeight = 30.sp),
    title3 = TextStyle(fontSize = 18.sp, lineHeight = 25.sp, fontWeight = FontWeight.Medium),
    title4 = TextStyle(fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun FeatureManagerTheme(
    settings: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorSchemeMode = when {
        settings.dynamicColor && dynamicColorAvailable -> when (settings.themeMode) {
            ThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
            ThemeMode.LIGHT -> ColorSchemeMode.MonetLight
            ThemeMode.DARK -> ColorSchemeMode.MonetDark
        }

        else -> when (settings.themeMode) {
            ThemeMode.SYSTEM -> ColorSchemeMode.System
            ThemeMode.LIGHT -> ColorSchemeMode.Light
            ThemeMode.DARK -> ColorSchemeMode.Dark
        }
    }
    val controller = remember(colorSchemeMode, darkTheme) {
        ThemeController(
            colorSchemeMode = colorSchemeMode,
            isDark = darkTheme
        )
    }

    // Always use the colors overload: mixing MiuixTheme(controller) and MiuixTheme(colors)
    // swaps call sites and disposes the whole navigation tree when theme mode changes.
    val resolvedColors = controller.currentColors()
    val colors = if (darkTheme && settings.pureBlackDark) {
        resolvedColors.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color(0xFF121212),
            surfaceContainer = Color(0xFF111111),
            surfaceContainerHigh = Color(0xFF1A1A1A),
            surfaceContainerHighest = Color(0xFF222222),
            dividerLine = Color(0xFF262626),
            outline = Color(0xFF333333)
        )
    } else {
        resolvedColors
    }
    MiuixTheme(colors = colors, textStyles = AppTextStyles, content = content)
}
