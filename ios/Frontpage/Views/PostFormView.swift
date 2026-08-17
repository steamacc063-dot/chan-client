import SwiftUI
import PhotosUI

/// New thread (resto == nil) or reply form, posting the classic yotsuba way.
struct PostFormView: View {
    let board: String
    let resto: Int?
    var quoted: Int? = nil
    let onPosted: () -> Void

    @EnvironmentObject private var sites: SiteStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var subject = ""
    @State private var comment = ""
    @State private var pickerItem: PhotosPickerItem?
    @State private var imageData: Data?
    @State private var sending = false
    @State private var errorMessage: String?

    private var canSubmit: Bool {
        if sending { return false }
        // New threads need an image on most boards; replies need text or image.
        if resto == nil { return imageData != nil }
        return !comment.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || imageData != nil
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Anonymous", text: $name)
                } header: {
                    Text("Name")
                }
                .listRowBackground(FP.panel)
                if resto == nil {
                    Section("Subject") {
                        TextField("Optional", text: $subject)
                    }
                    .listRowBackground(FP.panel)
                }
                Section("Comment") {
                    TextEditor(text: $comment)
                        .frame(minHeight: 120)
                        .scrollContentBackground(.hidden)
                }
                .listRowBackground(FP.panel)
                Section {
                    PhotosPicker(selection: $pickerItem, matching: .images) {
                        Label(
                            imageData == nil ? "Attach image" : "Image attached (\((imageData!.count) / 1024) KB)",
                            systemImage: imageData == nil ? "photo" : "checkmark.circle.fill"
                        )
                    }
                    if imageData != nil {
                        Button("Remove image", role: .destructive) {
                            imageData = nil
                            pickerItem = nil
                        }
                    }
                } footer: {
                    if resto == nil {
                        Text("New threads require an image.")
                    }
                }
                .listRowBackground(FP.panel)
                if let errorMessage {
                    Section { Text(errorMessage).foregroundStyle(FP.upvote) }
                        .listRowBackground(FP.panel)
                }
            }
            .scrollContentBackground(.hidden)
            .background(FP.bg)
            .navigationTitle(resto == nil ? "New thread /\(board)/" : "Reply to /\(board)/\(resto!)")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Post") { submit() }.disabled(!canSubmit)
                }
            }
            .onAppear {
                if let quoted, comment.isEmpty {
                    comment = ">>\(quoted)\n"
                }
            }
            .onChange(of: pickerItem) {
                Task { imageData = await jpegData(from: pickerItem) }
            }
        }
    }

    /// Re-encode the picked photo as JPEG. iPhones store HEIC, which the
    /// yotsuba engine's getimagesize() can't read — sending raw HEIC bytes is
    /// what caused "unsupported file type". Downscale to stay under the 4MB cap.
    private func jpegData(from item: PhotosPickerItem?) async -> Data? {
        guard let item,
              let raw = try? await item.loadTransferable(type: Data.self),
              let image = UIImage(data: raw)
        else { return nil }
        let maxDimension: CGFloat = 2048
        let largest = max(image.size.width, image.size.height)
        let scaled: UIImage
        if largest > maxDimension {
            let factor = maxDimension / largest
            let size = CGSize(width: image.size.width * factor, height: image.size.height * factor)
            let renderer = UIGraphicsImageRenderer(size: size)
            scaled = renderer.image { _ in image.draw(in: CGRect(origin: .zero, size: size)) }
        } else {
            scaled = image
        }
        return scaled.jpegData(compressionQuality: 0.85)
    }

    private func submit() {
        sending = true
        Task {
            defer { sending = false }
            do {
                try await ChanAPI.shared.post(
                    to: sites.current,
                    board: board,
                    resto: resto,
                    name: name,
                    subject: subject,
                    comment: comment,
                    imageData: imageData,
                    imageName: "image.jpg"
                )
                Haptics.success()
                onPosted()
                dismiss()
            } catch {
                Haptics.error()
                errorMessage = error.localizedDescription
            }
        }
    }
}
