import ComposeApp
import SwiftUI

@main
struct PranaApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
                .onOpenURL { url in
                    MainViewControllerKt.openGroupLink(url: url.absoluteString)
                }
        }
    }
}

/// Hosts the shared Compose UI; Compose handles safe-area insets itself, like edge-to-edge on Android.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
