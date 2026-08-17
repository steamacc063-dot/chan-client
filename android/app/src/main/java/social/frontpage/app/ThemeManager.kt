package social.frontpage.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Themed colors. accent/upvote/downvote are themed too so the web presets
 * translate faithfully; they default to the brand blue + sacred votes. */
data class Palette(
    val bg: Color,
    val panel: Color,
    val panel2: Color,
    val text: Color,
    val muted: Color,
    val meta: Color,
    val border: Color,
    val accent: Color = Color(0xFF0D8EFF),
    val upvote: Color = Color(0xFFFF5C3D),
    val downvote: Color = Color(0xFF7C8CFF),
) {
    companion object {
        val Dark = Palette(
            bg = Color(0xFF000000), panel = Color(0xFF16181D), panel2 = Color(0xFF20232A),
            text = Color(0xFFF4F5F7), muted = Color(0xFF9AA3AE), meta = Color(0xFF707781),
            border = Color(0xFF2A2D35),
        )
        val Light = Palette(
            bg = Color(0xFFF2F3F6), panel = Color(0xFFFFFFFF), panel2 = Color(0xFFE8EAEE),
            text = Color(0xFF16181C), muted = Color(0xFF5B6470), meta = Color(0xFF8B93A0),
            border = Color(0xFFD9DCE2),
        )

        /** Preset from hex strings; votes default to the sacred colors. */
        fun hex(
            bg: String, panel: String, panel2: String, text: String, muted: String,
            meta: String, border: String, accent: String,
            upvote: String = "FF5C3D", downvote: String = "7C8CFF",
        ): Palette {
            fun c(h: String) = Color(android.graphics.Color.parseColor("#$h"))
            return Palette(c(bg), c(panel), c(panel2), c(text), c(muted), c(meta), c(border), c(accent), c(upvote), c(downvote))
        }
    }
}

/** A pickable theme; `bg` is the web-compatible themeBg string synced via API. */
data class ThemeOption(val bg: String, val title: String, val swatch: Color)

object ThemeCatalog {
    // Every web preset (src/app/themes.css), ported color-for-color. Pair =
    // (palette, wantsLight).
    private val presets: Map<String, Pair<Palette, Boolean>> = mapOf(
        "flat" to (Palette.hex("eceff1", "ffffff", "e4e7ea", "1a1d21", "5b6470", "8b93a0", "d4d8dd", "1565c0") to true),
        "minimal" to (Palette.hex("fafafa", "fafafa", "f0f0f0", "111111", "8a8a8a", "aaaaaa", "e4e4e4", "111111", "111111", "aaaaaa") to true),
        "aero" to (Palette.hex("bfe3f5", "eaf5fc", "f4fafd", "11324a", "3f6a86", "6f93a8", "cfe6f2", "0288d1") to true),
        "y2k" to (Palette.hex("ffdff7", "fff2fc", "ffe3fb", "3a0a4a", "9c3aa0", "c06fc0", "ff8fe0", "d6009c", "ff3db0", "00c2ff") to true),
        "xp" to (Palette.hex("dfeaf7", "ffffff", "ece9d8", "0a1f44", "3a5a8a", "7a90b0", "acc3e0", "003399", "f08020", "2a6fdb") to true),
        "terminal" to (Palette.hex("000700", "020a02", "041404", "2bff7a", "1aa84e", "0e6e34", "0e6e34", "6cff9c", "2bff7a", "1aa84e") to false),
        "brutalist" to (Palette.hex("ffffff", "ffffff", "f2f2f2", "000000", "333333", "555555", "000000", "0000ee", "ff0000", "0000ee") to true),
        "chan" to (Palette.hex("eef2ff", "d6daf0", "c9cde8", "000000", "34345c", "707a9e", "b7c5d9", "34345c", "789922", "dd0000") to true),
        "burichan" to (Palette.hex("eef2ff", "d6daf0", "c9cde8", "000000", "34345c", "707a9e", "b7c5d9", "34345c", "789922", "dd0000") to true),
        "yotsuba" to (Palette.hex("ffffee", "f0e0d6", "e8d1c5", "800000", "9c5a5a", "b28686", "d9bfb7", "0000ee", "789922", "dd0000") to true),
        "futaba" to (Palette.hex("ffffee", "f0e0d6", "e8d1c5", "800000", "9c5a5a", "b28686", "d9bfb7", "0000ee", "789922", "dd0000") to true),
        "tomorrow" to (Palette.hex("1d1f21", "282a2e", "323438", "c5c8c6", "969896", "7a7e7c", "373b41", "81a2be", "b5bd68", "cc6666") to false),
        "photon" to (Palette.hex("eeeeee", "dddddd", "d0d0d0", "333333", "5c5c5c", "8a8a8a", "cccccc", "ff6600", "789922", "ff3300") to true),
    )

