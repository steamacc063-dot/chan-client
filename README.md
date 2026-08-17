# chan-client

Native imageboard client for iOS and Android. Speaks the 4chan JSON API, so it works against any board that exposes the same shape (4chan, 86chan, etc.). Add your own sites in `Sites.swift` / `ChanCore.kt`.

- **iOS**: Swift + SwiftUI (`ios/Frontpage.xcodeproj`)
- **Android**: Kotlin + Jetpack Compose (`android/`)

No accounts, no analytics, no bundled keys. Build it yourself.

---

## Build — iOS

Requirements:
- macOS with Xcode 15 or newer
- iOS 17 SDK

Steps:
1. Open `ios/Frontpage.xcodeproj` in Xcode.
2. Select a simulator or your device as the run target.
3. If building to a device, set your own Team under **Signing & Capabilities** (bundle id `social.frontpage.app` is fine, or change it to something unique to you).
4. Product → Run (⌘R).

Command line (simulator):
```
cd ios
xcodebuild -project Frontpage.xcodeproj -scheme Frontpage \
  -destination 'platform=iOS Simulator,name=iPhone 15' build
```

---

## Build — Android

Requirements:
- JDK 17
- Android SDK with platform 36 + build-tools (installed via Android Studio or `sdkmanager`)

Steps:
1. Create `android/local.properties` with your SDK path:
   ```
   sdk.dir=/absolute/path/to/Android/sdk
   ```
   (On macOS this is usually `~/Library/Android/sdk`; on Linux `~/Android/Sdk`.)
2. Open `android/` in Android Studio → let Gradle sync → Run.

Command line:
```
cd android
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

To install on a connected device:
```
./gradlew installDebug
```

---

## Adding a site

Both platforms hold the site list in a single file. Add an entry and rebuild.

- iOS: `ios/Frontpage/Core/Sites.swift`
- Android: `android/app/src/main/java/social/frontpage/app/ChanCore.kt`

A site needs an API base, a web base, and a media base. If it speaks the 4chan JSON API (`/boards.json`, `/<board>/threads.json`, `/<board>/thread/<no>.json`), it will work.

---

## License

MIT.
