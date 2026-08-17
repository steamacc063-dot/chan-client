import SwiftUI

/// Fullscreen media view: pinch to zoom, double-tap to toggle, drag down to
/// dismiss when unzoomed. Presented from post images.
struct ImageViewer: View {
    let url: String

    @Environment(\.dismiss) private var dismiss
    @State private var zoom: CGFloat = 1
    @GestureState private var pinch: CGFloat = 1
    @State private var dragOffset: CGSize = .zero

    var body: some View {
        ZStack {
            Color.black.ignoresSafeArea()
            RemoteImage(url: url)
                .scaledToFit()
                .scaleEffect(zoom * pinch)
                .offset(dragOffset)
                .gesture(pinchGesture)
                .simultaneousGesture(dragGesture)
                .onTapGesture(count: 2) {
                    Haptics.tap()
                    withAnimation(.snappy) { zoom = zoom > 1 ? 1 : 2.5 }
                }
        }
        .overlay(alignment: .topTrailing) {
            Button {
                dismiss()
            } label: {
                Image(systemName: "xmark.circle.fill")
                    .font(.system(size: 28))
                    .foregroundStyle(FP.muted)
                    .padding(14)
            }
        }
        .statusBarHidden()
    }

    private var pinchGesture: some Gesture {
        MagnifyGesture()
            .updating($pinch) { value, state, _ in
                state = value.magnification
            }
            .onEnded { value in
                zoom = min(max(zoom * value.magnification, 1), 5)
            }
    }

    private var dragGesture: some Gesture {
        DragGesture()
            .onChanged { value in
                guard zoom <= 1 else { return }
                dragOffset = value.translation
            }
            .onEnded { value in
                guard zoom <= 1 else { return }
                if abs(value.translation.height) > 120 {
                    dismiss()
                } else {
                    withAnimation(.snappy) { dragOffset = .zero }
                }
            }
    }
}
