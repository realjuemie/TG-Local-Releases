import SwiftUI
import AVKit

// Present AVKit itself, not a SwiftUI full-screen cover containing an inline player.
struct PlaybackHost: UIViewControllerRepresentable {
    @Binding var video: Job?

    func makeUIViewController(context:Context) -> Presenter { Presenter() }
    func updateUIViewController(_ host:Presenter,context:Context) {
        host.request = $video
        host.schedule()
    }
    static func dismantleUIViewController(_ host:Presenter,coordinator:()) {
        host.request = nil
        host.stop()
    }

    final class Presenter: UIViewController, AVPlayerViewControllerDelegate {
        var request: Binding<Job?>?
        private var current: AVPlayerViewController?
        private var pending: Task<Void,Never>?

        override func viewDidAppear(_ animated:Bool) {
            super.viewDidAppear(animated)
            // Called after AVKit's own Done button or an interactive dismissal.
            if let current, current.presentingViewController == nil {
                current.player?.pause()
                current.player = nil
                self.current = nil
                request?.wrappedValue = nil
            }
            schedule()
        }

        func playerViewController(_ playerViewController: AVPlayerViewController,
                                  willEndFullScreenPresentationWithAnimationCoordinator coordinator: UIViewControllerTransitionCoordinator) {
            coordinator.animate(alongsideTransition:nil) { [weak self] context in
                guard !context.isCancelled, let self, self.current === playerViewController else { return }
                playerViewController.player?.pause()
                playerViewController.player = nil
                self.current = nil
                self.request?.wrappedValue = nil
            }
        }

        func stop() {
            pending?.cancel()
            pending = nil
            current?.player?.pause()
            current?.player = nil
            current?.dismiss(animated:false)
            current = nil
        }

        func schedule() {
            guard request?.wrappedValue != nil else {
                if current != nil || pending != nil { stop() }
                return
            }
            guard current == nil, pending == nil else { return }
            pending = Task { @MainActor [weak self] in
                // A playback-choice dialog may still be animating out.
                while !Task.isCancelled, let self, let job = self.request?.wrappedValue {
                    if let root = self.view.window?.rootViewController,
                       root.presentedViewController == nil, root.transitionCoordinator == nil {
                        let player = AVPlayerViewController()
                        player.modalPresentationStyle = .fullScreen
                        player.delegate = self
                        player.allowsPictureInPicturePlayback = false
                        player.player = AVPlayer(url:job.url)
                        self.current = player
                        self.pending = nil
                        root.present(player,animated:true) { [weak player] in player?.player?.play() }
                        return
                    }
                    try? await Task.sleep(for:.milliseconds(100))
                }
                self?.pending = nil
            }
        }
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
