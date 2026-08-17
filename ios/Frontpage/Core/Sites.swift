import Foundation
import SwiftUI

/// How a site lays out its media URLs.
/// - subdir: vichan/86chan style — {base}/static/{board}/src/{tim}{ext}
/// - cdn:    4chan style — separate image host {media}/{board}/{tim}{ext}
enum MediaStyle: String, Codable, CaseIterable {
    case subdir
    case cdn
}

/// An imageboard the client can talk to. All sites must speak the 4chan JSON
/// read API (boards.json, {board}/catalog.json, {board}/thread/{no}.json).
struct Site: Identifiable, Codable, Hashable {
    let id: String
    var name: String
    var apiBase: String     // e.g. https://86chan.fly.dev or https://a.4cdn.org
    var webBase: String     // where HTML pages + post.php live (86chan: same)
    var mediaBase: String   // cdn style only (4chan: https://i.4cdn.org)
    var mediaStyle: MediaStyle
    var canPost: Bool

    func imageURL(board: String, tim: Int, ext: String) -> String {
        switch mediaStyle {
        case .subdir: return "\(webBase)/static/\(board)/src/\(tim)\(ext)"
        case .cdn: return "\(mediaBase)/\(board)/\(tim)\(ext)"
        }
    }

    func thumbURL(board: String, tim: Int) -> String {
        switch mediaStyle {
        case .subdir: return "\(webBase)/static/\(board)/thumb/\(tim)s.jpg"
        case .cdn: return "\(mediaBase)/\(board)/\(tim)s.jpg"
        }
    }

    /// Site logo. Built-ins have known-good sources; custom sites fall back to
    /// their favicon via Google's s2 service (clean PNGs any decoder handles).
    /// Computed, not stored, so previously persisted custom sites still decode.
    var iconURL: String {
        switch id {
        case "86chan": return "\(webBase)/image/favicon.png"
        // 4chan's own favicon is .ico (UIImage can't decode it); s2 gives a PNG.
        case "4chan": return "https://www.google.com/s2/favicons?domain=4chan.org&sz=128"
        default:
            guard let host = URL(string: webBase)?.host else { return "" }
            return "https://www.google.com/s2/favicons?domain=\(host)&sz=128"
        }
    }

    static let chan86 = Site(
        id: "86chan", name: "86chan",
        apiBase: "https://86chan.online", webBase: "https://86chan.online",
        mediaBase: "", mediaStyle: .subdir, canPost: true
    )
    static let fourchan = Site(
        id: "4chan", name: "4chan",
        apiBase: "https://a.4cdn.org", webBase: "https://boards.4chan.org",
        mediaBase: "https://i.4cdn.org", mediaStyle: .cdn, canPost: false
    )
}

/// Built-in sites + user-added ones, with the current selection persisted.
@MainActor
final class SiteStore: ObservableObject {
    static let shared = SiteStore()

    @Published private(set) var custom: [Site]
    @Published var currentId: String {
        didSet { UserDefaults.standard.set(currentId, forKey: "currentSite") }
    }

    var sites: [Site] { [.chan86, .fourchan] + custom }

    var current: Site {
        sites.first { $0.id == currentId } ?? .chan86
    }

    func site(id: String) -> Site? {
        sites.first { $0.id == id }
    }

    private init() {
        if let data = UserDefaults.standard.data(forKey: "customSites"),
           let decoded = try? JSONDecoder().decode([Site].self, from: data) {
            custom = decoded
        } else {
            custom = []
        }
        currentId = UserDefaults.standard.string(forKey: "currentSite") ?? "86chan"
    }

    func addCustom(name: String, base: String, style: MediaStyle, canPost: Bool) {
        let trimmed = base.hasSuffix("/") ? String(base.dropLast()) : base
        let site = Site(
            id: "custom-\(UUID().uuidString.prefix(8))", name: name,
            apiBase: trimmed, webBase: trimmed,
            mediaBase: trimmed, mediaStyle: style, canPost: canPost
        )
        custom = custom + [site]
        persist()
    }

    func removeCustom(_ site: Site) {
        custom = custom.filter { $0.id != site.id }
        if currentId == site.id { currentId = "86chan" }
        persist()
    }

    /// Drop every custom site and go back to the 86chan default.
    func reset() {
        custom = []
        currentId = "86chan"
        UserDefaults.standard.removeObject(forKey: "customSites")
    }

    private func persist() {
        if let data = try? JSONEncoder().encode(custom) {
            UserDefaults.standard.set(data, forKey: "customSites")
        }
    }
}
