# Play Console handoff

For the agent entering Navbar into Google Play Console. Everything to type or upload is here.

**Goal:** Navbar 0.1.0 on the **Internal testing** track, with the owner as the only tester.

**Done when:** the internal release shows as available to testers, the owner has the tester link, and Navbar is installed from Google Play on the owner's phone.

## Rules

- **Internal testing only.** Never create or promote a release on closed testing, open testing or production.
- **Ask the owner right before:** accepting any terms or legal declaration, creating the app, uploading the first bundle, and starting the rollout.
- **Never open, show or copy** Splotch's `keystore.properties` or its password. The build reads it by itself.
- **Don't guess.** If the Console asks for something not covered here, or its wording changes the meaning of an answer, stop and ask the owner.
- Only complete Part 4 if the Console requires it. Google says you can [start an internal test before completing app setup](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en).

## Part 1 · The owner does this first

- [ ] Have a Play Console developer account, signed in, in the browser the agent will use. Finish any verification shown on its Home page.
- [ ] Choose a **public contact email**. Google requires one, and it can appear on the store page.
- [ ] Choose the **tester's Google account**. It must be the one used in the Play Store app on the phone.
- [ ] Make sure Splotch's `android/upload-keystore.jks` and `android/keystore.properties` are backed up. Navbar signs with the same upload key, so there is no new key to create.

## Part 2 · Build the bundle

Run from the repository folder, on `main`.

```sh
export ANDROID_HOME=~/Library/Android/sdk
./gradlew -Pnavbar.uploadKey="$HOME/Code/Splotch/android/keystore.properties" \
  :app:testDebugUnitTest :app:lintRelease :app:bundleRelease
jarsigner -verify app/build/outputs/bundle/release/app-release.aab
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab | grep SHA256
```

`jarsigner` must say `jar verified`. Its warnings about a self-signed certificate and a missing timestamp are normal. If it says `jar is unsigned`, the `-Pnavbar.uploadKey` setting was left out.

The SHA256 line must match this fingerprint of Splotch's upload key. If it doesn't, stop.

```text
5D:B3:B5:04:1D:23:2C:2A:C4:13:C1:62:0B:6A:5A:84:AA:DB:9E:39:7E:7C:49:5A:3E:07:11:FB:7E:8D:DE:1B
```

**File to upload:** `app/build/outputs/bundle/release/app-release.aab`

## Part 3 · Play Console

### Create the app

Choose **Create app**.

| Field | Enter |
| --- | --- |
| App name | `Navbar` |
| Package name | `io.github.kylemit.navbar` **(permanent)** |
| Default language | English (United States) – en-US |
| App or game | App |
| Free or paid | Free |
| Contact email | From the owner |
| Developer Program Policies, US export laws, Play App Signing terms | Owner confirms, then accept |

### Add the tester

1. Open **Test and release → Testing → Internal testing → Testers**.
2. Choose **Create email list**. Name it `Owner`, add the tester's Google account, then **Save changes** and **Create**.
3. Tick the **Owner** list. For feedback, enter the contact email. Choose **Save changes**.

### Create the release

1. On **Internal testing**, choose **Create new release**. If it is disabled, open the Dashboard and finish only the tasks it lists, using Part 4.
2. For Play App Signing, keep the default **Google-generated key**. Don't choose to reuse Splotch's app signing key. Only the upload key is shared.
3. Upload the bundle. Check that the Console shows version code **1**, version name **0.1.0** and target API **37**.
4. Release name: `0.1.0 internal 1`
5. Release notes:

   ```text
   <en-US>
   First internal test. Adds Back, Home and Recents buttons over the game, with a two-step setup screen.
   </en-US>
   ```

6. Choose **Next** and read every message. Errors block the release. Warnings don't, but tell the owner what they say. A note that there is no deobfuscation file or that this is a first release is not a reason to stop.
7. With the owner's go-ahead, start the rollout to **internal testing**.
8. Copy the tester link from the **Testers** tab and give it to the owner. Google says a first link can take several hours to work.

