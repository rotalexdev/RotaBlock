package dev.rotalex.rotablock.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RotaBlockTheme(themeMode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val dark = resolveDark(themeMode, isSystemInDarkTheme())
    MaterialExpressiveTheme(
        colorScheme = if (dark) RotaBlockDarkColorScheme else RotaBlockLightColorScheme,
        content = {
            Box(
                modifier = Modifier.semantics(mergeDescendants = false) {
                    contentDescription = "theme-" + themeMode.name.lowercase()
                },
            ) {
                content()
            }
        },
    )
}

internal object RotaBlockColors {
    val outlineSurface: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceContainer
    val codeSurface: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val hairline: Color
        @Composable get() = MaterialTheme.colorScheme.outlineVariant
    val actionInk: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val mutedInk: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val strongInk: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
    val selectionTint: Color
        @Composable get() = MaterialTheme.colorScheme.secondaryContainer
}

private val RotaBlockLightColorScheme = lightColorScheme(
    primary = Color(0xFF006A70),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9CF1F7),
    onPrimaryContainer = Color(0xFF002022),
    secondary = Color(0xFF4A6365),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8EA),
    onSecondaryContainer = Color(0xFF051F21),
    tertiary = Color(0xFF4F6079),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF6FAFA),
    onBackground = Color(0xFF161D1E),
    surface = Color(0xFFFBFDFD),
    onSurface = Color(0xFF161D1E),
    surfaceVariant = Color(0xFFE3EBEB),
    onSurfaceVariant = Color(0xFF46504F),
    outline = Color(0xFF6F7978),
    outlineVariant = Color(0xFFD2DEDE),
    error = Color(0xFFBA1A1A),
)

private val RotaBlockDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7ED3D9),
    onPrimary = Color(0xFF00363A),
    primaryContainer = Color(0xFF005458),
    onPrimaryContainer = Color(0xFF9CF1F7),
    secondary = Color(0xFFB4CCCE),
    onSecondary = Color(0xFF1F3335),
    secondaryContainer = Color(0xFF35494B),
    onSecondaryContainer = Color(0xFFD0E8EA),
    tertiary = Color(0xFFBAC8DD),
    onTertiary = Color(0xFF243144),
    tertiaryContainer = Color(0xFF3B485C),
    onTertiaryContainer = Color(0xFFD6E3F7),
    background = Color(0xFF0F1515),
    onBackground = Color(0xFFDFE8E8),
    surface = Color(0xFF111817),
    onSurface = Color(0xFFDFE8E8),
    surfaceVariant = Color(0xFF2A3737),
    onSurfaceVariant = Color(0xFFC0CDCC),
    outline = Color(0xFF8A9A98),
    outlineVariant = Color(0xFF3E4D4C),
    error = Color(0xFFFFB4AB),
)
