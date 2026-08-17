import SwiftUI

/// Board index for the current site, with a site switcher in the toolbar.
struct BoardsView: View {
    @EnvironmentObject private var sites: SiteStore
    @State private var boards: [ChanBoard] = []
    @State private var loaded = false
    @State private var errorMessage: String?
    @State private var filter = ""

    private var visible: [ChanBoard] {
        guard !filter.isEmpty else { return boards }
        let needle = filter.lowercased()
        return boards.filter {
            $0.board.lowercased().contains(needle) || $0.title.lowercased().contains(needle)
        }
    }

    var body: some View {
        List {
            ForEach(visible) { board in
                NavigationLink(value: CatalogRef(board: board.board)) {
                    HStack(spacing: 10) {
                        Text("/\(board.board)/")
                            .font(.system(size: 15, weight: .bold, design: .monospaced))
                            .foregroundStyle(FP.blue)
                            .frame(minWidth: 52, alignment: .leading)
                        Text(board.title)
                            .font(.system(size: 15))
                            .foregroundStyle(FP.text)
                            .lineLimit(1)
                    }
                    .padding(.vertical, 2)
                }
                .listRowBackground(FP.bg)
                .listRowSeparatorTint(FP.border)
            }
        }
        .fpList()
        .searchable(text: $filter, placement: .navigationBarDrawer(displayMode: .always), prompt: "Filter boards")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .principal) {
                HStack(spacing: 7) {
                    SiteLogo(site: sites.current, size: 22)
                    Text(sites.current.name)
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(FP.text)
                }
            }
            ToolbarItem(placement: .topBarTrailing) { siteMenu }
        }
        .refreshable { await load() }
        .task(id: sites.currentId) {
            boards = []
            loaded = false
            await load()
        }
        .overlay {
            if !loaded && boards.isEmpty {
                if let errorMessage {
                    ContentUnavailableView {
                        Label("Can't load \(sites.current.name)", systemImage: "wifi.slash")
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

    private var siteMenu: some View {
        Menu {
            ForEach(sites.sites) { site in
                Button {
                    Haptics.tap()
                    sites.currentId = site.id
                } label: {
                    if site.id == sites.currentId {
                        Label(site.name, systemImage: "checkmark")
                    } else {
                        Text(site.name)
                    }
                }
            }
        } label: {
            SiteLogo(site: sites.current, size: 26)
        }
    }

    private func load() async {
        do {
            boards = try await ChanAPI.shared.boards(sites.current)
            errorMessage = nil
        } catch {
            errorMessage = error.localizedDescription
        }
        loaded = true
    }
}
