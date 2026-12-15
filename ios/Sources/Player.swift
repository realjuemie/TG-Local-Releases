import SwiftUI
import AVKit

struct PlayerScreen: UIViewControllerRepresentable {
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
