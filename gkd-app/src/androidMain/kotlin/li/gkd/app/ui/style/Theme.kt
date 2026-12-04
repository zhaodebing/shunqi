package li.gkd.app.ui.style

import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowInsetsControllerCompat
import li.gkd.app.app
import li.gkd.app.ui.share.LocalDarkTheme
import li.gkd.app.ui.share.LocalIsTalkbackEnabled
import li.gkd.app.ui.theme.GkTheme
import li.gkd.app.ui.theme.rememberAppearance

// 瞬启配色：绿 / 白 / 灰。不用动态取色，品牌色永远是这个绿。
private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF16804A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE7F4EC),
        onPrimaryContainer = Color(0xFF0A3D23),
        secondary = Color(0xFF3E7D5C),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEAF2ED),
        onSecondaryContainer = Color(0xFF12331F),
        tertiary = Color(0xFF3E7D5C),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFEAF2ED),
        onTertiaryContainer = Color(0xFF12331F),
        background = Color(0xFFF5F7F5),
        onBackground = Color(0xFF16211B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF16211B),
        surfaceVariant = Color(0xFFEDF1EE),
        onSurfaceVariant = Color(0xFF4C5B52),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFFFFFFF),
        surfaceContainerHighest = Color(0xFFF0F3F1),
        outline = Color(0xFFC7D2CB),
        outlineVariant = Color(0xFFE4EAE6),
        error = Color(0xFFC0452F),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFBEAE7),
        onErrorContainer = Color(0xFF5C1A10),
        inverseSurface = Color(0xFF22302A),
        inverseOnSurface = Color(0xFFF3F6F4),
        scrim = Color(0xFF000000),
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFF4CC585),
        onPrimary = Color(0xFF05230F),
        primaryContainer = Color(0xFF17331F),
        onPrimaryContainer = Color(0xFFBCEBD1),
        secondary = Color(0xFF7FC8A2),
        onSecondary = Color(0xFF06210F),
        background = Color(0xFF0E1210),
        onBackground = Color(0xFFE7EDE8),
        surface = Color(0xFF161B18),
        onSurface = Color(0xFFE7EDE8),
        surfaceVariant = Color(0xFF1E2521),
        onSurfaceVariant = Color(0xFFB2C2B8),
        surfaceContainerLowest = Color(0xFF0E1210),
        surfaceContainerLow = Color(0xFF161B18),
        surfaceContainer = Color(0xFF161B18),
        surfaceContainerHigh = Color(0xFF1E2521),
        surfaceContainerHighest = Color(0xFF232B26),
        outline = Color(0xFF3A463F),
        outlineVariant = Color(0xFF2A332D),
        error = Color(0xFFE58573),
        onError = Color(0xFF3A0F07),
        errorContainer = Color(0xFF3A1510),
        onErrorContainer = Color(0xFFF8D7D1),
        inverseSurface = Color(0xFFE7EDE8),
        inverseOnSurface = Color(0xFF16211B),
    )

@Composable
fun AppTheme(
    invertedTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val appearance by rememberAppearance()
    val darkTheme = appearance.isDark(isSystemInDarkTheme(), invertedTheme)
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val activity = LocalActivity.current
    if (activity != null) {
        LaunchedEffect(darkTheme) {
            WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
            }
        }
        val bg = colorScheme.background.toArgb()
        LaunchedEffect(darkTheme, bg) {
            activity.window.decorView.setBackgroundColor(bg)
        }
    }

    var isTalkbackEnabled by remember { mutableStateOf(app.a11yManager.isTouchExplorationEnabled) }
    DisposableEffect(null) {
        val listener =
            AccessibilityManager.TouchExplorationStateChangeListener {
                isTalkbackEnabled = it
            }
        app.a11yManager.addTouchExplorationStateChangeListener(listener)
        onDispose { app.a11yManager.removeTouchExplorationStateChangeListener(listener) }
    }
    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalIsTalkbackEnabled provides isTalkbackEnabled,
    ) {
        GkTheme(colorScheme = colorScheme, content = content)
    }
}
