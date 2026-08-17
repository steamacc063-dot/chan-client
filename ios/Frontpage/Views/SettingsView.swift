import SwiftUI

struct SettingsView: View {
    @EnvironmentObject private var sites: SiteStore
    @EnvironmentObject private var watched: WatchedStore
    @State private var showAddSite = false
    @State private var showResetConfirm = false

    var body: some View {
        Form {
            Section {
                ForEach(sites.sites) { site in
                    HStack {
                        SiteLogo(site: site, size: 30)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(site.name).foregroundStyle(FP.text)
                            Text(site.apiBase)
                                .font(.system(size: 11, design: .monospaced))
                                .foregroundStyle(FP.meta)
                        }
                        Spacer()
                        if site.canPost {
                            Text("posting")
                                .font(.system(size: 10, weight: .bold))
                                .foregroundStyle(FP.greentext)
                        }
                        if site.id == sites.currentId {
                            Image(systemName: "checkmark").foregroundStyle(FP.blue)
                        }
                    }
                    .contentShape(Rectangle())
                    .onTapGesture {
                        Haptics.tap()
                        sites.currentId = site.id
                    }
                    .swipeActions {
                        if site.id.hasPrefix("custom-") {
                            Button(role: .destructive) {
                                sites.removeCustom(site)
                            } label: {
                                Label("Delete", systemImage: "trash")
                            }
                        }
                    }
                }
                Button {
                    showAddSite = true
                } label: {
                    Label("Add site", systemImage: "plus")
                }
            } header: {
                Text("Sites")
            } footer: {
                Text("Any imageboard exposing the 4chan JSON API works (boards.json, catalog.json, thread JSON).")
            }
            .listRowBackground(FP.panel)

            Section("Appearance") {
                ThemePicker()
            }
            .listRowBackground(FP.panel)

            Section {
                Button(role: .destructive) {
                    showResetConfirm = true
                } label: {
                    Label("Reset", systemImage: "arrow.counterclockwise")
                }
            } footer: {
                Text("Removes custom sites, watched threads, and puts the theme and site back to their defaults.")
            }
            .listRowBackground(FP.panel)
        }
        .scrollContentBackground(.hidden)
        .background(FP.bg)
        .navigationTitle("Settings")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $showAddSite) { AddSiteView() }
        .confirmationDialog(
            "Reset all settings?", isPresented: $showResetConfirm, titleVisibility: .visible
        ) {
            Button("Reset", role: .destructive) {
                Haptics.success()
                sites.reset()
                watched.reset()
                ThemeManager.shared.reset()
            }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This removes custom sites and watched threads, and resets the theme.")
        }
    }
}

/// Add a custom 4chan-API-compatible site (8chan-style clones, self-hosts).
private struct AddSiteView: View {
    @EnvironmentObject private var sites: SiteStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var base = ""
    @State private var style: MediaStyle = .subdir
    @State private var canPost = false

    private var canAdd: Bool {
        !name.trimmingCharacters(in: .whitespaces).isEmpty && base.hasPrefix("http")
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Name") {
                    TextField("My chan", text: $name)
                }
                .listRowBackground(FP.panel)
                Section {
                    TextField("https://example.org", text: $base)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .keyboardType(.URL)
                } header: {
                    Text("Base URL")
                } footer: {
                    Text("Where boards.json lives. Media style: \"subdir\" = /static/{board}/src (86chan-like), \"cdn\" = separate image host paths (4chan-like).")
                }
                .listRowBackground(FP.panel)
                Section("Media style") {
                    Picker("Style", selection: $style) {
                        Text("subdir").tag(MediaStyle.subdir)
                        Text("cdn").tag(MediaStyle.cdn)
                    }
                    .pickerStyle(.segmented)
                }
                .listRowBackground(FP.panel)
                Section {
                    Toggle("Allows posting (yotsuba form)", isOn: $canPost)
                }
                .listRowBackground(FP.panel)
            }
            .scrollContentBackground(.hidden)
            .background(FP.bg)
            .navigationTitle("Add site")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Add") {
                        Haptics.success()
                        sites.addCustom(name: name, base: base, style: style, canPost: canPost)
                        dismiss()
                    }
                    .disabled(!canAdd)
                }
            }
        }
    }
}

/// Swatch grid for the app theme (kept from the frontpage client — the chan
/// presets like Yotsuba/Futaba/Tomorrow are the natural fit here). Also used
/// by the first-launch SetupView.
struct ThemePicker: View {
    @ObservedObject private var theme = ThemeManager.shared
    private let columns = [GridItem(.adaptive(minimum: 64), spacing: 12)]

    var body: some View {
        LazyVGrid(columns: columns, spacing: 14) {
            ForEach(ThemeCatalog.options) { option in
                VStack(spacing: 5) {
                    ZStack {
                        Circle()
                            .fill(option.swatch)
                            .frame(width: 46, height: 46)
                            .overlay(Circle().strokeBorder(FP.border, lineWidth: 1))
                        if theme.themeBg == option.id {
                            Circle().strokeBorder(FP.blue, lineWidth: 3).frame(width: 52, height: 52)
                        }
                    }
                    .frame(height: 54)
                    Text(option.title)
                        .font(.system(size: 11, weight: .medium))
                        .foregroundStyle(FP.muted)
                }
                .contentShape(Rectangle())
                .onTapGesture {
                    Haptics.tap()
                    withAnimation(.snappy) { theme.set(option.id) }
                }
            }
        }
        .padding(.vertical, 6)
    }
}
