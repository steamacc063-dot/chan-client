import SwiftUI

/// Locally watched threads with new-reply badges; pull to refresh counts.
struct WatchedView: View {
    @EnvironmentObject private var sites: SiteStore
    @EnvironmentObject private var watched: WatchedStore

    var body: some View {
        List {
            ForEach(watched.items) { item in
                NavigationLink(value: ThreadRef(siteId: item.siteId, board: item.board, no: item.no)) {
                    HStack(spacing: 10) {
                        if item.thumb.isEmpty {
                            RoundedRectangle(cornerRadius: 8)
                                .fill(FP.panel2)
                                .frame(width: 44, height: 44)
                                .overlay {
                                    Image(systemName: "text.alignleft").foregroundStyle(FP.meta)
                                }
                        } else {
                            RemoteImage(url: item.thumb)
                                .scaledToFill()
                                .frame(width: 44, height: 44)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                        VStack(alignment: .leading, spacing: 2) {
                            Text(item.title)
                                .font(.system(size: 14, weight: .semibold))
                                .foregroundStyle(FP.text)
                                .lineLimit(2)
                            Text("\(sites.site(id: item.siteId)?.name ?? item.siteId) · /\(item.board)/\(item.no)")
                                .font(.system(size: 11, design: .monospaced))
                                .foregroundStyle(FP.meta)
                        }
                        Spacer()
                        badge(item)
                    }
                    .padding(.vertical, 3)
                }
                .listRowBackground(FP.bg)
                .listRowSeparatorTint(FP.border)
            }
            .onDelete { offsets in
                Haptics.tap()
                for index in offsets {
                    let item = watched.items[index]
                    watched.toggle(
                        ThreadRef(siteId: item.siteId, board: item.board, no: item.no),
                        title: item.title, thumb: item.thumb, replies: item.knownReplies
                    )
                }
            }
        }
        .fpList()
        .navigationTitle("Watched")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable { await watched.refreshCounts(using: sites) }
        .task { await watched.refreshCounts(using: sites) }
        .overlay {
            if watched.items.isEmpty {
                ContentUnavailableView(
                    "Nothing watched",
                    systemImage: "eye",
                    description: Text("Tap the eye in a thread to watch it.")
                )
            }
        }
    }

    @ViewBuilder private func badge(_ item: WatchedThread) -> some View {
        if item.newReplies > 0 {
            Text("+\(item.newReplies)")
                .font(.system(size: 12, weight: .bold))
                .foregroundStyle(.white)
                .padding(.horizontal, 8)
                .padding(.vertical, 3)
                .background(Capsule().fill(FP.blue))
        } else if item.newReplies == -1 {
            Text("gone")
                .font(.system(size: 11, weight: .semibold))
                .foregroundStyle(FP.upvote)
        }
    }
}
