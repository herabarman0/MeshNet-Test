# MeshNet Android App (`com.herabarman.meshnet`)

Offline-first encrypted mesh networking app for Android written in Java with **direct local MeshNet CoreEngine SDK modules** (`:core`, `:kit`, `:android-kit` cloned directly from `herabarman0/meshnet-lite`). No external GitHub Packages token is required.

## Included SDK & App Modules
- **Direct Gradle Modules**: `:core` (ML-KEM-768, X25519, Reed-Solomon FEC, LZ4, ImageShrinker, OnionRouter, SybilGuard, OTA), `:kit` (`MeshClient`, `Groups`, `Alerts`, `LostPhone`, `PushToTalk`, `PhotoSender`, `VoiceSelfTest`), `:android-kit` (`MeshNet`, `MeshService`, `VoiceKit`, `NearbyRadio`, `HotspotHelper`, `WifiDirectConnector`, `AndroidImageCodec`, `SqliteStorage`).
- **Offline Mesh & Multi-Hop**: Bluetooth LE, Wi-Fi Direct, LocalOnlyHotspot, and Nearby discovery without internet.
- **Post-Quantum E2E Encryption**: Double Ratchet + ML-KEM-768 + X25519 (`myContactCard`, `addContact`, `myFingerprint`, `revokeMyIdentity`, `revokeContactKey`, `acceptNewKey`).
- **Priority Messaging & Media**: Normal text, `PRIORITY_HIGH`, `sendSos`, `sendPhoto` (`ImageShrinker.Config.ultraCompactVisuallyLossless()` + `MeshNet.enhancePhoto`), `sendLarge`, `sendBlob`, `markSeen`.
- **DTN, Adaptive Battery & Anti-Jamming**: `opt.dtn`, `opt.adaptive`, `opt.bulk`, `opt.spill`, `opt.wifiChannel`, `opt.wifiDirectChannel`, `HotspotHelper`.
- **Groups & Broadcast Channels**: `Groups` API with member management and emoji reactions.
- **Signed Emergency Alerts**: `Alerts.SOS`, `WARNING`, `PIN`, `INFO` with geographic coordinates.
- **Push-to-Talk Voice**: `VoiceKit.pushToTalk` and async `VoiceKit.selfTest()`.
- **Lost Phone Finder & Anti-Stalking**: `arm`, `search`, `CMD_RING`, `CMD_LOCK`, sightings log, and tracker alerts.
- **Background Foreground Service**: `MeshService.configure(...)` + `MeshService.batteryExemptionIntent(...)`.

## Build Instructions
1. Open this `android-app` folder in **Android Studio** or run `./gradlew assembleDebug` / `./gradlew assembleRelease` (both variants are signed and installable on phones).
2. All SDK modules (`:core`, `:kit`, `:android-kit`) are included directly in `settings.gradle`—just sync Gradle (`google()` + `mavenCentral()` only).
3. GitHub Actions (`.github/workflows/android.yml`) builds and signs both Debug (`app-debug.apk`) and Release (`app-release.apk`) APKs automatically without any secret tokens.
4. Run on two or more physical Android devices (API 26+) to test live Bluetooth/Wi-Fi mesh messaging (Deep Green default theme, optional Deep Blue in Settings).
