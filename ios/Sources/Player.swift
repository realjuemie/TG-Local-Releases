import SwiftUI
import AVKit

struct PlayerScreen: View {
    let job: Job
    @Environment(\.dismiss) var dismiss
    @Environment(\.scenePhase) var phase
    @State private var player = AVPlayer()
    @State private var visible = true
    @State private var speed: Float = 1
    @State private var position = 0.0
    @State private var duration = 0.0
    @State private var scrub: Double?
    @State private var boost = false
    @State private var locked = false
    @State private var fill = false
    @State private var playing = true
    @State private var landscape = false
    @State private var expanded = false
    func play() { player.playImmediately(atRate:speed); playing = true }
    func toggle() { if playing { player.pause(); playing = false } else { if position >= duration && duration > 0 { seek(0) }; play() } }
    func seek(_ time:Double) {
        position = min(duration,max(0,time))
        player.seek(to:CMTime(seconds:position,preferredTimescale:600))
    }
    func time(_ s:Double) -> String { String(format:"%02d:%02d",Int(s)/60,Int(s)%60) }
    var body: some View {
        GeometryReader { geo in
            ZStack {
                Color.black.ignoresSafeArea()
                PlayerLayer(player:player,fill:fill).ignoresSafeArea().allowsHitTesting(false)
                Color.clear.contentShape(Rectangle())
                    .onTapGesture(count:2) { point in
                        guard !locked else { return }
                        if point.x < geo.size.width/3 { seek(position-10) }
                        else if point.x > geo.size.width*2/3 { seek(position+10) }
                        else { toggle() }
                    }
                    .onTapGesture { visible.toggle() }
                    .gesture(DragGesture(minimumDistance:12).onChanged { value in
                        guard !locked, !boost, abs(value.translation.width) > abs(value.translation.height) else { return }
                        scrub = min(duration,max(0,position+Double(value.translation.width/geo.size.width)*min(duration,120)))
                    }.onEnded { _ in if let scrub { seek(scrub) }; scrub = nil })
                    .simultaneousGesture(LongPressGesture(minimumDuration:0.4).onEnded { _ in
                        if !locked && playing && scrub == nil { boost = true; player.rate = 2 }
                    }.sequenced(before:DragGesture(minimumDistance:0)).onEnded { _ in restore() })
                if boost {
                    VStack { Text("2× 加速中").font(.caption.bold()).padding(10).glassPanel(20); Spacer() }
                } else if let scrub { Text(time(scrub)+" / "+time(duration)).padding().glassPanel() }
                else if visible {
                    VStack {
                        HStack {
                            Button { dismiss() } label: { Image(systemName:"chevron.down") }.disabled(locked)
                            Text(job.media.title).lineLimit(1).font(.subheadline)
                            Spacer()
                            Button { locked.toggle() } label: { Image(systemName:locked ? "lock.fill":"lock.open") }
                        }.padding().glassPanel()
                        Spacer()
                        if !locked { controls }
                    }.padding(12)
                }
            }
        }.preferredColorScheme(.dark).tint(.white).statusBarHidden(expanded)
        .task {
            let item = AVPlayerItem(url:job.url)
            player.replaceCurrentItem(with:item); play()
            while !Task.isCancelled {
                if item.duration.seconds.isFinite { duration = max(0,item.duration.seconds) }
                if item.presentationSize.width > 0 { landscape = item.presentationSize.width > item.presentationSize.height }
                if scrub == nil && player.currentTime().seconds.isFinite { position = player.currentTime().seconds }
                if item.status == .failed { playing = false; visible = true; break }
                if duration > 0 && position >= duration - 0.05 && player.rate == 0 { playing = false; visible = true }
                do { try await Task.sleep(for:.milliseconds(250)) } catch { break }
            }
        }
        .onChange(of:phase) { _,p in if p != .active { restore(); player.pause(); playing = false } }
        .onDisappear { player.pause(); if expanded { rotate(.portrait) } }
    }
    var controls: some View {
        VStack(spacing:10) {
            HStack { Text(time(scrub ?? position)); Spacer(); Text(time(duration)) }.font(.caption.monospacedDigit())
            Slider(value:Binding(get:{scrub ?? position},set:{scrub = $0}),in:0...max(duration,1),onEditingChanged:{ editing in
                if !editing, let target = scrub { seek(target); scrub = nil }
            })
            HStack {
                Button { seek(position-10) } label: { Image(systemName:"gobackward.10") }
                Spacer(); Button { toggle() } label: { Image(systemName:playing ? "pause.fill":"play.fill") }
                Spacer(); Button { seek(position+10) } label: { Image(systemName:"goforward.10") }
                Spacer()
                Menu {
                    ForEach([0.5,0.75,1,1.25,1.5,2] as [Float],id:\.self) { rate in
                        Button("\(rate.formatted())×") { speed = rate; if playing { play() } }
                    }
                    Button(player.isMuted ? "取消静音" : "静音") { player.isMuted.toggle() }
                } label: { Text("\(speed.formatted())×").font(.subheadline.bold()) }
                Spacer(); Button { fill.toggle() } label: { Image(systemName:fill ? "rectangle.compress.vertical":"rectangle.expand.vertical") }
                Spacer(); Button { expanded.toggle(); rotate(expanded && landscape ? .landscape : .portrait) } label: { Image(systemName:expanded ? "arrow.down.right.and.arrow.up.left":"arrow.up.left.and.arrow.down.right") }
            }.font(.title3)
        }.padding().glassPanel()
    }
    func restore() { if boost { boost = false; if playing { player.rate = speed } } }
    func rotate(_ mask:UIInterfaceOrientationMask) {
        (UIApplication.shared.connectedScenes.first as? UIWindowScene)?.requestGeometryUpdate(.iOS(interfaceOrientations:mask))
    }
}
private final class VideoSurface: UIView {
    override class var layerClass: AnyClass { AVPlayerLayer.self }
}
private struct PlayerLayer: UIViewRepresentable {
    let player: AVPlayer
    let fill: Bool
    func makeUIView(context:Context) -> VideoSurface { VideoSurface() }
    func updateUIView(_ view:VideoSurface,context:Context) {
        let layer = view.layer as? AVPlayerLayer
        layer?.player = player; layer?.videoGravity = fill ? .resizeAspectFill : .resizeAspect
    }
}
