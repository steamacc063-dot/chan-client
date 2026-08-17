import SwiftUI

/// Classic catalog: a grid of thread OPs with thumb, snippet and R/I counts.
struct CatalogView: View {
    let board: String

    @EnvironmentObject private var sites: SiteStore
    @State private var threads: [ChanPost] = []
    @State private var loaded = false
    @State private var errorMessage: String?
    @State private var filter = ""
    @State private var showCompose = false

    private let columns = [GridItem(.adaptive(minimum: 110), spacing: 10)]

    private var visible: [ChanPost] {
        guard !filter.isEmpty else { return threads }
        let needle = filter.lowercased()
        return threads.filter {
            ($0.sub ?? "").lowercased().contains(needle) || ($0.com ?? "").lowercased().contains(needle)
        }
    }

    var body: some View {
        ScrollView {
            LazyVGrid(columns: columns, spacing: 10) {
                ForEach(visible) { op in
                    NavigationLink(value: ThreadRef(siteId: sites.currentId, board: board, no: op.no)) {
                        CatalogCell(op: op, site: sites.current, board: board)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(10)
        }
        .background(FP.bg)
        .navigationTitle("/\(board)/")
        .navigationBarTitleDisplayMode(.inline)
        .searchable(text: $filter, placement: .navigationBarDrawer(displayMode: .always), prompt: "Filter threads")
        .toolbar {
            if sites.current.canPost {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        Haptics.tap()
                        showCompose = true
                    } label: {
                        Image(systemName: "square.and.pencil")
                    }
                }
            }
        }
        .sheet(isPresented: $showCompose) {
            PostFormView(board: board, resto: nil) { Task { await load() } }
        }
        .refreshable { await load() }
        .task { await load() }
        .overlay {
            if !loaded && threads.isEmpty {
                if let errorMessage {
                    ContentUnavailableView {
                        Label("Can't load /\(board)/", systemImage: "wifi.slash")
                    } description: {
                        Text(errorMessage)
                    } actions: {
                        Button("Retry") { Task { await load() } }
                    }
                } else {
                    ProgressView()
                }
            } else if loaded && threads.isEmpty {
                ContentUnavailableView(
                    "No threads",
                    systemImage: "square.grid.2x2",
                    description: Text("Be the first to post.")
                )
            }
        }
    }

    private func load() async {
        do {
            threads = try await ChanAPI.shared.catalog(sites.current, board: board)
            errorMessage = nil
        } catch {
            errorMessage = error.localizedDescription
        }
        loaded = true
    }
}

private struct CatalogCell: View {
    let op: ChanPost
    let site: Site
    let board: String

    var body: some View {
        VStack(spacing: 6) {
            ZStack(alignment: .topTrailing) {
                // Color.clear owns the layout; the image only paints inside it.
                // A bare scaledToFill would propose its own (huge) width and
                // shove neighboring grid cells around.
                Color.clear
                    .frame(height: 110)
                    .overlay {
                        if let tim = op.tim, op.ext != nil {
                            RemoteImage(url: site.thumbURL(board: board, tim: tim))
                                .scaledToFill()
                        } else {
                            FP.panel2.overlay {
                                Image(systemName: "text.alignleft")
                                    .foregroundStyle(FP.meta)
                            }
                        }
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                if op.sticky == 1 {
                    Image(systemName: "pin.fill")
                        .font(.system(size: 10, weight: .bold))
                        .foregroundStyle(.white)
                        .padding(4)
                        .background(Circle().fill(FP.upvote))
                        .padding(4)
                }
            }
            // Fixed line counts keep every cell the same height so grid rows align.
            VStack(spacing: 2) {
                Text(op.subject.isEmpty ? " " : op.subject)
                    .font(.system(size: 12, weight: .bold))
                    .foregroundStyle(FP.text)
                    .lineLimit(1)
                Text(ChanHTML.plain(op.com ?? ""))
                    .font(.system(size: 11))
                    .foregroundStyle(FP.muted)
                    .lineLimit(3, reservesSpace: true)
                    .frame(maxWidth: .infinity)
                    .multilineTextAlignment(.center)
                Text("R: \(op.replies ?? 0)  I: \(op.images ?? 0)")
                    .font(.system(size: 10, weight: .semibold, design: .monospaced))
                    .foregroundStyle(FP.meta)
            }
        }
        .padding(6)
        .background(
            RoundedRectangle(cornerRadius: FP.radiusThumb)
                .fill(FP.panel)
                .overlay(
                    RoundedRectangle(cornerRadius: FP.radiusThumb)
                        .strokeBorder(FP.border.opacity(0.6), lineWidth: 0.5)
                )
        )
    }
}
