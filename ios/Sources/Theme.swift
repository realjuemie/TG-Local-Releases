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
    static let gold = adaptive(0x865600,0xFFD467)
    static let member = adaptive(0x146396,0x84CEFF)
    static let spectrum:[Color] = {
        let stops = [(0.26,0.52,0.96),(0.61,0.35,0.96),(0.92,0.26,0.21),
                     (0.98,0.74,0.02),(0.20,0.66,0.33),(0.26,0.52,0.96)]
        return (0..<40).map { i -> Color in
            let a = stops[i/8], b = stops[i/8+1]
            let t = Double(i%8)/8
            let color = Color(red:a.0+(b.0-a.0)*t,green:a.1+(b.1-a.1)*t,blue:a.2+(b.2-a.2)*t)
            return color.opacity(min(1,Double(min(i+1,40-i))/6))
        }
    }()
}

private struct RainbowTrail: View {
    let paused: Bool
    let reduced: Bool
    var body: some View {
        TimelineView(.animation(minimumInterval:1.0/60,paused:paused || reduced)) { tick in
            Canvas { context, size in
                let rect = CGRect(origin:.zero,size:size).insetBy(dx:10,dy:10)
                guard rect.width > 0, rect.height > 0 else { return }
                let outline = Capsule().path(in:rect)
                let elapsed = tick.date.timeIntervalSinceReferenceDate
                let phase = reduced ? 0.12 : CGFloat(elapsed.truncatingRemainder(dividingBy:3.5)/3.5)
                let step:CGFloat = 0.18 / CGFloat(Ink.spectrum.count)
                // Trim by perimeter, so the beam travels at the same speed on straights and caps.
                context.drawLayer { glow in
                    glow.addFilter(.blur(radius:6))
                    drawTrail(&glow,outline: outline,phase: phase,step: step,width:4)
                }
                drawTrail(&context,outline: outline,phase: phase,step: step,width:1.8)
            }
        }.padding(-10).allowsHitTesting(false).accessibilityHidden(true)
    }
    private func drawTrail(_ context:inout GraphicsContext,outline:Path,phase:CGFloat,step:CGFloat,width:CGFloat) {
        for (index,color) in Ink.spectrum.enumerated() {
            let a = (phase + CGFloat(index)*step).truncatingRemainder(dividingBy:1)
            let b = a + step
            var segment = outline.trimmedPath(from:a,to:min(b,1))
            if b > 1 { segment.addPath(outline.trimmedPath(from:0,to:b-1)) }
            context.stroke(segment,with:.color(color),style:StrokeStyle(lineWidth:width,lineCap:.round))
        }
    }
}

struct DownloadAction: ButtonStyle {
    @Environment(\.isEnabled) private var enabled
    @Environment(\.accessibilityReduceMotion) private var reduced
    @Environment(\.scenePhase) private var phase
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.font(.system(size:16,weight:.semibold)).padding(.horizontal,24).padding(.vertical,12)
            .frame(maxWidth:.infinity,minHeight:54)
            .foregroundStyle(enabled ? Ink.ink : Ink.muted)
            .background {
                if enabled { Capsule().fill(.ultraThinMaterial) }
                else { Capsule().fill(Ink.well) }
            }
            .overlay { Capsule().stroke(Ink.muted.opacity(0.2),lineWidth:1) }
            .overlay {
                if enabled { RainbowTrail(paused:phase != .active,reduced:reduced) }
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
