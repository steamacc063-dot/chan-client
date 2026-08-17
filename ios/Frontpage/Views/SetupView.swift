import SwiftUI

/// First-launch onboarding: pick a site and a theme before landing on the
/// tab bar. Shown once — RootContainer gates it behind `hasCompletedSetup`.
struct SetupView: View {
    @EnvironmentObject private var sites: SiteStore
    @ObservedObject private var theme = ThemeManager.shared
    let onDone: () -> Void

    var body: some View {
        ScrollView {
            VStack(spacing: 28) {
                VStack(spacing: 14) {
                    Image("LaunchLogo")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 110)
                    VStack(spacing: 4) {
                        Text("Welcome to 86chan")
                            .font(.fpTitle(22))
                            .foregroundStyle(FP.text)
                        Text("Pick a site and a look to get started — you can change either later in Settings.")
                            .font(.system(size: 13))
                            .foregroundStyle(FP.muted)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal, 24)
                    }
                }
                .padding(.top, 40)

                VStack(alignment: .leading, spacing: 10) {
                    Text("Site")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(FP.meta)
                        .padding(.horizontal, 20)
                    VStack(spacing: 0) {
                        ForEach(sites.sites) { site in
                            SiteRow(site: site, selected: site.id == sites.currentId) {
                                Haptics.tap()
                                sites.currentId = site.id
                            }
                            if site.id != sites.sites.last?.id {
                                Divider().overlay(FP.border).padding(.leading, 58)
                            }
                        }
                    }
                    .background(FP.panel, in: RoundedRectangle(cornerRadius: FP.radiusCard))
                    .padding(.horizontal, 20)
                }

                VStack(alignment: .leading, spacing: 10) {
                    Text("Theme")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(FP.meta)
                        .padding(.horizontal, 20)
                    ThemePicker()
                        .padding(.horizontal, 20)
                }

                Button {
                    Haptics.success()
                    onDone()
                } label: {
                    Text("Get Started")
                        .font(.system(size: 16, weight: .bold))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(FP.blue, in: RoundedRectangle(cornerRadius: FP.radiusCard))
                        .foregroundStyle(.white)
                }
                .padding(.horizontal, 20)
                .padding(.top, 6)
            }
            .padding(.bottom, 30)
        }
        .background(FP.bg.ignoresSafeArea())
        .preferredColorScheme(theme.preferredScheme)
    }
}

private struct SiteRow: View {
    let site: Site
    let selected: Bool
    let onTap: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            SiteLogo(site: site, size: 26)
            Text(site.name)
                .font(.system(size: 15, weight: .medium))
                .foregroundStyle(FP.text)
            Spacer()
            if selected {
                Image(systemName: "checkmark.circle.fill").foregroundStyle(FP.blue)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .contentShape(Rectangle())
        .onTapGesture(perform: onTap)
    }
}
