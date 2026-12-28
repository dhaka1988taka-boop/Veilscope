import SwiftUI
import AVFoundation

final class PreviewView: UIView {
    override class var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }
    var previewLayer: AVCaptureVideoPreviewLayer { layer as! AVCaptureVideoPreviewLayer }
}

/// Holds the live capture device and exposes zoom + torch so the UI can drive the
/// iPhone's real lenses (ultra-wide / wide / telephoto) and flashlight.
final class CameraController: ObservableObject {
    @Published var zoom: CGFloat = 1.0          // display multiplier relative to the 1× wide lens
    @Published var presets: [CGFloat] = [1.0]   // e.g. [0.5, 1, 2, 5]
    @Published var hasTorch = false
    @Published var torchOn = false

    fileprivate weak var device: AVCaptureDevice?
    private var baseFactor: CGFloat = 1.0        // device videoZoomFactor that equals 1× wide
    private var minFactor: CGFloat = 1.0
    private var maxFactor: CGFloat = 8.0
    private var pinchStart: CGFloat = 1.0

    func configure(device: AVCaptureDevice) {
        self.device = device
        let switches = device.virtualDeviceSwitchOverVideoZoomFactors.map { CGFloat(truncating: $0) }
        minFactor = device.minAvailableVideoZoomFactor
        maxFactor = min(device.maxAvailableVideoZoomFactor, 15.0)

        var p: [CGFloat] = []
        if switches.isEmpty {
            baseFactor = 1.0                     // single lens: 1× = factor 1
            p = [1.0]
            if maxFactor >= 2 { p.append(2.0) }
            if maxFactor >= 3 { p.append(3.0) }
        } else {
            baseFactor = switches.first ?? 1.0   // first switch-over = the 1× wide lens
            if minFactor < baseFactor { p.append(0.5) }       // ultra-wide present
            p.append(1.0)
            if maxFactor / baseFactor >= 2 { p.append(2.0) }
            if let last = switches.last, last / baseFactor >= 3 {
                p.append((last / baseFactor).rounded())        // telephoto top (e.g. 5×)
            } else if maxFactor / baseFactor >= 5 {
                p.append(5.0)
            }
        }
        presets = p
        hasTorch = device.hasTorch
        torchOn = false
        setZoom(1.0)
    }

    private func factor(_ display: CGFloat) -> CGFloat {
        min(max(display * baseFactor, minFactor), maxFactor)
    }
    private func display(_ factor: CGFloat) -> CGFloat { factor / baseFactor }

    private func apply(factor f: CGFloat) {
        guard let d = device else { return }
        if (try? d.lockForConfiguration()) != nil {
            d.videoZoomFactor = f
            d.unlockForConfiguration()
        }
        let shown = display(f)
        DispatchQueue.main.async { self.zoom = shown }
    }

    func setZoom(_ displayValue: CGFloat) { apply(factor: factor(displayValue)) }

    func pinchBegan() { pinchStart = device?.videoZoomFactor ?? baseFactor }
    func pinchChanged(_ scale: CGFloat) {
        let f = min(max(pinchStart * scale, minFactor), maxFactor)
        apply(factor: f)
    }

    func toggleTorch() {
        guard let d = device, d.hasTorch else { return }
        if (try? d.lockForConfiguration()) != nil {
            let want = !torchOn
            if want {
                try? d.setTorchModeOn(level: 1.0)
            } else {
                d.torchMode = .off
            }
            d.unlockForConfiguration()
            DispatchQueue.main.async { self.torchOn = want }
        }
    }
}

struct CameraPreview: UIViewRepresentable {
    var position: AVCaptureDevice.Position = .back
    var controller: CameraController

