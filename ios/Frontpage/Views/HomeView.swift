import SwiftUI

/// Homepage: newest posts / replies across every board — the "front page" of
/// the current site. Backed by recent.json / replies.json, which any
/// imageboard running this vichan-style extension exposes; sites that don't
/// (e.g. 4chan) 404 and we fall back to a plain notice.
struct HomeView: View {
    @EnvironmentObject private var sites: SiteStore
    @State private var mode = "posts"
    @State private var rows: [RecentPost] = []
    @State private var loaded = false
    @State private var errorMessage: String?
    @State private var noHomeFeed = false

    private var site: Site { sites.current }

    var body: some View {
        Group {
            if noHomeFeed {
                ContentUnavailableView {
                    Label("No homepage for \(site.name)", systemImage: "house")
                } description: {
                    Text("\(site.name) doesn't provide a recent feed. Browse it from the Boards tab.")
                }
                .background(FP.bg)
            } else {
                feed
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .principal) {
                HStack(spacing: 7) {
                    SiteLogo(site: site, size: 22)
                    Text(site.name)
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(FP.text)
                }
            }
        }
    }

    private var feed: some View {
        List {
            Section {
                Picker("Feed", selection: $mode) {
                    Text("Recent Posts").tag("posts")
                    Text("Replies").tag("replies")
                }
                .pickerStyle(.segmented)
                .listRowInsets(EdgeInsets(top: 4, leading: 12, bottom: 4, trailing: 12))
                .listRowBackground(FP.bg)
                .listRowSeparator(.hidden)
            }
            ForEach(rows) { row in
                NavigationLink(value: ThreadRef(siteId: site.id, board: row.board, no: row.thread)) {
                    RecentRow(row: row, site: site)
                }
                .listRowBackground(FP.bg)
                .listRowSeparatorTint(FP.border)
            }
        }
        .fpList()
        .refreshable { await load() }
        .task(id: "\(sites.currentId)-\(mode)") { await load() }
        .overlay {
            if !loaded && rows.isEmpty {
                if let errorMessage {
                    ContentUnavailableView {
                        Label("Can't load feed", systemImage: "wifi.slash")
                    } description: {
                        Text(errorMessage)
                    } actions: {
                        Button("Retry") { Task { await load() } }
                    }
                } else {
                    ProgressView()
                }
            }
        }
    }

    private func load() async {
        do {
            rows = try await ChanAPI.shared.recent(site, repliesOnly: mode == "replies")
            errorMessage = nil
            noHomeFeed = false
        } catch ChanError.notFound {
            noHomeFeed = true
        } catch {
            errorMessage = error.localizedDescription
            noHomeFeed = false
        }
        loaded = true
    }
}

private struct RecentRow: View {
    let row: RecentPost
    let site: Site

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            if let tim = row.tim, row.ext != nil {
                RemoteImage(url: site.thumbURL(board: row.board, tim: tim))
                    .scaledToFill()
                    .frame(width: 52, height: 52)
                    .clipShape(RoundedRectangle(cornerRadius: 8))
            } else {
                RoundedRectangle(cornerRadius: 8)
                    .fill(FP.panel2)
                    .frame(width: 52, height: 52)
                    .overlay { Image(systemName: "text.alignleft").foregroundStyle(FP.meta) }
            }
            VStack(alignment: .leading, spacing: 3) {
                HStack(spacing: 6) {
                    Text("/\(row.board)/")
                        .font(.system(size: 12, weight: .bold, design: .monospaced))
                        .foregroundStyle(FP.blue)
                    if row.resto == 0 {
                        Text("thread")
                            .font(.system(size: 10, weight: .bold))
                            .foregroundStyle(FP.greentext)
                    }
                    Spacer()
                    Text(row.timeAgo)
                        .font(.system(size: 11))
                        .foregroundStyle(FP.meta)
                }
                if !row.subject.isEmpty {
                    Text(row.subject)
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(FP.text)
                        .lineLimit(1)
                }
                Text(ChanHTML.plain(row.com ?? ""))
                    .font(.system(size: 13))
                    .foregroundStyle(FP.muted)
                    .lineLimit(2)
            }
        }
        .padding(.vertical, 3)
    }
}
