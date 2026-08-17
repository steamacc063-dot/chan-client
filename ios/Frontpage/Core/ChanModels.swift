import Foundation

// The 4chan JSON schema (a.4cdn.org), which 86chan and compatible clones share.

struct ChanBoard: Decodable, Identifiable, Hashable {
    let board: String
    let title: String
    var id: String { board }
}

struct BoardsResponse: Decodable {
    let boards: [ChanBoard]
}

/// One post — also used for catalog OP entries (which carry replies/images).
struct ChanPost: Decodable, Identifiable, Hashable {
    let no: Int
    let resto: Int?
    let time: Int?
    let name: String?
    let trip: String?
    let sub: String?
    let com: String?
    let tim: Int?
    let ext: String?
    let filename: String?
    let w: Int?
    let h: Int?
    let replies: Int?
    let images: Int?
    let sticky: Int?
    let closed: Int?
    var id: Int { no }

    var hasImage: Bool { tim != nil && ext != nil }
    var subject: String { ChanHTML.plain(sub ?? "") }
    var posterName: String { ChanHTML.plain(name ?? "Anonymous") }

    var timeAgo: String {
        guard let time else { return "" }
        let seconds = max(0, Date().timeIntervalSince1970 - Double(time))
        switch seconds {
        case ..<60: return "now"
        case ..<3600: return "\(Int(seconds / 60))m"
        case ..<86_400: return "\(Int(seconds / 3600))h"
        case ..<(86_400 * 30): return "\(Int(seconds / 86_400))d"
        default: return "\(Int(seconds / (86_400 * 30)))mo"
        }
    }
}

struct CatalogPage: Decodable {
    let page: Int
    let threads: [ChanPost]
}

/// One row of the cross-board homepage feed (86chan recent.json / replies.json).
struct RecentPost: Decodable, Identifiable, Hashable {
    let board: String
    let bname: String
    let no: Int
    let resto: Int
    let thread: Int   // OP number to open
    let sub: String?
    let com: String?
    let name: String?
    let tim: Int?
    let ext: String?
    let time: Int
    var id: String { "\(board)/\(no)" }

    var hasImage: Bool { tim != nil && ext != nil }
    var subject: String { ChanHTML.plain(sub ?? "") }

    var timeAgo: String {
        let seconds = max(0, Date().timeIntervalSince1970 - Double(time))
        switch seconds {
        case ..<60: return "now"
        case ..<3600: return "\(Int(seconds / 60))m"
        case ..<86_400: return "\(Int(seconds / 3600))h"
        case ..<(86_400 * 30): return "\(Int(seconds / 86_400))d"
        default: return "\(Int(seconds / (86_400 * 30)))mo"
        }
    }
}

struct RecentResponse: Decodable {
    let posts: [RecentPost]
}

struct ChanThread: Decodable {
    let posts: [ChanPost]
}

// Navigation tokens.
struct CatalogRef: Hashable { let board: String }
struct ThreadRef: Hashable {
    let siteId: String
    let board: String
    let no: Int
}
