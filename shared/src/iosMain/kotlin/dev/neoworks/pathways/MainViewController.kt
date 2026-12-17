package dev.neoworks.pathways

import androidx.compose.ui.window.ComposeUIViewController
import dev.neoworks.pathways.di.initKoin
import dev.neoworks.pathways.di.iosPlatformModule
import platform.UIKit.UIViewController

/** Called once from Swift at startup (see iosApp/README.md). */
fun startPathways() {
    initKoin(iosPlatformModule())
}

/** The app's root view controller, embedded by the iOS app. Named like a type for Swift. */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
