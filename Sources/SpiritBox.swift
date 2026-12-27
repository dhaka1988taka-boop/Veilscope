import SwiftUI
import AVFoundation

private let WORDS = ["cold","behind","leave","seven","listen","here","mother","run","wait","door",
    "yes","no","help","water","name","child","find","stay","old","night","fire","below","window",
    "sorry","lost","near","follow","danger","light","home","open","quiet","hungry","angry","friend",
    "trapped","hide","whisper","shadow","come","attic","basement","mirror","grave","nine","hello","goodbye","awake"]

struct SpiritBoxView: View {
    @State private var scanning = false
    @State private var freq: Double = 88.1
    @State private var word = ""
    @State private var speak = true
    @State private var task: Task<Void, Never>? = nil
    private let synth = AVSpeechSynthesizer()

    var body: some View {
        VStack(spacing: 20) {
            Eyebrow(text: "Spirit Box · frequency sweep")
            Panel {
                Text(String(format: "%.1f MHz", freq))
                    .font(.mono(24, .bold)).foregroundColor(scanning ? Ink.cyan : Ink.muted)
                ZStack {
                    if scanning && !word.isEmpty {
                        Text(word.uppercased()).font(.mono(44, .bold)).foregroundColor(Ink.accent)
                    } else if !scanning {
                        Text("— idle —").font(.mono(18)).foregroundColor(Ink.muted)
                    }
                }.frame(maxWidth: .infinity, minHeight: 110)
            }
            Button(action: toggle) {
                Text(scanning ? "STOP" : "SCAN")
                    .font(.mono(20, .bold)).foregroundColor(scanning ? Ink.danger : Ink.accent)
                    .frame(width: 120, height: 120)
                    .background((scanning ? Ink.danger : Ink.accent).opacity(0.15))
                    .clipShape(Circle())
                    .overlay(Circle().stroke(scanning ? Ink.danger : Ink.accent, lineWidth: 2))
            }
            Button(action: { speak.toggle() }) {
                Text(speak ? "🔊 voice on" : "🔇 voice off").font(.mono(13)).foregroundColor(Ink.muted)
            }
            Spacer()
            DisclaimerChip(text: "For entertainment. Words are chosen at random from a word list — this is not real communication.")
        }
        .padding(.horizontal, 18)
        .onDisappear { task?.cancel(); scanning = false }
    }

    private func toggle() {
        scanning.toggle()
        if scanning {
            task = Task { await loop() }
        } else {
            task?.cancel()
        }
    }

    private func loop() async {
        while !Task.isCancelled && scanning {
            for _ in 0..<Int.random(in: 8...18) {
                freq += Double(Int.random(in: -4...4)) * 0.1
                if freq < 88 { freq = 108 }; if freq > 108 { freq = 88 }
                try? await Task.sleep(nanoseconds: 60_000_000)
                if Task.isCancelled { return }
            }
            if Double.random(in: 0...1) < 0.75 {
                let w = WORDS.randomElement()!
                await MainActor.run { word = w }
                if speak {
                    let u = AVSpeechUtterance(string: w)
                    u.voice = AVSpeechSynthesisVoice(language: "en-US")
                    synth.speak(u)
                }
                try? await Task.sleep(nanoseconds: UInt64.random(in: 700_000_000...1_500_000_000))
            }
        }
    }
}
