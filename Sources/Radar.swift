import SwiftUI

private struct Blip: Identifiable { let id = UUID(); let angle: Double; let dist: Double; let label: String; var life: Double }
private let TAGS = ["presence","faint","moving","cold spot","echo","signal","watching","near","unknown"]

struct RadarView: View {
    @State private var blips: [Blip] = []
    @State private var spawnTimer: Timer? = nil

    var body: some View {
        VStack(spacing: 18) {
            Eyebrow(text: "Ghost Radar · proximity sweep")
            TimelineView(.animation) { timeline in
                let t = timeline.date.timeIntervalSinceReferenceDate
                let sweep = (t.truncatingRemainder(dividingBy: 2.6)) / 2.6 * 360
                Canvas { ctx, size in
                    let c = CGPoint(x: size.width/2, y: size.height/2)
                    let rad = min(size.width, size.height)/2 * 0.92
                    for f in [0.25, 0.5, 0.75, 1.0] {
                        let r = rad * f
                        ctx.stroke(Path(ellipseIn: CGRect(x: c.x-r, y: c.y-r, width: r*2, height: r*2)), with: .color(Ink.line), lineWidth: 1.5)
                    }
                    ctx.stroke(Path { $0.move(to: CGPoint(x: c.x-rad, y: c.y)); $0.addLine(to: CGPoint(x: c.x+rad, y: c.y)) }, with: .color(Ink.line), lineWidth: 1)
                    ctx.stroke(Path { $0.move(to: CGPoint(x: c.x, y: c.y-rad)); $0.addLine(to: CGPoint(x: c.x, y: c.y+rad)) }, with: .color(Ink.line), lineWidth: 1)
                    // sweep line
                    let a = sweep * .pi / 180
                    let end = CGPoint(x: c.x + cos(a)*rad, y: c.y + sin(a)*rad)
                    ctx.stroke(Path { $0.move(to: c); $0.addLine(to: end) }, with: .color(Ink.accent), lineWidth: 2)
                    // blips
                    for b in blips {
                        let ba = b.angle * .pi / 180
                        let p = CGPoint(x: c.x + cos(ba)*rad*b.dist, y: c.y + sin(ba)*rad*b.dist)
                        ctx.fill(Path(ellipseIn: CGRect(x: p.x-6, y: p.y-6, width: 12, height: 12)), with: .color(Ink.danger.opacity(b.life)))
                    }
                }
            }
            .aspectRatio(1, contentMode: .fit)
            Panel {
                Eyebrow(text: "detections")
                if blips.isEmpty { Text("scanning…").font(.mono(14)).foregroundColor(Ink.muted) }
                ForEach(blips.suffix(4)) { b in
                    Text("• \(b.label)  ·  \(Int(b.dist*10))m").font(.mono(14)).foregroundColor(Ink.text)
                }
            }
            Spacer()
            DisclaimerChip(text: "For entertainment. The blips and tags are generated at random.")
        }
        .padding(.horizontal, 18)
        .onAppear {
            spawnTimer = Timer.scheduledTimer(withTimeInterval: 0.1, repeats: true) { _ in
                for i in blips.indices { blips[i].life -= 0.012 }
                blips.removeAll { $0.life <= 0 }
                if blips.count < 5 && Double.random(in: 0...1) < 0.03 {
                    blips.append(Blip(angle: .random(in: 0...360), dist: .random(in: 0.25...0.95), label: TAGS.randomElement()!, life: 1))
                }
            }
        }
        .onDisappear { spawnTimer?.invalidate() }
    }
}
