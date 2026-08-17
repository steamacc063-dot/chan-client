import SwiftUI

extension View {
    /// Registers the shared push destinations on a NavigationStack.
    func chanDestinations() -> some View {
        self
            .navigationDestination(for: CatalogRef.self) { CatalogView(board: $0.board) }
            .navigationDestination(for: ThreadRef.self) { ChanThreadView(ref: $0) }
    }

    /// Themed canvas + hidden system list background.
    func fpList() -> some View {
        self
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
            .background(FP.bg)
    }
}

struct FPTab: Identifiable {
    let id: Int
    let title: String
    let icon: String
}

let fpTabs: [FPTab] = [
    FPTab(id: 0, title: "Home", icon: "house.fill"),
    FPTab(id: 1, title: "Boards", icon: "square.grid.2x2.fill"),
    FPTab(id: 2, title: "Watched", icon: "eye.fill"),
    FPTab(id: 3, title: "Settings", icon: "gearshape.fill"),
]

struct RootView: View {
    @State private var selection = 0
    @State private var visited: Set<Int> = [0]
    // One navigation path per tab; the floating bar hides whenever the current
    // tab has drilled into a detail so it never covers content.
    @State private var paths: [NavigationPath] = Array(repeating: NavigationPath(), count: 4)

    private var barVisible: Bool { paths[selection].isEmpty }

    var body: some View {
        ZStack {
            FP.bg.ignoresSafeArea()
            ForEach(fpTabs) { tab in
                if visited.contains(tab.id) {
                    NavigationStack(path: pathBinding(tab.id)) {
                        content(tab.id).chanDestinations()
                    }
                    .opacity(selection == tab.id ? 1 : 0)
                    .allowsHitTesting(selection == tab.id)
                }
            }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if barVisible {
                FloatingTabBar(selection: selection, onSelect: select)
                    // A fade scrim above the bar dissolves scrolled content into
                    // the canvas so nothing ever appears to clip under the pill.
                    .background(
                        LinearGradient(
                            colors: [FP.bg.opacity(0), FP.bg],
                            startPoint: .top, endPoint: .bottom
                        )
                        .padding(.top, -24)
                        .allowsHitTesting(false)
                        .ignoresSafeArea(edges: .bottom)
                    )
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(.snappy(duration: 0.25), value: barVisible)
        .toastOverlay()
    }

    private func select(_ id: Int) {
        Haptics.tap()
        if id == selection { paths[id] = NavigationPath() }
        visited.insert(id)
        selection = id
    }

    private func pathBinding(_ i: Int) -> Binding<NavigationPath> {
        Binding(get: { paths[i] }, set: { paths[i] = $0 })
    }

    @ViewBuilder private func content(_ id: Int) -> some View {
        switch id {
        case 0: HomeView()
        case 1: BoardsView()
        case 2: WatchedView()
        default: SettingsView()
        }
    }
}

/// Floating pill tab bar; reserved via safeAreaInset, shown only at tab roots.
private struct FloatingTabBar: View {
    let selection: Int
    let onSelect: (Int) -> Void

    var body: some View {
        HStack(spacing: 0) {
            ForEach(fpTabs) { tab in
                Button { onSelect(tab.id) } label: {
                    VStack(spacing: 3) {
                        Image(systemName: tab.icon)
                            .font(.system(size: 19, weight: .semibold))
                            .symbolEffect(.bounce, value: selection == tab.id)
                        Text(tab.title)
                            .font(.system(size: 10, weight: .semibold))
                    }
                    .foregroundStyle(selection == tab.id ? FP.blue : FP.meta)
                    .frame(maxWidth: .infinity)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.vertical, 10)
        .padding(.horizontal, 6)
        .background(
            // Opaque panel (not translucent) so scrolled content never shows
            // through — the pill reads as a solid docked object.
            Capsule(style: .continuous)
                .fill(FP.panel)
                .overlay(Capsule().strokeBorder(FP.border, lineWidth: 0.5))
                .shadow(color: .black.opacity(0.3), radius: 14, y: 4)
        )
        .padding(.horizontal, 20)
        .padding(.bottom, 2)
    }
}
