import SwiftUI

/// App-wide transient error/status message, shown as a capsule above the tab
/// bar. Actions that fail in the background (votes, saves) surface here
/// instead of dying silently.
@MainActor
final class Toast: ObservableObject {
    static let shared = Toast()

    @Published private(set) var message: String?

    func show(_ text: String) {
        withAnimation(.snappy) { message = text }
        Task {
            try? await Task.sleep(for: .seconds(2.4))
            if message == text {
                withAnimation(.easeOut(duration: 0.3)) { message = nil }
            }
        }
    }
}

struct ToastOverlay: ViewModifier {
    @ObservedObject private var toast = Toast.shared

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let message = toast.message {
                Text(message)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(FP.text)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(Capsule().fill(FP.panel2))
                    .overlay(Capsule().strokeBorder(FP.border, lineWidth: 1))
                    .padding(.bottom, 64)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
    }
}

extension View {
    func toastOverlay() -> some View { modifier(ToastOverlay()) }
}
