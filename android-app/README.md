# MeshNet Android App (`com.herabarman.meshnet`)

Offline-first encrypted mesh networking app for Android written in Java using **MeshNet CoreEngine SDK v1.0.1** (`com.herabarman.meshnet:meshnet-coreengine-android:1.0.1`).

## Included Capabilities
- **Offline Mesh & Multi-Hop**: Bluetooth LE, Wi-Fi Direct, and Nearby discovery without internet.
- **Post-Quantum E2E Encryption**: Double Ratchet + ML-KEM-768 + X25519 (`myContactCard`, `addContact`, `myFingerprint`, `revokeMyIdentity`, `revokeContactKey`, `acceptNewKey`).
- **Priority Messaging & Media**: Normal text, `PRIORITY_HIGH`, `sendSos`, `sendPhoto` (`ImageShrinker.Config.ultraCompactVisuallyLossless()` + `MeshNet.enhancePhoto`), `sendLarge`, `sendBlob`, `markSeen`.
- **DTN, Adaptive Battery & Anti-Jamming**: `opt.dtn`, `opt.adaptive`, `opt.bulk`, `opt.spill`, `opt.wifiChannel`, `opt.wifiDirectChannel`.
- **Groups & Broadcast Channels**: `Groups` API with member management and emoji reactions.
- **Signed Emergency Alerts**: `Alerts.SOS`, `WARNING`, `PIN`, `INFO` with geographic coordinates.
- **Push-to-Talk Voice**: `VoiceKit.pushToTalk` and `VoiceKit.selfTest()`.
- **Lost Phone Finder & Anti-Stalking**: `arm`, `search`, `CMD_RING`, `CMD_LOCK`, sightings log, and tracker alerts.
- **Background Foreground Service**: `MeshService.configure(...)` keeping mesh relays active.

## Build Instructions
1. Open this `android-app` folder in **Android Studio (Ladybug / Hedgehog or newer)**.
2. Add your GitHub Packages token (with `read:packages` scope) to your local `~/.gradle/gradle.properties` file (do not commit tokens to Git):
   ```properties
   gprToken=YOUR_GITHUB_PAT
   ```
3. For GitHub Actions CI builds (`.github/workflows/android.yml`), add a repository secret named `GH_PACKAGES_TOKEN` (if `meshnet-lite` is in another private repository) or grant package read access to `GITHUB_TOKEN`.
4. Ensure JDK 17 is configured under *Settings > Build, Execution, Deployment > Build Tools > Gradle*.
5. Sync Gradle (`implementation "com.herabarman.meshnet:meshnet-coreengine-android:1.0.1"`).
6. Run on two or more physical Android devices (API 26+) to test live Bluetooth/Wi-Fi mesh messaging.
