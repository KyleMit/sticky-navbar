# Google Play internal release

## What the release build does differently

| | Direct installs (`debug`, `owner`) | Google Play (`release`) |
| --- | --- | --- |
| Permissions | Battery prompt, optional one-tap restart | None |
| Accessibility disclosure | Skipped | Shown before Android settings. Navbar ignores all events until **Agree**. |
| Battery step | Android's one-tap prompt | Guided steps in the app's settings page |
| Code | Debuggable, with a debug log | Shrunk, not debuggable, no log |

## First release

Done. It followed the [Play Console handoff](play-console-handoff.md). It covers signing, the build, every Console field and the phone checks.

## Later releases

Version 2 and the store page have their own [update handoff](update-handoff.md).

1. Raise `versionCode` in `app/build.gradle.kts`. Google Play rejects a code it has already seen.
2. Build and check the signature:

   ```sh
   ./gradlew -Pnavbar.uploadKey="$HOME/Code/Splotch/android/keystore.properties" \
     :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
   jarsigner -verify app/build/outputs/bundle/release/app-release.aab
   ```

3. Upload `app/build/outputs/bundle/release/app-release.aab` to a new **Internal testing** release.

## Still open

- **Privacy policy.** The [draft](privacy-policy.md) needs a contact email and a public web address. Google also expects a [link inside the app](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en), which Navbar can't have until that address exists.
- **Accessibility declaration.** Google's pages don't say whether internal testing waives [the form and its video](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en).

Navbar and Splotch share an upload key. If it is ever lost or leaked, both apps need a reset. Google can [reset it](https://support.google.com/googleplay/android-developer/answer/9842756?hl=en) from the **Play app signing** page.
