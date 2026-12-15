import SwiftUI
import AVKit

struct PlayerScreen: View {
    let job: Job
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ZStack(alignment:.topLeading) {
            Color.black.ignoresSafeArea()
            NativePlayer(job:job)
                .frame(maxWidth:.infinity,maxHeight:.infinity)
            // Keep the exit target inside the safe area, independent of AVKit's controls.
            Button { dismiss() } label: {
                Image(systemName:"xmark")
                    .font(.system(size:17,weight:.semibold))
                    .foregroundStyle(.white)
                    .frame(width:44,height:44)
                    .background(.black.opacity(0.68),in:Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("退出播放")
            .padding(.leading,16).padding(.top,8)
        }
        .preferredColorScheme(.dark)
        .accessibilityAction(.escape) { dismiss() }
    }
}

private struct NativePlayer: UIViewControllerRepresentable {
    let job: Job
    func makeUIViewController(context:Context) -> AVPlayerViewController {
        let controller = AVPlayerViewController()
        controller.videoGravity = .resizeAspect
        controller.showsPlaybackControls = true
        controller.allowsPictureInPicturePlayback = false
        controller.player = AVPlayer(url:job.url)
        controller.player?.play()
        return controller
    }
    func updateUIViewController(_ controller:AVPlayerViewController,context:Context) {}
    static func dismantleUIViewController(_ controller:AVPlayerViewController,coordinator:()) {
        controller.player?.pause()
        controller.player = nil
    }
}

struct ShareRequest: Identifiable {
    let id = UUID()
    let urls: [URL]
}

struct ShareSheet: UIViewControllerRepresentable {
    let urls: [URL]
    func makeUIViewController(context:Context) -> UIActivityViewController {
        UIActivityViewController(activityItems:urls,applicationActivities:nil)
    }
    func updateUIViewController(_ controller:UIActivityViewController,context:Context) {}
}
