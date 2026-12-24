# NOVA OS

NOVA OS is an Android AI workspace and app builder.

## Features
- Generate HTML/CSS/JavaScript apps and interfaces with a configured OpenAI-compatible AI endpoint.
- Preview generated apps and save them in the app's private Android storage.
- Check GitHub Releases for a newer NOVA OS version.
- When an update is available, choose **Download and install** or **Later**. Android always asks for final installation confirmation.

## Updates
The app checks the latest release at:
https://github.com/olgakolina71-pixel/goldendoor-apps/releases

To publish an update:
1. Open the repository's **Actions** tab.
2. Select **Publish NOVA OS update** and choose **Run workflow**.
3. Enter a new version such as `0.1.1`.
4. The workflow builds an APK and attaches it to a GitHub Release. The app's update checker finds that APK.

### Important: signing key
For Android to install an update over an existing installation, every APK must use the same signing key. Do not publish production updates using the temporary GitHub Actions debug key.

Before the first public installation, create an Android upload keystore and add these repository Actions secrets:
- `NOVA_KEYSTORE_BASE64` — Base64 text of the keystore file.
- `NOVA_KEYSTORE_PASSWORD`
- `NOVA_KEY_ALIAS`
- `NOVA_KEY_PASSWORD`

Keep a secure backup of the keystore. If these secrets are not configured, the workflow falls back to a debug-signed APK; a later APK signed with a different key cannot update it in place and Android may require uninstalling the old app first.

## Architecture
- Android host: Kotlin + Jetpack Compose.
- Generated apps: HTML/CSS/JavaScript in a WebView.
- Network: Android INTERNET permission; AI endpoint is configurable.
- API keys are not bundled in the APK.


Build workflow: the APK is compiled by GitHub Actions on changes under `nova-os/`.
