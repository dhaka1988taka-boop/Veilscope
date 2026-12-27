import SwiftUI
import AVFoundation

final class EvpModel: ObservableObject {
    @Published var recording = false
    @Published var files: [URL] = []
    private var recorder: AVAudioRecorder?
    private var player: AVAudioPlayer?
    private var dir: URL {
        let d = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0].appendingPathComponent("evp")
        try? FileManager.default.createDirectory(at: d, withIntermediateDirectories: true)
        return d
    }
    func refresh() {
        files = ((try? FileManager.default.contentsOfDirectory(at: dir, includingPropertiesForKeys: nil)) ?? [])
            .filter { $0.pathExtension == "m4a" }.sorted { $0.lastPathComponent > $1.lastPathComponent }
    }
    func toggle() {
        if recording { stop() } else { start() }
    }
    private func start() {
        AVAudioSession.sharedInstance().requestRecordPermission { ok in
            guard ok else { return }
            DispatchQueue.main.async {
                try? AVAudioSession.sharedInstance().setCategory(.playAndRecord, options: .defaultToSpeaker)
                try? AVAudioSession.sharedInstance().setActive(true)
                let f = Date().formatted(.dateTime.month().day().hour().minute().second())
                    .replacingOccurrences(of: " ", with: "_").replacingOccurrences(of: ":", with: "")
                let url = self.dir.appendingPathComponent("EVP_\(f).m4a")
                let settings: [String: Any] = [
                    AVFormatIDKey: Int(kAudioFormatMPEG4AAC),
                    AVSampleRateKey: 44100, AVNumberOfChannelsKey: 1
                ]
                self.recorder = try? AVAudioRecorder(url: url, settings: settings)
                self.recorder?.record()
                self.recording = true
            }
        }
    }
    private func stop() {
        recorder?.stop(); recorder = nil; recording = false; refresh()
    }
    func play(_ url: URL) {
        player = try? AVAudioPlayer(contentsOf: url); player?.play()
    }
}

struct EvpView: View {
    @StateObject private var m = EvpModel()
    var body: some View {
        VStack(spacing: 20) {
            Eyebrow(text: "EVP Recorder · catch a voice")
            Button(action: { m.toggle() }) {
                Text(m.recording ? "◼ STOP" : "● REC")
                    .font(.mono(20, .bold)).foregroundColor(m.recording ? Ink.danger : Ink.accent)
                    .frame(width: 130, height: 130)
                    .background((m.recording ? Ink.danger : Ink.accent).opacity(0.18))
                    .clipShape(Circle())
                    .overlay(Circle().stroke(m.recording ? Ink.danger : Ink.accent, lineWidth: 2))
            }
            Panel {
                Eyebrow(text: "sessions")
                if m.files.isEmpty {
                    Text("no recordings yet — record, then listen back closely.").font(.mono(13)).foregroundColor(Ink.muted)
                }
                ForEach(m.files, id: \.self) { url in
                    Button(action: { m.play(url) }) {
                        HStack {
                            Text("▷").foregroundColor(Ink.accent)
                            Text(url.deletingPathExtension().lastPathComponent).font(.mono(14)).foregroundColor(Ink.text)
                            Spacer()
                        }.padding(.vertical, 8)
                    }
                }
            }
            Spacer()
            DisclaimerChip(text: "A real microphone recorder. Any 'voices' you hear are ordinary audio — interpret for fun.")
        }
        .padding(.horizontal, 18)
        .onAppear { m.refresh() }
    }
}
