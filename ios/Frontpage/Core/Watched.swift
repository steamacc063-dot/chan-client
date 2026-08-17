import Foundation
import SwiftUI

/// A thread the user is watching, with enough context to render a row and
/// count new replies since the last visit. Purely local.
struct WatchedThread: Codable, Identifiable, Hashable {
    let siteId: String
    let board: String
    let no: Int
    var title: String
    var thumb: String
    var knownReplies: Int
    var newReplies: Int

    var id: String { "\(siteId)/\(board)/\(no)" }
}

@MainActor
final class WatchedStore: ObservableObject {
    static let shared = WatchedStore()

    @Published private(set) var items: [WatchedThread]

    private init() {
        if let data = UserDefaults.standard.data(forKey: "watchedThreads"),
           let decoded = try? JSONDecoder().decode([WatchedThread].self, from: data) {
            items = decoded
        } else {
            items = []
        }
    }

    func isWatching(_ ref: ThreadRef) -> Bool {
        items.contains { $0.siteId == ref.siteId && $0.board == ref.board && $0.no == ref.no }
    }

    func toggle(_ ref: ThreadRef, title: String, thumb: String, replies: Int) {
        if isWatching(ref) {
            items = items.filter { !($0.siteId == ref.siteId && $0.board == ref.board && $0.no == ref.no) }
        } else {
            items = items + [WatchedThread(
                siteId: ref.siteId, board: ref.board, no: ref.no,
                title: title, thumb: thumb, knownReplies: replies, newReplies: 0
            )]
        }
        persist()
    }

    /// Mark a thread read at `replies` (called when the thread view loads).
    func markRead(_ ref: ThreadRef, replies: Int) {
        items = items.map { item in
            guard item.siteId == ref.siteId && item.board == ref.board && item.no == ref.no else { return item }
            var copy = item
            copy.knownReplies = max(copy.knownReplies, replies)
            copy.newReplies = 0
            return copy
        }
        persist()
    }

    /// Refresh new-reply counts by fetching each thread; dead threads flag -1.
    func refreshCounts(using sites: SiteStore) async {
        var updated: [WatchedThread] = []
        for item in items {
            guard let site = sites.site(id: item.siteId) else {
                updated.append(item)
                continue
            }
            var copy = item
            if let posts = try? await ChanAPI.shared.thread(site, board: item.board, no: item.no) {
                copy.newReplies = max(0, (posts.count - 1) - item.knownReplies)
            } else {
                copy.newReplies = -1 // gone (404/pruned)
            }
            updated.append(copy)
        }
        items = updated
        persist()
    }

    private func persist() {
        if let data = try? JSONEncoder().encode(items) {
            UserDefaults.standard.set(data, forKey: "watchedThreads")
        }
    }

    /// Stop watching everything.
    func reset() {
        items = []
        UserDefaults.standard.removeObject(forKey: "watchedThreads")
    }
}
