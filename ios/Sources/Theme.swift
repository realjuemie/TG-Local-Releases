import SwiftUI

enum Ink {
    private static func adaptive(_ light: Int, _ dark: Int) -> Color {
        Color(uiColor: UIColor { traits in
            let rgb = traits.userInterfaceStyle == .dark ? dark : light
            return UIColor(red:CGFloat(rgb >> 16)/255, green:CGFloat((rgb >> 8) & 255)/255, blue:CGFloat(rgb & 255)/255, alpha:1)
        })
    }
    static let canvas = adaptive(0xF1F2F4,0x000000)
    static let paper = adaptive(0xFFFFFF,0x1C1C1E)
    static let ink = adaptive(0x111111,0xFFFFFF)
    static let inverse = adaptive(0xFFFFFF,0x111111)
    static let muted = adaptive(0x5F6368,0xB4B6BA)
    static let well = adaptive(0xE3E4E6,0x2C2C2E)
    static let margin:CGFloat = 16
    static let gap:CGFloat = 12
    static let card = RoundedRectangle(cornerRadius:22,style:.continuous)
    static let plate = RoundedRectangle(cornerRadius:24,style:.continuous)
    static let tile = RoundedRectangle(cornerRadius:20,style:.continuous)
    static let heading = Font.system(.title,design:.rounded,weight:.semibold)
    static let spectrum:[Color] = [.blue,.cyan,.mint,.yellow,.orange,.pink,.purple,.blue]
}

struct DownloadAction: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    @Environment(\.accessibilityReduceMotion) private var reduced
    @Environment(\.scenePhase) private var phase
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.headline).padding(.horizontal,18).padding(.vertical,12)
            .frame(maxWidth:.infinity,minHeight:54)
            .foregroundStyle(enabled ? Ink.inverse : Ink.muted)
            .background(enabled ? Ink.ink : Ink.well,in:Capsule())
            .overlay {
                if enabled {
                    TimelineView(.animation(minimumInterval:1.0/60,paused:reduced || phase != .active)) { tick in
                        let t = reduced ? 0 : tick.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy:2.75)/2.75
                        let band = AngularGradient(colors:Ink.spectrum,center:.center,angle:.degrees(t*360))
                        Capsule().strokeBorder(band,lineWidth:2.4)
                            .background { Capsule().stroke(band,lineWidth:5).blur(radius:7).opacity(0.52) }
                    }.allowsHitTesting(false)
                }
            }
            .contentShape(Capsule())
            .scaleEffect(configuration.isPressed && !reduced ? 0.97 : 1)
            .opacity(configuration.isPressed ? 0.85 : 1)
            .animation(.easeOut(duration:0.12),value:configuration.isPressed)
            .animation(.easeOut(duration:0.18),value:enabled)
    }
}

extension View {
    func rhythm() -> some View {
        contentMargins(.horizontal,Ink.margin,for:.scrollContent)
            .contentMargins(.top,12,for:.scrollContent)
    }
}
