# NetControl Android project

NetControl is an Android 12+ Kotlin/Jetpack Compose starter project for local network visibility and router administration assistance.

## New: User Access Manager

The Access tab adds:
- Router administrator username/password entry.
- Optional encrypted on-device credential storage using AndroidX Security Crypto / EncryptedSharedPreferences.
- A shortcut to the detected router gateway's administration page.
- Device labels for `Trusted` and `Review for block`.
- Local access notes and a way to remove saved labels.

**Important limitation:** The Access tab does not directly authenticate to a router, block/unblock clients, or change router settings. Router web interfaces and APIs differ by model and firmware. After opening the router's own administration page, an authorised administrator must use its client/access-control feature. The Trust and Flag labels are local notes only, not enforcement. The app deliberately does not guess router endpoints or submit credentials to unknown router interfaces.

## Other included features

- Network dashboard, gateway/IP/signal details
- Best-effort local subnet discovery
- Router administration page launcher
- Basic reachability diagnosis
- Approximate download speed test
- Security checklist and DNS guidance
- Local activity history
- English/Swahili navigation toggle and dark/light theme

## Build

1. Open this folder in Android Studio (current stable version).
2. Allow Gradle to sync and install the required Android SDK (compileSdk 35, minSdk 31).
3. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Android Studio will show the generated APK location after a successful build.

This source archive has not been compiled or tested on physical hardware. Router-specific blocking, guest Wi-Fi, QoS, router-side DNS and reboot features require separate, tested integrations for each supported router model/firmware. Network discovery is best-effort; devices may not respond to probes.

## Permissions and privacy

The app uses network/Wi-Fi permissions for local network information and internet diagnostics. Saved router credentials are stored using AndroidX encrypted preferences on the device. Do not enter credentials for a router you do not own or have permission to administer. The app does not upload router credentials to a NetControl server.

## Build from an Android phone

See [PHONE_BUILD_GUIDE.md](PHONE_BUILD_GUIDE.md). The included GitHub Actions workflow builds a debug APK in the cloud and uploads it as an artifact.