If an upload has to be replaced, raise `versionCode` in `app/build.gradle.kts` by one and repeat Part 2. A version code can't be used twice.

## Part 4 · Answers if the Console asks

Under **Monitor and improve → Policy and programs → App content**, unless noted.

### Accessibility declaration

| Question | Answer |
| --- | --- |
| Is Navbar an accessibility tool? | **No** |
| Is personal or sensitive data collected or shared? | **No** |

Why the API is used:

> Navbar shows Recents, Home and Back buttons at the bottom of the screen while one supported fullscreen game is open. It uses window state change events to tell when that game is in front, so it can show the buttons and remove them when the user leaves. When the user taps a button, Navbar performs the matching system action: Recents, Home or Back. It acts only on a user's tap. It does not retrieve window content, perform gestures or take screenshots. App and window information is checked on the device and is not saved or shared.

It also asks for a **video link**. Stop here and ask the owner to record it on the phone, in one take:

1. Open Navbar and tap **Open settings**. Hold on the whole disclosure.
2. Tap **Not now**, then **Open settings** again to show it comes back.
3. Tap **Agree** and turn Navbar on in Android settings.
4. Open the game, then use Back, Home and Recents.

The owner uploads it, for example as an unlisted YouTube video, and supplies the link. If Navbar can't be installed from Play until this is done, the owner can record it with a copy of the release build installed over USB.

### Everything else

| Declaration | Answer |
| --- | --- |
| Privacy policy | Needs a public web address, so stop and ask the owner. The draft is [privacy-policy.md](privacy-policy.md) and still needs the contact email. |
| Ads | No ads |
| Sign-in details | Nothing is restricted. No sign-in, account or payment. |
| Target audience | 18 and over only |
| Content rating category | The utility or "all other app types" option, not a game |
| Content rating questions | No to violence, sexual content, language, drugs, gambling, user interaction, location sharing and purchases |
| Data safety | Internal-only apps are exempt. If it is still required: no data collected, no data shared. |
| Advertising ID | Not used |
| Government, financial or health app | No to all |
| Permissions | The bundle declares none. If a permissions form appears, the wrong file was uploaded: stop. |

### Store listing

**Grow users → Store presence → Main store listing**

| Field | Enter or upload |
| --- | --- |
| App name | `Navbar` |
| Short description | `Adds Back, Home and Recents buttons to a fullscreen game.` |
| App icon | [icon-512.png](icon-512.png) |
| Feature graphic | [feature-graphic.jpg](feature-graphic.jpg) |
| Phone screenshots, in order | [1](screenshot-1-setup.jpg), [2](screenshot-2-accessibility.jpg), [3](screenshot-3-ready.jpg) |
| Category | Tools |

Full description:

```text
Navbar adds a slim row of Recents, Home and Back buttons to a fullscreen game that hides Android's own.

The buttons appear when the game opens and go away when you leave it. Setup takes two steps, and one switch turns the buttons off whenever you like.

HOW IT USES ACCESSIBILITY
Navbar uses Android's AccessibilityService API to tell when the game is on screen, and to go Back, Home or to Recents when you tap a button. It asks for your agreement first. It doesn't read what's on your screen, and nothing is saved or shared.

Navbar is an independent app. It is not affiliated with or endorsed by the maker of any game.
```

## Part 5 · On the phone

The owner does this, or approves each step.

1. Uninstall **Navbar Owner Test**. With both installed, two strips appear.
2. Open the tester link with the tester's Google account, accept, and install from Google Play.
3. Open Navbar and follow both steps. It should end on **You're all set**.
4. Open Pokémon GO. Check that one strip appears and that Back, Home and Recents each work.
5. In Navbar, turn **Show the buttons** off and confirm the strip stays away. Turn it back on.

This Play build has not run on the Samsung before. If the battery steps don't match the phone's menus, note the real wording.

## Report back

- The tester link and the release status
- Whether the upload certificate on the **Play app signing** page matches the fingerprint in Part 2
- Every warning the Console showed, word for word
- Any answer from Part 4 that was used or changed
- Results of the five phone checks
