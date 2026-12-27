import SwiftUI

@main
struct VeilscopeApp: App {
    var body: some Scene {
        WindowGroup { ContentView().preferredColorScheme(.dark) }
    }
}

enum Tool: String, CaseIterable, Identifiable {
    case emf, spirit, radar, evp, camera, aura, sky
    var id: String { rawValue }
    var title: String {
        switch self {
        case .emf: return "EMF Meter"
        case .spirit: return "Spirit Box"
        case .radar: return "Ghost Radar"
        case .evp: return "EVP Recorder"
        case .camera: return "Night Vision"
        case .aura: return "Aura Cam"
        case .sky: return "Sky Scanner"
        }
    }
    var glyph: String {
        switch self {
        case .emf: return "~"; case .spirit: return "📻"; case .radar: return "◎"
        case .evp: return "●"; case .camera: return "👁"; case .aura: return "🔮"; case .sky: return "✦"
        }
    }
    var tag: String {
        switch self {
        case .emf: return "field strength"; case .spirit: return "word sweep"
        case .radar: return "proximity"; case .evp: return "voice capture"
        case .camera: return "thermal filter"; case .aura: return "biofield effect"; case .sky: return "real UFO check"
        }
    }
    var tint: Color {
        switch self {
        case .emf: return Ink.accent; case .spirit: return Ink.cyan; case .radar: return Ink.danger
        case .evp: return Ink.amber; case .camera: return Ink.violet; case .aura: return Ink.violet; case .sky: return Ink.cyan
        }
    }
}

struct ContentView: View {
    @State private var tool: Tool? = nil
    var body: some View {
        ZStack {
            Ink.bg.ignoresSafeArea()
            VStack(spacing: 0) {
                TopBar(tool: $tool)
                if let t = tool {
                    switch t {
                    case .emf: EmfView()
                    case .spirit: SpiritBoxView()
                    case .radar: RadarView()
                    case .evp: EvpView()
                    case .camera: CameraView()
                    case .aura: AuraView()
                    case .sky: SkyView()
                    }
                } else {
                    HomeView(onOpen: { tool = $0 })
                }
            }
        }
    }
}

struct TopBar: View {
    @Binding var tool: Tool?
    var body: some View {
        HStack {
            if let t = tool {
                Button(action: { tool = nil }) {
                    Text("‹ back").font(.mono(15)).foregroundColor(Ink.muted)
                }
                Spacer()
                Text(t.title.uppercased()).font(.mono(13)).tracking(2).foregroundColor(t.tint)
                Spacer()
                Text("").frame(width: 44)
            } else {
                VStack(alignment: .leading, spacing: 2) {
                    Text("VEILSCOPE").font(.mono(22, .bold)).tracking(4).foregroundColor(Ink.text)
                    Text("ghost · emf · spirit box · ufo").font(.mono(11)).tracking(1).foregroundColor(Ink.muted)
                }
                Spacer()
                Circle().fill(Ink.accent).frame(width: 10, height: 10)
            }
        }
        .padding(.horizontal, 18).padding(.vertical, 14)
    }
}

struct HomeView: View {
    let onOpen: (Tool) -> Void
    private let cols = [GridItem(.flexible(), spacing: 14), GridItem(.flexible(), spacing: 14)]
    var body: some View {
        VStack(spacing: 0) {
            ScrollView {
                LazyVGrid(columns: cols, spacing: 14) {
                    ForEach(Tool.allCases) { t in
                        Button(action: { onOpen(t) }) { ToolCard(t: t) }
                            .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 18).padding(.top, 6)
            }
            VStack(spacing: 10) {
                RoundedRectangle(cornerRadius: 12).fill(Ink.surface)
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(Ink.line, lineWidth: 1))
                    .overlay(Text("advertisement").font(.mono(11)).tracking(2).foregroundColor(Ink.muted.opacity(0.5)))
                    .frame(height: 56)
                Text("For entertainment only. Veilscope does not detect real ghosts, spirits or paranormal activity.")
                    .font(.mono(10)).foregroundColor(Ink.muted.opacity(0.7))
                    .multilineTextAlignment(.center)
            }
            .padding(.horizontal, 18).padding(.vertical, 12)
        }
    }
}

struct ToolCard: View {
    let t: Tool
    var body: some View {
        VStack(alignment: .leading) {
            Text(t.glyph).font(.system(size: 30)).foregroundColor(t.tint)
            Spacer()
            Text(t.title).font(.mono(16, .bold)).foregroundColor(Ink.text)
            Text(t.tag).font(.mono(11)).foregroundColor(Ink.muted)
        }
        .frame(maxWidth: .infinity, minHeight: 140, alignment: .topLeading)
        .padding(16)
        .background(Ink.surface)
        .overlay(RoundedRectangle(cornerRadius: 18).stroke(Ink.line, lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: 18))
    }
}
