import SwiftUI

/// The Swift equivalent of `MainActivity.kt`: the smallest possible entry point.
/// SwiftUI supplies the window and the hosting controller, so there is nothing
/// here to configure.
@main
struct RepoBrowserApp: App {
    var body: some Scene {
        WindowGroup {
            HomeView()
        }
    }
}
