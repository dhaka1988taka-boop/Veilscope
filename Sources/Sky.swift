import SwiftUI
import CoreLocation

struct Plane: Identifiable { let id = UUID(); let call: String; let country: String; let altKm: Double; let heading: Double; let km: Double }

final class SkyModel: NSObject, ObservableObject, CLLocationManagerDelegate {
    @Published var loading = false
    @Published var issKm: Double? = nil
    @Published var issVisible = false
    @Published var planes: [Plane] = []
    @Published var error: String? = nil
    @Published var authorized = false
    private let mgr = CLLocationManager()

    override init() {
        super.init()
        mgr.delegate = self
        authorized = mgr.authorizationStatus == .authorizedWhenInUse || mgr.authorizationStatus == .authorizedAlways
    }

    func scan() {
        loading = true; error = nil
        if authorized { mgr.requestLocation() } else { mgr.requestWhenInUseAuthorization() }
    }

    func locationManagerDidChangeAuthorization(_ m: CLLocationManager) {
        authorized = m.authorizationStatus == .authorizedWhenInUse || m.authorizationStatus == .authorizedAlways
        if authorized && loading { m.requestLocation() }
    }

    func locationManager(_ m: CLLocationManager, didUpdateLocations locs: [CLLocation]) {
        guard let loc = locs.last else { return }
        Task { await fetch(lat: loc.coordinate.latitude, lon: loc.coordinate.longitude) }
    }

    func locationManager(_ m: CLLocationManager, didFailWithError e: Error) {
        DispatchQueue.main.async { self.loading = false; self.error = "Couldn't get your location. Turn on Location and try again." }
    }

    private func get(_ urlStr: String) async -> Data? {
        guard let url = URL(string: urlStr) else { return nil }
        var req = URLRequest(url: url); req.timeoutInterval = 10
        req.setValue("Veilscope/0.1", forHTTPHeaderField: "User-Agent")
        return try? await URLSession.shared.data(for: req).0
    }

    private func haversine(_ lat1: Double, _ lon1: Double, _ lat2: Double, _ lon2: Double) -> Double {
        let r = 6371.0, dLat = (lat2-lat1) * .pi/180, dLon = (lon2-lon1) * .pi/180
        let a = sin(dLat/2)*sin(dLat/2) + cos(lat1 * .pi/180)*cos(lat2 * .pi/180)*sin(dLon/2)*sin(dLon/2)
        return r * 2 * atan2(sqrt(a), sqrt(1-a))
    }

    private func fetch(lat: Double, lon: Double) async {
        var iss: Double? = nil; var vis = false
        if let d = await get("https://api.wheretheiss.at/v1/satellites/25544"),
           let o = try? JSONSerialization.jsonObject(with: d) as? [String: Any],
           let ilat = o["latitude"] as? Double, let ilon = o["longitude"] as? Double {
            iss = haversine(lat, lon, ilat, ilon); vis = (iss ?? 9999) < 1200
        }
        var list: [Plane] = []; var err: String? = nil
        let d = 0.6
        let url = "https://opensky-network.org/api/states/all?lamin=\(lat-d)&lomin=\(lon-d)&lamax=\(lat+d)&lomax=\(lon+d)"
        if let data = await get(url),
           let o = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
           let states = o["states"] as? [[Any]] {
            for s in states {
                guard s.count > 10, let plon = s[5] as? Double, let plat = s[6] as? Double else { continue }
                let call = (s[1] as? String ?? "").trimmingCharacters(in: .whitespaces)
                let country = s[2] as? String ?? ""
                let alt = (s[7] as? Double) ?? 0
                let track = (s[10] as? Double) ?? 0
                list.append(Plane(call: call, country: country, altKm: alt/1000, heading: track, km: haversine(lat, lon, plat, plon)))
            }
        } else {
            err = "Aircraft data is busy right now (the free sky service limits requests). The ISS reading is still live — try again in a minute."
        }
        list.sort { $0.km < $1.km }
        let top = Array(list.prefix(6))
        let fIss = iss, fVis = vis, fErr = err
        await MainActor.run {
            self.issKm = fIss; self.issVisible = fVis; self.planes = top; self.error = fErr; self.loading = false
        }
    }
}

struct SkyView: View {
    @StateObject private var m = SkyModel()
    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Eyebrow(text: "Sky Scanner · real data")
                Text("Point at a light in the sky — find out if it's a plane, a satellite, or the ISS.")
                    .font(.mono(12)).foregroundColor(Ink.muted).multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button(action: { m.scan() }) {
                    Text(m.loading ? "SCANNING…" : (m.authorized ? "SCAN THE SKY" : "ALLOW LOCATION & SCAN"))
                        .font(.mono(16, .bold)).foregroundColor(Ink.cyan)
                        .frame(maxWidth: .infinity).padding(.vertical, 18)
                        .background(Ink.cyan.opacity(0.12))
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(Ink.cyan, lineWidth: 1.5))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                }.disabled(m.loading)

                if let e = m.error {
                    Panel { Text(e).font(.mono(13)).foregroundColor(Ink.amber) }
                }
                if m.issKm != nil || !m.planes.isEmpty {
                    Panel {
                        Eyebrow(text: "International Space Station", color: Ink.cyan)
                        if let iss = m.issKm {
                            Text("\(Int(iss)) km away").font(.mono(22, .bold)).foregroundColor(Ink.text)
                            Text(m.issVisible ? "Close to overhead — if it's dark, look up!" : "Below the horizon right now.")
                                .font(.mono(13)).foregroundColor(m.issVisible ? Ink.accent : Ink.muted)
                        } else {
                            Text("ISS position unavailable").font(.mono(13)).foregroundColor(Ink.muted)
                        }
                    }
                    Panel {
                        Eyebrow(text: "Aircraft overhead", color: Ink.cyan)
                        if m.planes.isEmpty {
                            Text("No aircraft detected nearby. A light that isn't a plane or the ISS is worth a second look. 👀")
                                .font(.mono(13)).foregroundColor(Ink.muted)
                        }
                        ForEach(m.planes) { p in
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(p.call.isEmpty ? "unknown" : p.call).font(.mono(15, .bold)).foregroundColor(Ink.text)
                                    Text(p.country).font(.mono(11)).foregroundColor(Ink.muted)
                                }
                                Spacer()
                                VStack(alignment: .trailing) {
                                    Text("\(Int(p.km)) km").font(.mono(14)).foregroundColor(Ink.accent)
                                    Text("\(String(format: "%.1f", p.altKm)) km up").font(.mono(11)).foregroundColor(Ink.muted)
                                }
                            }.padding(.vertical, 6)
                        }
                    }
                }
                DisclaimerChip(text: "Live data: ISS from wheretheiss.at, aircraft from the OpenSky Network. Real positions, not simulated.")
            }
            .padding(.horizontal, 18).padding(.bottom, 16)
        }
    }
}
