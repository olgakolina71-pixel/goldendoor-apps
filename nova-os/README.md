# NOVA OS

NOVA OS is an Android-based AI-first shell. It intentionally has no launcher, home screen, app drawer, or taskbar: the AI workspace is the only built-in surface.

The AI is an app builder, not just a chatbot. It can generate HTML/CSS/JS apps, preview them inside the shell, save them locally, and open them later. It can also create a home screen, buttons, browser-like tools, and other interfaces as user-generated apps.

## Architecture
- Android host: Kotlin + Jetpack Compose.
- Generated apps: HTML/CSS/JavaScript in an isolated WebView.
- Network: Android INTERNET permission; AI endpoint is configurable.
- No API key is bundled in the APK. Configure an OpenAI-compatible endpoint and key in Settings.
- Generated code is shown before installation and runs in a WebView without native bridge privileges.

## Build
Open this folder in Android Studio (JDK 17, Android Gradle Plugin 8.7.3) or use the GitHub Actions workflow at the repository root.
