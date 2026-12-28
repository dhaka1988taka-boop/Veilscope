import SwiftUI
import AVFoundation

private struct AuraReading { let name: String; let color: Color; let meaning: String }
private let AURAS: [AuraReading] = [
    .init(name: "Violet", color: Ink.violet, meaning: "intuition, vision, a seeker's mind"),
    .init(name: "Indigo", color: Color(red: 0.36, green: 0.42, blue: 1.0), meaning: "deep calm and quiet wisdom"),
    .init(name: "Emerald", color: Ink.accent, meaning: "healing, growth, a giving heart"),
    .init(name: "Gold", color: Ink.amber, meaning: "warmth, confidence, good fortune"),
    .init(name: "Crimson", color: Ink.danger, meaning: "passion, energy, strong will"),
    .init(name: "Cyan", color: Ink.cyan, meaning: "clarity, honesty, free spirit"),
    .init(name: "Silver", color: Color(red: 0.84, green: 0.88, blue: 0.92), meaning: "a sensitive soul, open to the unseen")
]

struct AuraView: View {
    @State private var reading: AuraReading? = nil
    @State private var anomaly = false
    @State private var position: AVCaptureDevice.Position = .front
    @StateObject private var cam = CameraController()

    var body: some View {
        VStack(spacing: 14) {
            Eyebrow(text: "Aura Cam · biofield effect")
            ZStack(alignment: .bottom) {
                CameraGate(tint: Ink.violet) {
                    ZStack {
                        CameraPreview(position: position, controller: cam).id(position).ignoresSafeArea(edges: .horizontal)
                        TimelineView(.animation) { timeline in
                            let t = timeline.date.timeIntervalSinceReferenceDate
                            let breathe = 0.85 + 0.25 * (0.5 + 0.5 * sin(t * 1.4))
                            Canvas { ctx, size in
                                let c = CGPoint(x: size.width/2, y: size.height*0.42)
                                let r = min(size.width, size.height) * 0.55 * breathe
                                let hues: [Color] = [Ink.violet, Ink.cyan, Ink.accent]
                                for (k, hue) in hues.enumerated() {
                                    let off = CGPoint(x: c.x + cos(t + Double(k)) * 30, y: c.y + sin(t + Double(k)) * 30)
                                    let rect = CGRect(x: off.x - r, y: off.y - r, width: r*2, height: r*2)
                                    ctx.fill(Path(ellipseIn: rect), with: .radialGradient(
                                        Gradient(colors: [hue.opacity(0.0), hue.opacity(0.18), .clear]),
                                        center: off, startRadius: 0, endRadius: r))
                                }
                                if anomaly {
                                    let sx = size.width*0.82, sy = size.height*0.2
                                    ctx.fill(Path(ellipseIn: CGRect(x: sx-14, y: sy-14, width: 28, height: 28)), with: .color(.black.opacity(0.33)))
                                    ctx.fill(Path(roundedRect: CGRect(x: sx-13, y: sy+12, width: 26, height: 46), cornerRadius: 9), with: .color(.black.opacity(0.3)))
                                }
                            }.allowsHitTesting(false)
                        }
                    }
                }
                VStack {
                    HStack(alignment: .top) {
                        CameraControls(controller: cam, tint: Ink.violet)
                        Spacer()
                        Button(action: { position = (position == .front ? .back : .front) }) {
                            Text(position == .front ? "⟲ FRONT" : "⟲ BACK")
                                .font(.mono(12, .bold)).foregroundColor(Ink.text)
                                .padding(.horizontal, 12).padding(.vertical, 8)
                                .background(Ink.bg.opacity(0.7))
                                .overlay(RoundedRectangle(cornerRadius: 10).stroke(Ink.violet, lineWidth: 1))
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                        }
                    }
                    Spacer()
                }
                .padding(14)
                if let a = reading {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("\(a.name) aura").font(.mono(20, .bold)).foregroundColor(a.color)
                        Text(a.meaning).font(.mono(13)).foregroundColor(Ink.text)
                        if anomaly {
                            Text("✦ a faint figure lingers at the edge of the frame…").font(.mono(12)).foregroundColor(Ink.danger)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
                    .background(Ink.bg.opacity(0.82))
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(a.color, lineWidth: 1))
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                    .padding(14)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(Ink.surface)
            .clipShape(RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Ink.line, lineWidth: 1))

            Button(action: capture) {
                Text("✦ CAPTURE AURA READING").font(.mono(15, .bold)).foregroundColor(Ink.violet)
                    .frame(maxWidth: .infinity).padding(.vertical, 16)
                    .background(Ink.violet.opacity(0.16))
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Ink.violet, lineWidth: 1.5))
                    .clipShape(RoundedRectangle(cornerRadius: 14))
            }
            DisclaimerChip(text: "For entertainment. Auras can't be measured by a phone — the colors and readings are a fun effect.")
        }
        .padding(.horizontal, 18).padding(.bottom, 12)
    }

    private func capture() {
        reading = AURAS.randomElement()
        anomaly = Double.random(in: 0...1) < 0.18
    }
}
