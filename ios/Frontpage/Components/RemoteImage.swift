import SwiftUI
import UIKit

/// In-memory image cache; AsyncImage has none, which makes list scrolling flash.
final class ImageCache: @unchecked Sendable {
    static let shared = ImageCache()
    private let cache = NSCache<NSString, UIImage>()

    init() { cache.countLimit = 300 }

    func image(for url: String) -> UIImage? { cache.object(forKey: url as NSString) }
    func store(_ image: UIImage, for url: String) { cache.setObject(image, forKey: url as NSString) }
}

/// Cached remote image with a quiet panel-tone placeholder.
struct RemoteImage: View {
    let url: String
    @State private var image: UIImage?

    var body: some View {
        Group {
            if let image {
                Image(uiImage: image).resizable()
            } else {
                FP.panel2
            }
        }
        .task(id: url) { await load() }
    }

    private func load() async {
        guard !url.isEmpty else { return }
        if let cached = ImageCache.shared.image(for: url) {
            image = cached
            return
        }
        guard let remote = URL(string: url),
              let (data, _) = try? await URLSession.shared.data(from: remote),
              let loaded = UIImage(data: data)
        else { return }
        ImageCache.shared.store(loaded, for: url)
        // Cached hits above appear instantly; only network loads fade in.
        withAnimation(.easeIn(duration: 0.25)) { image = loaded }
    }
}

/// Tumblr-style rounded-square avatar (31% corner radius, per the web tokens)
/// with an initial-letter fallback.
struct AvatarView: View {
    let url: String
    let name: String
    var size: CGFloat = 32

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.31)
                .fill(FP.panel2)
            if url.isEmpty {
                Text(String(name.prefix(1)).uppercased())
                    .font(.system(size: size * 0.45, weight: .bold))
                    .foregroundStyle(FP.muted)
            } else {
                RemoteImage(url: url)
                    .scaledToFill()
            }
        }
        .frame(width: size, height: size)
        .clipShape(RoundedRectangle(cornerRadius: size * 0.31))
    }
}
