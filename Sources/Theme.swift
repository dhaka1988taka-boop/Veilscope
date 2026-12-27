import SwiftUI

enum Ink {
    static let bg = Color(red: 0.02, green: 0.024, blue: 0.04)
    static let surface = Color(red: 0.047, green: 0.059, blue: 0.086)
    static let surfaceHi = Color(red: 0.082, green: 0.102, blue: 0.149)
    static let line = Color(red: 0.137, green: 0.169, blue: 0.227)
    static let accent = Color(red: 0.224, green: 1.0, blue: 0.533)
    static let cyan = Color(red: 0.208, green: 0.878, blue: 1.0)
    static let danger = Color(red: 1.0, green: 0.275, blue: 0.376)
    static let amber = Color(red: 1.0, green: 0.761, blue: 0.294)
    static let violet = Color(red: 0.608, green: 0.361, blue: 1.0)
    static let text = Color(red: 0.902, green: 0.941, blue: 0.918)
    static let muted = Color(red: 0.486, green: 0.541, blue: 0.51)
}

extension Font {
    static func mono(_ size: CGFloat, _ weight: Font.Weight = .regular) -> Font {
        .system(size: size, weight: weight, design: .monospaced)
    }
}

struct Panel<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: 0) { content }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(18)
            .background(Ink.surface)
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Ink.line, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 18))
    }
}

struct Eyebrow: View {
    let text: String
    var color: Color = Ink.muted
    var body: some View {
        Text(text.uppercased())
            .font(.mono(11, .medium))
            .tracking(3)
            .foregroundColor(color)
    }
}

struct DisclaimerChip: View {
    let text: String
    var body: some View {
        Text(text)
            .font(.mono(10))
            .foregroundColor(Ink.muted)
            .padding(.horizontal, 10).padding(.vertical, 6)
            .background(Ink.surfaceHi)
            .overlay(RoundedRectangle(cornerRadius: 8).stroke(Ink.line, lineWidth: 1))
            .clipShape(RoundedRectangle(cornerRadius: 8))
            .multilineTextAlignment(.center)
    }
}
