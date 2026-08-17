import SwiftUI

/// A site's logo/favicon with a letter-avatar fallback while it loads or if it
/// has no icon. Rounded square so it reads as an app-tile, not a photo.
struct SiteLogo: View {
    let site: Site
    var size: CGFloat = 24

    var body: some View {
        Group {
            if site.iconURL.isEmpty {
                fallback
            } else {
                RemoteImage(url: site.iconURL)
                    .scaledToFit()
                    .padding(size * 0.1)
            }
        }
        .frame(width: size, height: size)
        .background(FP.panel2)
        .clipShape(RoundedRectangle(cornerRadius: size * 0.24, style: .continuous))
    }

    private var fallback: some View {
        Text(String(site.name.prefix(1)).uppercased())
            .font(.system(size: size * 0.5, weight: .bold, design: .rounded))
            .foregroundStyle(FP.muted)
    }
}
