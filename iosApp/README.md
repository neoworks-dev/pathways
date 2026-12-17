# iOS app

The iOS shell is a small SwiftUI app that embeds the shared Compose UI. It needs
macOS and Xcode to build, so it is not part of the Gradle build.

The Xcode project is not checked in yet. To create it:

1. In Xcode, create an iOS App named `Pathways` in this directory (SwiftUI,
   bundle id `dev.neoworks.pathways`).
2. Add a *Run Script* build phase before *Compile Sources*:
   ```sh
   cd "$SRCROOT/.." && ./gradlew :shared:embedAndSignAppleFrameworkForXcode
   ```
3. Set *Framework Search Paths* to
   `$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`
   and add `-framework Shared` to *Other Linker Flags*.
4. Start Koin and show the UI:
   ```swift
   import SwiftUI
   import Shared

   @main
   struct PathwaysApp: App {
       init() { MainViewControllerKt.startPathways() }
       var body: some Scene {
           WindowGroup { ComposeView().ignoresSafeArea() }
       }
   }

   struct ComposeView: UIViewControllerRepresentable {
       func makeUIViewController(context: Context) -> UIViewController {
           MainViewControllerKt.MainViewController()
       }
       func updateUIViewController(_ vc: UIViewController, context: Context) {}
   }
   ```

5. Add `NSLocationWhenInUseUsageDescription` to the app's Info.plist (for example
   "Pathways shows where you are on the map and guides you to your destination."):
   without it iOS ends the app when it asks for the location permission.

Routing is not available on iOS yet (`RoutingEngine` returns `NoRoutingData`).
