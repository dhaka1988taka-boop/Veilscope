import SwiftUI

private enum VMode: String, CaseIterable { case thermal = "Thermal", night = "Night Vision", normal = "Normal" }

struct CameraView: View {
    @State private var mode: VMode = .thermal
    @StateObject private var cam = CameraController()

    var body: some View {
        VStack(spacing: 14) {
            Eyebrow(text: "Thermal / Night Vision · camera filter")
            ZStack {
                CameraGate(tint: Ink.cyan) {
                    ZStack {
                        CameraPreview(position: .back, controller: cam).ignoresSafeArea(edges: .horizontal)
                        overlay
                        // reticle
                        Circle().stroke(Ink.accent.opacity(0.6), lineWidth: 2).frame(width: 52, height: 52)
                        VStack {
                            HStack {
                                CameraControls(controller: cam, tint: Ink.cyan)
                                Spacer()
                            }
                            Spacer()
                        }
                        .padding(14)
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Ink.surface)
            .clipShape(RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Ink.line, lineWidth: 1))

            HStack(spacing: 10) {
                ForEach(VMode.allCases, id: \.self) { m in
                    let on = m == mode
                    Button(action: { mode = m }) {
                        Text(m.rawValue).font(.mono(12)).foregroundColor(on ? Ink.accent : Ink.muted)
                            .frame(maxWidth: .infinity).padding(.vertical, 12)
                            .background((on ? Ink.accent : Ink.line).opacity(on ? 0.18 : 0.0))
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(on ? Ink.accent : Ink.line, lineWidth: 1))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                }
            }
            DisclaimerChip(text: "A styled camera filter — not a real heat camera. Phones have no thermal sensor; this colors the normal view.")
        }
        .padding(.horizontal, 18).padding(.bottom, 12)
    }

    @ViewBuilder private var overlay: some View {
        switch mode {
        case .thermal:
            LinearGradient(colors: [Color.blue.opacity(0.55), Color.purple.opacity(0.4), Color.orange.opacity(0.5), Color.yellow.opacity(0.5)],
                           startPoint: .bottom, endPoint: .top)
                .blendMode(.overlay).allowsHitTesting(false)
        case .night:
            Color.green.opacity(0.45).blendMode(.multiply).allowsHitTesting(false)
        case .normal:
            Color.clear
        }
    }
}
