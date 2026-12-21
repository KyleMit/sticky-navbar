# Google Play internal release

## What the release build does differently

| | Direct installs (`debug`, `owner`) | Google Play (`release`) |
| --- | --- | --- |
| Permissions | Battery prompt, optional one-tap restart | None |
| Accessibility disclosure | Skipped | Shown before Android settings. Navbar ignores all events until **Agree**. |
| Battery step | Android's one-tap prompt | Guided steps in the app's settings page |
| Code | Debuggable, with a debug log | Shrunk, not debuggable, no log |

## 1. Create the upload key, once

Keep the key and its password somewhere safe and outside this repository.

```sh
mkdir -p ~/.android/navbar
keytool -genkeypair -keystore ~/.android/navbar/upload.p12 -storetype PKCS12 \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

Add these lines to `~/.gradle/gradle.properties`, using the full path. PKCS12 uses one password for both entries.

```properties
navbar.upload.storeFile=/Users/you/.android/navbar/upload.p12
navbar.upload.storePassword=…
navbar.upload.keyAlias=upload
navbar.upload.keyPassword=…
```

## 2. Build

Raise `versionCode` in `app/build.gradle.kts` for every upload after the first.

```sh
./gradlew :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
jarsigner -verify app/build/outputs/bundle/release/app-release.aab
```

`jar verified` means it is signed. Upload `app/build/outputs/bundle/release/app-release.aab`.

## 3. Play Console

1. Create the app as **Navbar**. The first upload permanently fixes the package name as `io.github.kylemit.navbar`.
2. Under **Internal testing**, create a release, accept Play App Signing, and upload the bundle.
3. Add your own Google account as the only tester, then open the opt-in link on the phone.
4. If the Console asks for an accessibility declaration, Navbar is **not** an accessibility tool. It uses the API to detect when the game is in front and to perform Back, Home and Recents when a button is tapped. It collects and shares no data.
5. That declaration also needs a short video: open Navbar, show the whole disclosure, tap **Not now**, open it again, tap **Agree**, turn the service on, then use the buttons in the game.

Google says [internal tests may skip standard review](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en) and are exempt from the Data safety section. Its pages don't say whether the [accessibility declaration](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) is waived too.

If the Console asks for a privacy policy, publish [this draft](privacy-policy.md) at a public web address after adding a contact email. Google also expects a [link inside the app](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en), which Navbar doesn't have yet because there is no address to link to. The store icon is [icon-512.png](icon-512.png).

## 4. On the phone

Uninstall **Navbar Owner Test** first, or both services will draw a strip. Android treats the Play version as a separate app, so it needs setting up once.
