import SwiftUI

/// The full set of themed colors, ported color-for-color from 86chan's CSS.
struct Palette {
    let bg: Color
    let panel: Color
    let panel2: Color
    let text: Color
    let muted: Color
    let meta: Color
    let border: Color
    let accent: Color
    let upvote: Color
    let downvote: Color

    /// Convenience for presets: hex strings, votes default to the sacred colors.
    init(
        bg: String, panel: String, panel2: String, text: String, muted: String,
        meta: String, border: String, accent: String,
        upvote: String = "789922", downvote: String = "dd0000"
    ) {
        self.bg = Color(hex: bg); self.panel = Color(hex: panel); self.panel2 = Color(hex: panel2)
        self.text = Color(hex: text); self.muted = Color(hex: muted); self.meta = Color(hex: meta)
        self.border = Color(hex: border); self.accent = Color(hex: accent)
        self.upvote = Color(hex: upvote); self.downvote = Color(hex: downvote)
    }
}

/// A theme the user can pick. `bg` is the web-compatible themeBg string that
/// syncs to the profile via the API.
struct ThemeOption: Identifiable {
    let id: String   // "preset:<name>"
    let title: String
    let swatch: Color
    var bg: String { id }
}

enum ThemeCatalog {
    // The exact theme set live on 86chan (catalog.php / imgboard.php option list).
    // `light` marks the ones that want a light status bar / form chrome.
    static let presets: [String: (palette: Palette, light: Bool)] = [
        "dejiko": (Palette(bg: "edfbf2", panel: "ccf0dc", panel2: "bdebd1", text: "000000", muted: "0b4f2e", meta: "9fddb9", border: "9fddb9", accent: "c74e8f"), true),
        "yotsuba": (Palette(bg: "ffffee", panel: "f0e0d6", panel2: "e8d1c5", text: "800000", muted: "9c5a5a", meta: "b28686", border: "d9bfb7", accent: "0000ee"), true),
        "yotsubaB": (Palette(bg: "eef2ff", panel: "d6daf0", panel2: "c9cde8", text: "000000", muted: "34345c", meta: "707a9e", border: "b7c5d9", accent: "34345c"), true),
        "tomorrow": (Palette(bg: "1d1f21", panel: "282a2e", panel2: "323438", text: "c5c8c6", muted: "969896", meta: "7a7e7c", border: "373b41", accent: "81a2be", upvote: "b5bd68", downvote: "cc6666"), false),
        "photon": (Palette(bg: "eeeeee", panel: "dddddd", panel2: "d0d0d0", text: "333333", muted: "5c5c5c", meta: "8a8a8a", border: "cccccc", accent: "ff6600", upvote: "789922", downvote: "ff3300"), true),
    ]

    // Order shown in the picker, matching the <option> order on 86chan.
    static let options: [ThemeOption] = [
        ThemeOption(id: "preset:dejiko", title: "Dejiko", swatch: Color(hex: "ccf0dc")),
        ThemeOption(id: "preset:yotsuba", title: "Yotsuba", swatch: Color(hex: "f0e0d6")),
        ThemeOption(id: "preset:yotsubaB", title: "Yotsuba B", swatch: Color(hex: "d6daf0")),
        ThemeOption(id: "preset:tomorrow", title: "Tomorrow", swatch: Color(hex: "282a2e")),
        ThemeOption(id: "preset:photon", title: "Photon", swatch: Color(hex: "ff6600")),
    ]

    static let defaultThemeBg = "preset:yotsuba"

    /// Resolve a themeBg string to a palette. Falls back to the site default.
    static func palette(_ themeBg: String) -> Palette {
        if themeBg.hasPrefix("preset:"), let p = presets[String(themeBg.dropFirst(7))] { return p.palette }
        return presets[String(defaultThemeBg.dropFirst(7))]!.palette
    }

    /// nil = follow the device; otherwise pin so system chrome matches.
    static func preferredScheme(_ themeBg: String) -> ColorScheme? {
        if themeBg.hasPrefix("preset:"), let p = presets[String(themeBg.dropFirst(7))] { return p.light ? .light : .dark }
        return presets[String(defaultThemeBg.dropFirst(7))]!.light ? .light : .dark
    }
}

/// Holds the active palette. FP reads `shared.palette` live; the app root
/// rebuilds the view tree when the theme key changes so every surface repaints.
final class ThemeManager: ObservableObject {
    static let shared = ThemeManager()

    @Published private(set) var themeBg: String
    private(set) var palette: Palette

    private init() {
        let stored = UserDefaults.standard.string(forKey: "themeBg") ?? ThemeCatalog.defaultThemeBg
        themeBg = stored
        palette = ThemeCatalog.palette(stored)
    }

    /// Called by the app root each render; kept for call-site compatibility
    /// even though the theme no longer depends on the device scheme.
    func apply(scheme: ColorScheme) {
        palette = ThemeCatalog.palette(themeBg)
    }

    var preferredScheme: ColorScheme? { ThemeCatalog.preferredScheme(themeBg) }

    /// A key that changes whenever the resolved look changes, driving a rebuild.
    func key(_ scheme: ColorScheme) -> String { themeBg }

    /// User picked a theme: persist locally and repaint.
    func set(_ bg: String) {
        themeBg = bg
        palette = ThemeCatalog.palette(bg)
        UserDefaults.standard.set(bg, forKey: "themeBg")
    }

    /// Back to the site default theme.
    func reset() {
        set(ThemeCatalog.defaultThemeBg)
    }
}
