import SwiftUI

@main
struct ChanApp: App {
    @StateObject private var sites = SiteStore.shared
    @StateObject private var watched = WatchedStore.shared

    var body: some Scene {
        WindowGroup {
            RootContainer()
                .environmentObject(sites)
                .environmentObject(watched)
        }
    }
}

/// Applies the current palette before the tree renders, and rebuilds it (via
/// `.id`) whenever the resolved theme changes so every FP color repaints.
/// Gates the first-launch SetupView in front of the tab bar.
private struct RootContainer: View {
    @ObservedObject private var theme = ThemeManager.shared
    @Environment(\.colorScheme) private var systemScheme
    @AppStorage("hasCompletedSetup") private var hasCompletedSetup = false

    var body: some View {
        theme.apply(scheme: systemScheme)
        return Group {
            if hasCompletedSetup {
                RootView()
            } else {
                SetupView { hasCompletedSetup = true }
            }
        }
        .tint(FP.blue)
        .preferredColorScheme(theme.preferredScheme)
        .id(theme.key(systemScheme))
    }
}
