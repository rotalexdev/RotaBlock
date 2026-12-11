package dev.rotalex.rotablock.shared

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RotaBlockTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(colorScheme = RotaBlockColorScheme, content = content)
}

internal object RotaBlockColors {
    val outlineSurface = Color(0xFFEEF4F4)
    val codeSurface = Color(0xFFFCFEFE)
    val hairline = Color(0xFFDCE5E5)
    val actionInk = Color(0xFF3D4A49)
    val mutedInk = Color(0xFF687473)
    val strongInk = Color(0xFF1B2423)
    val selectionTint = Color(0xFFD6EDEF)
}

private val RotaBlockColorScheme = lightColorScheme(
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