    val options = listOf(
        ThemeOption("", "System", Color(0xFF6B7280)),
        ThemeOption("dark", "Dark", Color(0xFF000000)),
        ThemeOption("light", "Light", Color(0xFFF2F3F6)),
        ThemeOption("#0a1428", "Midnight", Color(0xFF0A1428)),
        ThemeOption("#0c1a12", "Forest", Color(0xFF0C1A12)),
        ThemeOption("#1c0f14", "Wine", Color(0xFF1C0F14)),
        ThemeOption("#150c1e", "Plum", Color(0xFF150C1E)),
        ThemeOption("#06131f", "Ocean", Color(0xFF06131F)),
        ThemeOption("#f4efe6", "Paper", Color(0xFFF4EFE6)),
        ThemeOption("preset:flat", "Flat", Color(0xFF1565C0)),
        ThemeOption("preset:minimal", "Minimal", Color(0xFFFAFAFA)),
        ThemeOption("preset:aero", "Aero", Color(0xFF8ED0F0)),
        ThemeOption("preset:y2k", "Y2K", Color(0xFFFF3DB0)),
        ThemeOption("preset:xp", "XP", Color(0xFF5A9BD9)),
        ThemeOption("preset:terminal", "Terminal", Color(0xFF2BFF7A)),
        ThemeOption("preset:brutalist", "Brutalist", Color(0xFF000000)),
        ThemeOption("preset:chan", "Yotsuba B", Color(0xFFD6DAF0)),
        ThemeOption("preset:burichan", "Burichan", Color(0xFFAEB8D9)),
        ThemeOption("preset:yotsuba", "Yotsuba", Color(0xFFF0E0D6)),
        ThemeOption("preset:futaba", "Futaba", Color(0xFFFFD6AF)),
        ThemeOption("preset:tomorrow", "Tomorrow", Color(0xFF282A2E)),
        ThemeOption("preset:photon", "Photon", Color(0xFFFF6600)),
    )

    fun palette(themeBg: String, systemDark: Boolean): Palette = when (themeBg) {
        "" -> if (systemDark) Palette.Dark else Palette.Light
        "dark" -> Palette.Dark
        "light" -> Palette.Light
        else -> when {
            themeBg.startsWith("preset:") -> presets[themeBg.removePrefix("preset:")]?.first ?: Palette.Dark
            themeBg.startsWith("#") -> derive(themeBg)
            else -> Palette.Dark
        }
    }

    fun isLight(themeBg: String, systemDark: Boolean): Boolean = when (themeBg) {
        "" -> !systemDark
        "light" -> true
        "dark" -> false
        else -> when {
            themeBg.startsWith("preset:") -> presets[themeBg.removePrefix("preset:")]?.second ?: false
            themeBg.startsWith("#") -> luminance(themeBg) > 0.55
            else -> false
        }
    }

    /** Derive panels/text/borders from a base color, mirroring web palette(). */
    private fun derive(hex: String): Palette {
        val light = luminance(hex) > 0.55
        val base = parse(hex)
        val ink = if (light) Color(0xFF16181C) else Color(0xFFF4F5F7)
        val counter = if (light) Color.White else Color.Black
        return Palette(
            bg = base,
            panel = mix(base, counter, if (light) 0.06f else 0.10f),
            panel2 = mix(base, counter, if (light) 0.14f else 0.18f),
            text = ink,
            muted = mix(ink, base, 0.36f),
            meta = mix(ink, base, 0.54f),
            border = mix(ink, base, 0.84f),
        )
    }

    private fun parse(hex: String): Color =
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))

    private fun luminance(hex: String): Double {
        val c = android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex")
        val r = android.graphics.Color.red(c)
        val g = android.graphics.Color.green(c)
        val b = android.graphics.Color.blue(c)
        return (r * 0.299 + g * 0.587 + b * 0.114) / 255.0
    }

    /** Linear blend: t=0 -> a, t=1 -> b. */
    private fun mix(a: Color, b: Color, t: Float): Color = Color(
        red = a.red + (b.red - a.red) * t,
        green = a.green + (b.green - a.green) * t,
        blue = a.blue + (b.blue - a.blue) * t,
    )
}

/** Active theme state. FP reads [palette] (Compose state) so readers recompose. */
object ThemeManager {
    private lateinit var prefs: SharedPreferences

    var themeBg by mutableStateOf("")
        private set
    private var systemDark by mutableStateOf(true)

    val palette: Palette get() = ThemeCatalog.palette(themeBg, systemDark)
    val isLight: Boolean get() = ThemeCatalog.isLight(themeBg, systemDark)

    fun init(context: Context) {
        prefs = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
        themeBg = prefs.getString("themeBg", "") ?: ""
    }

    fun updateSystemDark(dark: Boolean) { systemDark = dark }

    /** User picked a theme: persist + repaint. Caller syncs to the API. */
    fun set(bg: String) {
        themeBg = bg
        prefs.edit().putString("themeBg", bg).apply()
    }

    /** Adopt the server's value on login / refresh. */
    fun adopt(bg: String) {
        if (bg == themeBg) return
        themeBg = bg
        prefs.edit().putString("themeBg", bg).apply()
    }
}