    static func bestDevice(_ position: AVCaptureDevice.Position) -> AVCaptureDevice? {
        if position == .back {
            let types: [AVCaptureDevice.DeviceType] = [.builtInTripleCamera,
                                                       .builtInDualWideCamera,
                                                       .builtInDualCamera,
                                                       .builtInWideAngleCamera]
            for t in types {
                if let d = AVCaptureDevice.default(t, for: .video, position: .back) { return d }
            }
        }
        return AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: position)
    }

    func makeUIView(context: Context) -> PreviewView {
        let view = PreviewView()
        view.backgroundColor = .black
        view.previewLayer.videoGravity = .resizeAspectFill
        context.coordinator.controller = controller

        let pinch = UIPinchGestureRecognizer(target: context.coordinator,
                                             action: #selector(Coordinator.pinch(_:)))
        view.addGestureRecognizer(pinch)

        let session = AVCaptureSession()
        context.coordinator.session = session
        let pos = position
        DispatchQueue.global(qos: .userInitiated).async {
            session.beginConfiguration()
            session.sessionPreset = .high
            if let device = CameraPreview.bestDevice(pos),
               let input = try? AVCaptureDeviceInput(device: device),
               session.canAddInput(input) {
                session.addInput(input)
                let c = controller
                DispatchQueue.main.async { c.configure(device: device) }
            }
            session.commitConfiguration()
            DispatchQueue.main.async { view.previewLayer.session = session }
            session.startRunning()
        }
        return view
    }

    func updateUIView(_ uiView: PreviewView, context: Context) {}
    func makeCoordinator() -> Coordinator { Coordinator() }

    static func dismantleUIView(_ uiView: PreviewView, coordinator: Coordinator) {
        coordinator.session?.stopRunning()
    }

    final class Coordinator {
        var session: AVCaptureSession?
        weak var controller: CameraController?
        @objc func pinch(_ g: UIPinchGestureRecognizer) {
            switch g.state {
            case .began: controller?.pinchBegan()
            case .changed: controller?.pinchChanged(g.scale)
            default: break
            }
        }
    }
}

/// Lens zoom presets + flashlight, drawn over the camera.
struct CameraControls: View {
    @ObservedObject var controller: CameraController
    var tint: Color = Ink.cyan

    private func label(_ p: CGFloat) -> String {
        p < 1 ? String(format: "%.1f×", p) : "\(Int(p))×"
    }

    var body: some View {
        HStack(spacing: 8) {
            ForEach(controller.presets, id: \.self) { p in
                let on = abs(controller.zoom - p) < 0.2
                Button(action: { controller.setZoom(p) }) {
                    Text(label(p)).font(.mono(12, .bold))
                        .foregroundColor(on ? Ink.bg : Ink.text)
                        .frame(minWidth: 38).padding(.vertical, 7)
                        .background(on ? tint : Ink.bg.opacity(0.62))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(tint.opacity(0.9), lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            }
            if controller.hasTorch {
                Button(action: { controller.toggleTorch() }) {
                    Text(controller.torchOn ? "🔦 ON" : "🔦").font(.mono(12, .bold))
                        .foregroundColor(controller.torchOn ? Ink.bg : Ink.amber)
                        .padding(.horizontal, 11).padding(.vertical, 7)
                        .background(controller.torchOn ? Ink.amber : Ink.bg.opacity(0.62))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(Ink.amber.opacity(0.9), lineWidth: 1))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            }
        }
    }
}

struct CameraGate<Content: View>: View {
    @State private var status = AVCaptureDevice.authorizationStatus(for: .video)
    let tint: Color
    @ViewBuilder var content: Content
    var body: some View {
        Group {
            if status == .authorized {
                content
            } else {
                VStack(spacing: 12) {
                    Text("📷").font(.system(size: 40))
                    Button(action: request) {
                        Text("ALLOW CAMERA").font(.mono(14, .bold)).foregroundColor(tint)
                            .padding(.horizontal, 20).padding(.vertical, 12)
                            .background(tint.opacity(0.14))
                            .overlay(RoundedRectangle(cornerRadius: 12).stroke(tint, lineWidth: 1))
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                }
            }
        }
    }
    private func request() {
        AVCaptureDevice.requestAccess(for: .video) { ok in
            DispatchQueue.main.async { status = ok ? .authorized : .denied }
        }
    }
}
