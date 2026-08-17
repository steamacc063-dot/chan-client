package social.frontpage.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Frontpage design tokens, ported from the web app's globals.css.
// The chrome is black and silent; color comes from the communities.
// Themed surfaces read from ThemeManager.palette (a Compose State), so a theme
// change recomposes every reader automatically.
object FP {
    val Bg get() = ThemeManager.palette.bg
    val Panel get() = ThemeManager.palette.panel
    val Panel2 get() = ThemeManager.palette.panel2
    val Text get() = ThemeManager.palette.text
    val Muted get() = ThemeManager.palette.muted
    val Meta get() = ThemeManager.palette.meta
    val Border get() = ThemeManager.palette.border
    // Accent (links/primary) + vote colors follow the theme — presets like
    // Terminal or Y2K recolor them — defaulting to brand blue + sacred votes.
    val Blue get() = ThemeManager.palette.accent
    val Upvote get() = ThemeManager.palette.upvote
    val Downvote get() = ThemeManager.palette.downvote

    // 4chan greentext + quotelink.
    val Greentext = Color(0xFF789922)

    // Alien Blue-style comment depth bars, cycling by nesting level.
    private val depths = listOf(
        Color(0xFF0D8EFF), Color(0xFF2FBF71), Color(0xFFFFB02E),
        Color(0xFFFF5C3D), Color(0xFFB17AFF), Color(0xFF23C3C4),
    )

    fun depth(level: Int): Color = depths[level % depths.size]

    // Shape & rhythm tokens (2026 redesign).
    val RadiusCard = 18.dp
    val RadiusThumb = 12.dp

    /** Community accent with a safe fallback to the one honest blue. */
    fun accent(hex: String): Color {
        if (hex.isBlank()) return Blue
        return try {
            Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
        } catch (_: IllegalArgumentException) {
            Blue
        }
    }
}

@Composable
fun FrontpageTheme(content: @Composable () -> Unit) {
    val base = if (ThemeManager.isLight) lightColorScheme() else darkColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = FP.Blue,
            onPrimary = FP.Bg,
            background = FP.Bg,
            onBackground = FP.Text,
            surface = FP.Bg,
            onSurface = FP.Text,
            surfaceVariant = FP.Panel,
            onSurfaceVariant = FP.Muted,
            surfaceContainer = FP.Panel,
            surfaceContainerHigh = FP.Panel2,
            secondaryContainer = FP.Panel2,
            onSecondaryContainer = FP.Text,
            outline = FP.Border,
            error = FP.Upvote,
        ),
        content = content,
    )
}
