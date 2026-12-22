# Navbar for Android

Navbar adds a 26 dp row of Recents, Home, and Back buttons to a single fullscreen app on Android 16 and later. Open the target through Android as usual and enable Navbar through its setup screen. The app uses window-change metadata and Android global navigation actions. The Google Play build declares no permissions. Builds you install directly add two, for the battery prompt and one-tap restart. All builds declare no accessibility content, gesture, or screenshot capabilities.

The swipe-revealed Android bar can overlap Navbar, and an Android permission dialog can leave Navbar attached. The owner accepts both behaviors for the prototype. [Emulator results](docs/emulator-results.md) · [Acceptance log](docs/Navbar-Test-Log.csv)

The [implementation plan](docs/Navbar-Implementation-Plan.md) and [PDF handoff](docs/Navbar-Implementation-Plan.pdf) document the design.

## Build

Use a JDK 17 or newer and install Android SDK Platform 37 and Platform Tools. Set `ANDROID_HOME` or let Android Studio generate `local.properties`. The project uses AGP 9.2.1 and the included Gradle 9.4.1 wrapper. The app compiles and targets API 37, with API 36 as its installation minimum.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug \
  :fixture:assembleDebug :fixture:assembleControl
```

| Build | Application ID | Target | Minimum Android |
| --- | --- | --- | --- |
| `:app:assembleDebug` | `io.github.kylemit.navbar.debug` | Fullscreen fixture | 16 |
| `:app:assembleOwner` | `io.github.kylemit.navbar.owner` | `com.nianticlabs.pokemongo` | 16 |
| `:app:bundleRelease` | `io.github.kylemit.navbar` | `com.nianticlabs.pokemongo` | 16 |

The owner APK is debug-signed. The release build is shrunk, and signed only when an upload key is configured. See [Google Play internal release](docs/play/internal-release.md).

[Attached Samsung test results](docs/samsung-test-results.md)

## Try the fixture

Start a disposable API 36 or 37 phone AVD. In Android Settings, open **System → Navigation mode**, enable **3-button navigation**, and use its settings to choose **Recents, Home, Back**. Use a Google APIs or Google Play image with Chrome for the browser experiment. [Android navigation settings](https://support.google.com/android/answer/9079644?hl=en)

```sh
adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5554 install -r fixture/build/outputs/apk/debug/fixture-debug.apk
adb -s emulator-5554 install -r fixture/build/outputs/apk/control/fixture-control.apk
```

1. Open **Navbar Fixture Test** and follow its two steps: turn on Accessibility, then allow it to keep running. The screen updates by itself and says **You’re all set** when both are done.
2. Open **Navbar Fullscreen Fixture**. Accept Android’s first-time fullscreen tip if shown. Open the profile and use the rightmost button to return to the map. Try Home and Recents and return to the fixture.
3. Switch from the fixture to **Other Fullscreen App** or Settings. You can check that Android removed the window with `adb -s emulator-5554 shell dumpsys window | rg 'Navbar strip'`.

Run the repeated switch check and Chrome experiment from the repository root. Follow the Chrome helper’s prompts. The switch trials start with the Navbar strip visibly present in the fixture.

```sh
python3 tools/navbar-emulator-check.py --serial emulator-5554
python3 tools/navbar-chrome-check.py --serial emulator-5554
```

To test window cleanup and service recovery after process loss, use the disposable emulator:

```sh
python3 tools/navbar-emulator-check.py --serial emulator-5554 --cold 0 --warm 0 --recovery
```

## If the buttons stop working

If Android disconnects the service, the setup screen says **Buttons aren’t working** and walks through turning it off and on in Android settings. To get a one-tap **Restart the buttons** button instead, run this once from a computer:

```sh
adb shell pm grant io.github.kylemit.navbar.owner android.permission.WRITE_SECURE_SETTINGS
```

The app uses that permission only to turn its own service off and on. Uninstalling the app removes it.

The Google Play build leaves this permission out, so it always uses the guided steps.

Enable only one Navbar service at a time. Disable it from Android Accessibility settings after testing.

## License

[MIT](LICENSE)
