import SwiftUI

/// A thread: OP + replies, greentext, tappable >>quotelinks that jump to the
/// quoted post, image viewer, watch star, and (on 86chan) replying.
struct ChanThreadView: View {
    let ref: ThreadRef

    @EnvironmentObject private var sites: SiteStore
    @EnvironmentObject private var watched: WatchedStore
    @State private var posts: [ChanPost] = []
    @State private var errorMessage: String?
    @State private var showReply = false
    @State private var quotedNo: Int?
    @State private var viewerURL: String?

    private var site: Site { sites.site(id: ref.siteId) ?? sites.current }
    private var isWatching: Bool { watched.isWatching(ref) }

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(spacing: 8) {
                    ForEach(posts) { post in
                        PostCell(
                            post: post,
                            site: site,
                            board: ref.board,
                            onImageTap: { url in
                                Haptics.tap()
                                viewerURL = url
                            },
                            onQuote: { no in
                                guard site.canPost else { return }
                                Haptics.tap()
                                quotedNo = no
                                showReply = true
                            }
                        )
                        .id(post.no)
                    }
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 10)
            }
            // Quotelink taps arrive as chan://post/{no}; jump to that post.
            .environment(\.openURL, OpenURLAction { url in
                if url.scheme == "chan", let no = Int(url.lastPathComponent) {
                    Haptics.tap()
                    withAnimation(.snappy) { proxy.scrollTo(no, anchor: .center) }
                    return .handled
                }
                return .systemAction
            })
        }
        .background(FP.bg)
        .navigationTitle("/\(ref.board)/\(ref.no)")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button { toggleWatch() } label: {
                    Image(systemName: isWatching ? "eye.fill" : "eye")
                        .foregroundStyle(isWatching ? FP.blue : FP.muted)
                }
            }
            if site.canPost {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        Haptics.tap()
                        quotedNo = nil
                        showReply = true
                    } label: {
                        Image(systemName: "arrowshape.turn.up.left")
                    }
                }
            }
        }
        .sheet(isPresented: $showReply) {
            PostFormView(board: ref.board, resto: ref.no, quoted: quotedNo) {
                Task { await load() }
            }
        }
        .fullScreenCover(item: $viewerURL) { url in
            ImageViewer(url: url)
        }
        .refreshable { await load() }
        .task { await load() }
        .overlay {
            if posts.isEmpty {
                if let errorMessage {
                    ContentUnavailableView {
                        Label("Can't load thread", systemImage: "wifi.slash")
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
            posts = try await ChanAPI.shared.thread(site, board: ref.board, no: ref.no)
            errorMessage = nil
            watched.markRead(ref, replies: max(0, posts.count - 1))
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    private func toggleWatch() {
        Haptics.soft()
        let op = posts.first
        let title = op.map { $0.subject.isEmpty ? ChanHTML.plain($0.com ?? "Thread \(ref.no)") : $0.subject } ?? "Thread \(ref.no)"
        let thumb = (op?.tim).map { site.thumbURL(board: ref.board, tim: $0) } ?? ""
        watched.toggle(ref, title: String(title.prefix(80)), thumb: thumb, replies: max(0, posts.count - 1))
    }
}

// fullScreenCover(item:) needs Identifiable.
extension String: @retroactive Identifiable {
    public var id: String { self }
}

/// One post: yotsuba-flavored header, optional image, rendered comment.
private struct PostCell: View {
    let post: ChanPost
    let site: Site
    let board: String
    let onImageTap: (String) -> Void
    let onQuote: (Int) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            header
            HStack(alignment: .top, spacing: 10) {
                if let tim = post.tim, let ext = post.ext {
                    Button {
                        onImageTap(site.imageURL(board: board, tim: tim, ext: ext))
                    } label: {
                        RemoteImage(url: site.thumbURL(board: board, tim: tim))
                            .scaledToFill()
                            .frame(width: 90, height: 90)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                    }
                    .buttonStyle(.plain)
                }
                if let com = post.com, !com.isEmpty {
                    Text(ChanHTML.attributed(com, accent: FP.blue, greentext: FP.greentext, text: FP.text))
                        .font(.system(size: 15))
                        .frame(maxWidth: .infinity, alignment: .leading)
                } else {
                    Spacer(minLength: 0)
                }
            }
        }
        .padding(10)
        .background(
            RoundedRectangle(cornerRadius: FP.radiusThumb)
                .fill(FP.panel)
                .overlay(
                    RoundedRectangle(cornerRadius: FP.radiusThumb)
                        .strokeBorder(FP.border.opacity(0.6), lineWidth: 0.5)
                )
        )
        .contextMenu {
            Button { onQuote(post.no) } label: {
                Label("Reply to >>\(post.no)", systemImage: "arrowshape.turn.up.left")
            }
        }
    }

    private var header: some View {
        HStack(spacing: 6) {
            if !post.subject.isEmpty {
                Text(post.subject)
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(FP.blue)
                    .lineLimit(1)
            }
            Text(post.posterName)
                .font(.system(size: 13, weight: .bold))
                .foregroundStyle(FP.greentext)
            if let trip = post.trip {
                Text(trip)
                    .font(.system(size: 12, design: .monospaced))
                    .foregroundStyle(FP.meta)
            }
            Spacer()
            Text(post.timeAgo)
                .font(.system(size: 12))
                .foregroundStyle(FP.meta)
            Text("No.\(post.no)")
                .font(.system(size: 12, design: .monospaced))
                .foregroundStyle(FP.meta)
        }
    }
}
