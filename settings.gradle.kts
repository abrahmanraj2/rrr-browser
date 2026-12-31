pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "NexaMultiBrowser"
include(":app")
// NOTE: ":engine:chromium" is included ONLY after a real Chromium Content Shell AAR
// has been built on a Linux build machine / CI runner (see docs/CHROMIUM_PORT.md).
// The app module depends on the BrowserEngine interface, so swapping the engine
// implementation does not change any UI code. No WebView fallback is hidden:
// the default implementation is explicitly the Android WebView (Chromium) engine.
