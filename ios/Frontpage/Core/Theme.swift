import SwiftUI

// Frontpage design tokens, ported from the web app's globals.css.
// The chrome is black and silent; color comes from the communities.
enum FP {
    // Themed surfaces — read live from the current palette so a theme change
    // repaints the whole app.
    static var bg: Color { ThemeManager.shared.palette.bg }
    static var panel: Color { ThemeManager.shared.palette.panel }
    static var panel2: Color { ThemeManager.shared.palette.panel2 }
    static var text: Color { ThemeManager.shared.palette.text }
    static var muted: Color { ThemeManager.shared.palette.muted }
    static var meta: Color { ThemeManager.shared.palette.meta }
    static var border: Color { ThemeManager.shared.palette.border }
    // Accent (links/primary) and vote colors follow the theme — presets like
    // Terminal or Y2K recolor them — defaulting to the brand blue + sacred votes.
    static var blue: Color { ThemeManager.shared.palette.accent }
    static var upvote: Color { ThemeManager.shared.palette.upvote }
    static var downvote: Color { ThemeManager.shared.palette.downvote }
    // 4chan greentext + quotelink.
    static let greentext = Color(hex: "789922")
    // Alien Blue-style comment depth bars, cycling by nesting level.
    static let depths: [Color] = [
        Color(hex: "0d8eff"), Color(hex: "2fbf71"), Color(hex: "ffb02e"),
        Color(hex: "ff5c3d"), Color(hex: "b17aff"), Color(hex: "23c3c4"),
    ]

    static func depth(_ level: Int) -> Color {
        depths[level % depths.count]
    }

    /// Community accent with a safe fallback to the one honest blue.
    static func accent(_ hexString: String) -> Color {
        hexString.isEmpty ? blue : Color(hex: hexString)
    }

    // ── Shape & rhythm tokens (2026 redesign) ────────────────────────────────
    static let radiusCard: CGFloat = 18   // feed cards, sheets
    static let radiusThumb: CGFloat = 12  // media thumbnails
    static let radiusPill: CGFloat = 999  // chips, vote pills
}

extension Font {
    // A tightened type ramp for the redesign. Rounded design reads more modern
    // and friendly than the stock system face while staying legible on black.
    static func fpTitle(_ size: CGFloat, _ weight: Font.Weight = .bold) -> Font {
        .system(size: size, weight: weight, design: .rounded)
    }
}

extension Color {
    init(hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&value)
        let r, g, b: Double
        if cleaned.count == 3 {
            r = Double((value >> 8) & 0xF) / 15
            g = Double((value >> 4) & 0xF) / 15
            b = Double(value & 0xF) / 15
        } else {
            r = Double((value >> 16) & 0xFF) / 255
            g = Double((value >> 8) & 0xFF) / 255
            b = Double(value & 0xFF) / 255
        }
        self.init(red: r, green: g, blue: b)
    }
}

enum Fmt {
    private static let isoFractional: ISO8601DateFormatter = {
        let f = ISO8601DateFormatter()
        f.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return f
    }()
    private static let iso: ISO8601DateFormatter = {
        let f = ISO8601DateFormatter()
        f.formatOptions = [.withInternetDateTime]
        return f
    }()

    static func date(_ isoString: String) -> Date? {
        isoFractional.date(from: isoString) ?? iso.date(from: isoString)
    }

    /// Compact Alien Blue-style age: 5m, 2h, 3d, 4mo, 1y.
    static func timeAgo(_ isoString: String) -> String {
        guard let date = date(isoString) else { return "" }
        let seconds = max(0, Date().timeIntervalSince(date))
        switch seconds {
        case ..<60: return "now"
        case ..<3600: return "\(Int(seconds / 60))m"
        case ..<86_400: return "\(Int(seconds / 3600))h"
        case ..<(86_400 * 30): return "\(Int(seconds / 86_400))d"
        case ..<(86_400 * 365): return "\(Int(seconds / (86_400 * 30)))mo"
        default: return "\(Int(seconds / (86_400 * 365)))y"
        }
    }

    /// 1234 -> "1.2k", 3_400_000 -> "3.4m".
    static func compact(_ n: Int) -> String {
        let abs = Swift.abs(n)
        let sign = n < 0 ? "-" : ""
        switch abs {
        case ..<1000: return "\(n)"
        case ..<1_000_000: return sign + trimmed(Double(abs) / 1000) + "k"
        default: return sign + trimmed(Double(abs) / 1_000_000) + "m"
        }
    }

    private static func trimmed(_ value: Double) -> String {
        let rounded = (value * 10).rounded() / 10
        return rounded == rounded.rounded()
            ? String(Int(rounded))
            : String(format: "%.1f", rounded)
    }
}
