import SwiftUI
import AVFoundation

final class PreviewView: UIView {
    override class var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }
    var previewLayer: AVCaptureVideoPreviewLayer { layer as! AVCaptureVideoPreviewLayer }
}

struct CameraPreview: UIViewRepresentable {
    var position: AVCaptureDevice.Position = .back

    func makeUIView(context: Context) -> PreviewView {
        let view = PreviewView()
        view.backgroundColor = .black
        view.previewLayer.videoGravity = .resizeAspectFill
        let session = AVCaptureSession()
        context.coordinator.session = session
        DispatchQueue.global(qos: .userInitiated).async {
            session.beginConfiguration()
            session.sessionPreset = .high
            if let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: position),
               let input = try? AVCaptureDeviceInput(device: device),
               session.canAddInput(input) {
                session.addInput(input)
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

    final class Coordinator { var session: AVCaptureSession? }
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
