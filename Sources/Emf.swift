import SwiftUI
import CoreMotion

final class MagModel: ObservableObject {
    private let mgr = CMMotionManager()
    @Published var raw: Double = 0
    @Published var baseline: Double = 45
    func start() {
        guard mgr.isMagnetometerAvailable else { return }
        mgr.magnetometerUpdateInterval = 0.1
        mgr.startMagnetometerUpdates(to: .main) { [weak self] data, _ in
            guard let self = self, let f = data?.magneticField else { return }
            let m = (f.x*f.x + f.y*f.y + f.z*f.z).squareRoot()
            self.raw = m
            self.baseline = min(self.baseline * 0.995 + m * 0.005, max(m, 20))
        }
    }
    func stop() { mgr.stopMagnetometerUpdates() }
}

struct EmfView: View {
    @StateObject private var mag = MagModel()
    @State private var history: [Double] = []

    private var level: Double { min(5, max(0, mag.raw - mag.baseline) / 12) }
    private var color: Color {
        if level > 3.6 { return Ink.danger }
        if level > 2 { return Ink.amber }
        if level > 0.7 { return Ink.accent }
        return Ink.accent.opacity(0.5)
    }

    var body: some View {
        VStack(spacing: 16) {
            Eyebrow(text: "EMF Meter · milligauss sim")
            Panel {
                Text(String(format: "%.1f", level))
                    .font(.mono(80, .bold)).foregroundColor(color)
                    .animation(.easeOut(duration: 0.2), value: level)
                Text("EMF LEVEL  (0–5)").font(.mono(12)).tracking(2).foregroundColor(Ink.muted)
                HStack(spacing: 6) {
                    ForEach(0..<5) { i in
                        RoundedRectangle(cornerRadius: 4)
                            .fill(level >= Double(i) + 0.5 ? color : Ink.surfaceHi)
                            .frame(height: 26)
                    }
                }.padding(.top, 14)
                HStack {
                    Text("raw \(Int(mag.raw)) µT").font(.mono(12)).foregroundColor(Ink.muted)
                    Spacer()
                    Text("base \(Int(mag.baseline)) µT").font(.mono(12)).foregroundColor(Ink.muted)
                }.padding(.top, 12)
            }
            Panel {
                Eyebrow(text: "live field")
                GeometryReader { geo in
                    Path { p in
                        guard history.count > 1 else { return }
                        let stepX = geo.size.width / CGFloat(max(history.count - 1, 1))
                        for (i, v) in history.enumerated() {
                            let pt = CGPoint(x: CGFloat(i) * stepX, y: geo.size.height - CGFloat(v / 5) * geo.size.height)
                            if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
                        }
                    }.stroke(Ink.accent, lineWidth: 2)
                }.frame(height: 80).padding(.top, 10)
            }
            Spacer()
            DisclaimerChip(text: "For entertainment. Uses the phone's magnetometer — it reacts to metal and magnets, not spirits.")
        }
        .padding(.horizontal, 18)
        .onAppear { mag.start() }
        .onDisappear { mag.stop() }
        .onReceive(mag.$raw) { _ in
            history.append(level)
            if history.count > 60 { history.removeFirst() }
        }
    }
}
