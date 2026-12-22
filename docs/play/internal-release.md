# Google Play internal release

Navbar is on Google Play's **Internal testing** track as `io.github.kylemit.navbar`. That package name is permanent. Play Console calls it a draft app and uses the package name as a temporary app name until the store listing is sent for review.

## What the release build does differently

| | Direct installs (`debug`, `owner`) | Google Play (`release`) |
| --- | --- | --- |
| Permissions | Battery prompt, optional one-tap restart | None |
| Accessibility disclosure | Skipped | Shown before Android settings. Navbar ignores all events until **Agree**. |
| Battery step | Android's one-tap prompt | Guided steps in the app's settings page |
| Code | Debuggable, with a debug log | Shrunk, not debuggable, no log |

## Releasing an update

1. Raise `versionCode` in `app/build.gradle.kts`. Google Play rejects a code it has already seen.
2. Build and check the signature:

   ```sh
   export ANDROID_HOME=~/Library/Android/sdk
   ./gradlew -Pnavbar.uploadKey="$HOME/Code/Splotch/android/keystore.properties" \
     :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
   jarsigner -verify app/build/outputs/bundle/release/app-release.aab
   keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab | grep SHA256
   ```

   `jarsigner` must say `jar verified`. If it says `jar is unsigned`, the `-Pnavbar.uploadKey` setting was left out. The SHA256 line must match Splotch's upload key:

   ```text
   5D:B3:B5:04:1D:23:2C:2A:C4:13:C1:62:0B:6A:5A:84:AA:DB:9E:39:7E:7C:49:5A:3E:07:11:FB:7E:8D:DE:1B
   ```

3. Upload `app/build/outputs/bundle/release/app-release.aab` to a new **Internal testing** release. Release notes can be up to 500 characters.

Navbar and Splotch share an upload key. If it is ever lost or leaked, both apps need a reset. Google can [reset it](https://support.google.com/googleplay/android-developer/answer/9842756?hl=en) from the **Play app signing** page. Play App Signing uses a Google-generated key, so only the upload key is shared.

## What Play has on file

These are the answers given under **Monitor and improve → Policy and programs → App content**. If Navbar starts doing something new, such as reading screen content or collecting data, update them before releasing.

### Accessibility declaration

| Question | Answer |
| --- | --- |
| Is Navbar an accessibility tool? | No. Declared as app functionality only. |
| Is personal or sensitive data collected or shared? | No |
| Video | [Unlisted on @KyleMitDev](https://youtube.com/shorts/xDXfe5n2ZJ0) |

The video was recorded on an emulator with the 0.1.2 release build. A labeled stand-in app with Pokémon GO's app ID plays the game, since the game won't run on an emulator.

If a form asks why Navbar uses the API:

> Navbar shows Recents, Home and Back buttons at the bottom of the screen while one supported fullscreen game is open. It uses window state change events to tell when that game is in front, so it can show the buttons and remove them when the user leaves. When the user taps a button, Navbar performs the matching system action: Recents, Home or Back. It acts only on a user's tap. It does not retrieve window content, perform gestures or take screenshots. App and window information is checked on the device and is not saved or shared.

### Everything else

| Declaration | Answer |
| --- | --- |
| Privacy policy | `https://github.com/KyleMit/sticky-navbar/blob/main/PRIVACY.md` |
| Contact email | `kylemit.dev@gmail.com` |
| Ads | No ads |
| Sign-in details | No. Nothing is restricted, with no sign-in, account or payment. |
| Target audience | 18 and over only |
| Content rating category | The utility or "all other app types" option, not a game |
| Content rating questions | No to violence, sexual content, language, drugs, gambling, user interaction, location sharing and purchases |
| Data safety | Internal-only apps are exempt. If it is ever required: no data collected, no data shared. |
| Advertising ID | Not used |
| Government, financial or health app | No to all |
| Permissions | The release bundle declares none |

The store listing text and images are in [store-listing.md](store-listing.md).

## Don't move

- **PRIVACY.md.** Its address is built into the app and given to Play, so don't move or rename it, and keep the repository public.
