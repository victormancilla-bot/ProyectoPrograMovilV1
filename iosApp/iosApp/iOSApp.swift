import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Q07: "Cómo funciona" se muestra con una pantalla nativa SwiftUI dentro de la app Compose.
        NativeViews.shared.howItWorks = { UIHostingController(rootView: HowItWorksView()) }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
