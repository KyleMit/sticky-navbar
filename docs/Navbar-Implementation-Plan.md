# Navbar for Android · Implementation plan

**20 December 2026** · Personal Android utility · Design handoff · No Android build yet

## 01 · What to build

Give Kyle a tiny, persistent row of **Recents, Home and Back** buttons at the bottom of Pokémon GO. He should open the game normally, tap any button once without first swiping up, and leave the game without the bar following him into Chrome.

<!-- Visual reference strip rendered on page 1 of the companion PDF. -->

### The user’s definition of success

- Show one strip while the supported game is in front. Stay out of every other app, including other full-screen games. Remove the actual window on exit.
- Preserve the normal full-screen launch. Keep the game’s close button and map controls usable. The preferred outcome is a reserved strip below the game. The feasible first version overlays a narrow band of pixels.
- Recover from app switches, locks and service restarts without repeated manual intervention. Chrome must accept both Allow and Block while the service stays enabled.
- Keep setup to a clear explanation, consent and a link to Android Accessibility settings. Hardcode all styling. Defer the Quick Settings tile until a reproducible problem justifies it.

### Starting point

| Item | Decision or status |
|---|---|
| Device | Personal Samsung Galaxy S25 Ultra, SM-S938U1. Android 17, One UI 9.0, three-button navigation. Prioritize portrait on the built-in screen. |
| Identity | Display name **Navbar**. Proposed app ID `io.github.kylemit.navbar`. Confirm before the first Play upload. |
| Target | `com.nianticlabs.pokemongo`. Verify the installed edition on the phone before freezing the release constant. |
| Implementation | Kotlin, native Android Views, a small setup Activity and one system-bound accessibility service. No server or background polling. |
| Distribution | Owner-only Google Play internal testing is preferred. Use a local debug build for development. |

> **First engineering decision.** Prove that the bar can appear and disappear reliably with minimal access before refining the artwork. Android manages the enabled service even outside the game. Only the overlay should be tied to the game session.

### How to use this handoff

Read sections 02–04 for intent and research, 05–08 for implementation, 09–12 for verification and 13 for release. Section 14 is a ready-to-use brief for the next session. The proposed values are starting points for testing. No app timings have been measured.

## 02 · The strip and its touch area

The reference is the thin strip at the very bottom of the two game screenshots. The larger Samsung bar in the settings screenshots and the old app’s customization screens are outside the design.

### Match the reference

| Property | Evidence and starting value |
|---|---|
| Footprint | The uploaded 709 × 1536 images show a band about 49 px tall, roughly 3.2% of the image height. Start at **26 dp** and adjust in code after testing 24, 26 and 28 dp. Image pixels cannot establish the phone’s density. |
| Placement | Full available width, bottom center, zero intentional bottom gap. Measure the physical bottom and system insets on the Samsung. Do not add a second navigation-bar-sized gap. |
| Icon centers | Approximately 137, 354 and 572 px from the left, or **19.3%, 50% and 80.7%** of the reference width. Preserve the physical order even if layout direction changes. |
| Icons | White strokes. Three horizontal lines for Recents, rounded square for Home, left-facing chevron for Back. Try 16 dp visible glyphs and a 1.4 dp stroke. Use original vector paths and descriptive labels. |
| Surface | Translucent teal. Try `#33009688` in Android ARGB, about 20% opacity. Use a subtle shadow or deepen the tint if the white profile page washes out the icons. The screenshot is a visual target, not an exact color sample. |
| Feedback | One normal click per completed tap, brief pressed state. No vibration, long-press shortcut, repeat, idle timer, swipe handle, draggable menu or theme selection. |

### Protect the game controls

Use three wide click areas within the strip. Proposed boundaries are 34.65% and 65.35%, midway between neighboring icon centers. Place each glyph at its reference center rather than simply centering icons in equal thirds. Verify the left and right corners for system gesture conflicts.

A 26 dp height falls below Android’s 48 dp touch-target recommendation. That is a deliberate compactness tradeoff to evaluate with the owner. Never expand invisible hit regions upward into the game. If the controls are difficult to hit, test a larger visible band and recheck overlap before accepting it.

> **Visual acceptance.** On the map, the center menu must remain tappable. On the profile screen, the circular X just above Home must close the profile without leaving the game. Test an upward drag starting just above the strip. No pixels above it should intercept touches.

**Reference** · [Android touch-target guidance](https://developer.android.com/guide/topics/ui/accessibility/apps)

## 03 · Why the other approaches fell short

The original Navigation Bar Pro 3.3.0 appeared across full-screen apps and frequently needed restarting. Its settings showed 86% height, zero vertical offset, +78% button position, reversed Back and Recents, and no haptics or long-press actions. Those percentages are specific to that utility. Its crash cause is unknown.

| Question raised | Finding and decision |
|---|---|
| Did an Android update force every game into immersive mode? | Edge-to-edge lets apps draw behind system bars. Immersive mode can hide them. Players reported loss of the bar in 0.375 and its return in some later builds. The exact cause on this device remains unverified. Samsung documents a temporary swipe reveal. |
| Can the real system bar stay pinned? | No documented per-game switch was confirmed on One UI 9. NavStar’s general visibility controls do not establish that it can override a game’s immersive request. Test any native option first if Samsung adds one. |
| Can Navbar shrink Pokémon GO? | A regular overlay does not provide another app with a reserved bottom inset. Launch bounds depend on windowing support. We found no supported guarantee of a normal full-screen task ending precisely 26 dp above the bottom. |
| Can we grant `STATUS_BAR_SERVICE`? | Android protects it at platform level. It is unavailable as an ordinary runtime grant to this app. Do not build around privileged status-bar control. |
| What about Shizuku or root? | The non-root ADB route adds setup and restart dependencies. No reliable, supported per-game inset was established for this Samsung. Exclude both. |
| Is a Home launcher necessary? | A normal app can launch another app without owning Home. Caller identity can be exposed under some conditions. A wrapper cannot guarantee persistent bounds or cover every entry through Recents. Keep the stock launch path. |
| Pop-up, bubbles or split screen? | These may expose system controls but add window furniture and change how the game launches. The owner explicitly prefers full-screen behavior. |

### Samsung fallback

Assistant Menu can expose all three actions. Some players report using Modes and Routines to enable it on opening Pokémon GO and reverse it on exit. It is a floating control and may take an extra tap. Availability and reversal on this One UI build remain unverified.

**Platform** · [Edge-to-edge](https://developer.android.com/develop/ui/views/layout/edge-to-edge) · [Immersive mode](https://developer.android.com/develop/ui/views/layout/immersive) · [Launch bounds](https://developer.android.com/reference/android/app/ActivityOptions#setLaunchBounds(android.graphics.Rect)) · [Caller identity](https://developer.android.com/reference/android/app/Activity#getLaunchedFromPackage()) · [System permissions](https://android.googlesource.com/platform/frameworks/base/+/master/core/res/AndroidManifest.xml#5269) · [Shizuku](https://shizuku.rikka.app/guide/setup/)

**Samsung** · [Navigation bar](https://www.samsung.com/us/support/answer/ANS10002427/) · [Assistant Menu](https://www.samsung.com/us/sustainability/accessibility/mobile/assistant-menu/) · [Routines](https://www.samsung.com/us/support/answer/ANS10002538/) · [Routine reports](https://www.reddit.com/r/TheSilphRoad/comments/1n0jwfx/) · [Version 0.375](https://www.reddit.com/r/TheSilphRoad/comments/1n046jg/) · [Version 0.379](https://www.reddit.com/r/TheSilphRoad/comments/1nm9ro6/)

## 04 · Permissions and visibility

### Can a plain overlay do the job?

**Only partly.** Samsung’s Appear on top permission allows a touchable `TYPE_APPLICATION_OVERLAY`. Home can use a launcher intent, subject to Android’s launch rules. That permission alone cannot send a global Back to the game or open system Recents. Usage Access can supply historical activity events, adding another grant and often polling. It cannot supply the missing navigation actions.

The proposed service uses an accessibility overlay and Android’s global navigation actions. It should not require a separate Appear on top grant. Test the installed build with that grant absent. Keep user taps as the only trigger for a navigation action.

### What can other apps know?

| Question | What the evidence supports |
|---|---|
| Is the enabled service private? | Assume it can be identified. Android exposes enabled accessibility services and their metadata, including component IDs and potentially declared package interests. That is separate from an unrestricted inventory of installed apps. |
| What did the earlier manifest review establish? | A selected third-party extract labeled Pokémon GO 0.441.2, version code 2026121002, showed no `QUERY_ALL_PACKAGES` or explicit Poké Genie package entry. Several entries looked consistent with integrations. This historical sample cannot establish the contents of the current installation. |
| Does the game call `getEnabledAccessibilityServiceList()`? | Unknown. A manifest cannot establish runtime calls, purpose or enforcement. No such game-code finding or account-safety guarantee exists. The design is independent of any game-side check. |
| How does Poké Genie compare? | Its policy describes a floating button and screen capture. Neither requires an accessibility service by itself. We did not establish all permissions of its current build or a meaningful ranking of detectability. |
| Does a Play installation settle this? | Play Integrity offers optional app-access-risk categories. Its published output describes categories rather than a list of app names. Store origin can affect classification. Internal testing does not confer verified accessibility status or guarantee any particular game response. |

> **Privacy boundary.** The app restores navigation. It never reads the game’s UI tree, captures the screen, automates play, modifies another app, monitors accounts or tries to conceal its presence. The neutral name describes its function.

**Evidence** · [Overlay permission](https://developer.android.com/reference/android/Manifest.permission#SYSTEM_ALERT_WINDOW) · [Usage events](https://developer.android.com/reference/android/app/usage/UsageStatsManager) · [Global actions](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService#performGlobalAction(int)) · [Enabled services](https://developer.android.com/reference/android/view/accessibility/AccessibilityManager) · [Service metadata](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo) · [Android 17 implementation](https://android.googlesource.com/platform/frameworks/base/+/android17-release/services/accessibility/java/com/android/server/accessibility/AccessibilityManagerService.java#1826) · [Play Integrity](https://developer.android.com/google/play/integrity/verdicts) · [Poké Genie policy](https://pokegenie.net/privacypolicy-A/)

## 05 · Proposed Android architecture

Use one small Android application with a pure Kotlin decision function. Keep Android callbacks, view ownership and global actions separate so that event sequences can be replayed in local tests without a device.

### Toolchain

Use `minSdk = 37`, `targetSdk = 37` and `compileSdk = 37` for Android 17. This is a personal-device scope choice. Most of the baseline APIs predate 17. It simplifies the test matrix and makes the new surface-host layout parameters available if needed. API 17 would mean Android 4.2.

One compatible baseline is Android Gradle Plugin 9.2.x, Gradle wrapper 9.4.1, JDK 17 and AGP’s built-in Kotlin. Pin an actual stable patch and commit the wrapper. Use Gradle Kotlin DSL, Android Views, XML and vector drawables. Keep production dependencies to the platform where practical. JUnit is enough for the decision logic. Add AndroidX test tools in test scopes if useful.

### Suggested files under the app module

| File | Single responsibility |
|---|---|
| `NavbarConfig.kt` | Release target package, dimensions, color, icon centers and physical order. The debug variant alone can substitute a test target. No runtime app picker. |
| `MainActivity.kt` | Show disclosure, consent choice, truthful service status, a button to open Accessibility settings and a small preview. Recheck on resume. Do not launch the game automatically. |
| `NavbarService.kt` | Own lifecycle, event input, lock and display guards, current generation and cleanup. Pass immutable facts into the decision function. |
| `VisibilityPolicy.kt` | Pure transition logic. Given current state and an observation, return the next state and minimal effects. No Android objects, timers or storage. |
| `OverlayController.kt` | Own one window and view. Attach, update dimensions, disable input and remove on the main thread. Handle stale callbacks and failures. |
| `NavigationActions.kt` | Map explicit clicks to three global actions, validate availability and return a success result. Never dispatch gestures. |
| `res/xml` and `res/layout` | Service metadata, setup screen, strip layout, accessible strings and three custom vector icons. |

No backend, ads, telemetry, database, analytics SDK, alarm loop, boot receiver, permanent foreground-service notification, Compose runtime or dependency injection framework is needed for this design.

**Build references** · [API compatibility](https://developer.android.com/build/releases/about-agp) · [AGP 9.2](https://developer.android.com/build/releases/agp-9-2-0-release-notes) · [Built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin)

## 06 · Service contract and consent

Start with the narrowest permissions that could deliver the three actions. These snippets are an implementation starting point. The Android project and merged manifest still need to be built and checked.

### AndroidManifest.xml · inside the application

```xml
<service
    android:name=".NavbarService"
    android:label="@string/app_name"
    android:exported="true"
    android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE">
    <intent-filter>
        <action android:name="android.accessibilityservice.AccessibilityService" />
    </intent-filter>
    <meta-data
        android:name="android.accessibilityservice"
        android:resource="@xml/navbar_service" />
</service>
```

Add an exported MAIN / LAUNCHER setup Activity separately. The bind permission protects the service declaration. Never request it as a runtime permission. Android owns binding and the user explicitly enables the service.

### res/xml/navbar_service.xml · proposed first experiment

```xml
<accessibility-service
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:description="@string/service_description"
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:notificationTimeout="0"
    android:isAccessibilityTool="false"
    android:canRetrieveWindowContent="false"
    android:canPerformGestures="false"
    android:canTakeScreenshot="false"
    android:canRequestFilterKeyEvents="false" />
```

Do not scope event delivery to only the game. That could suppress the event that tells us Chrome has taken over. Inspect only the minimum transition metadata in memory, classify the package immediately and discard the event. Never read text, node content, notifications or input. Zero timeout removes intentional coalescing delay, with no guarantee about delivery time.

### Suggested disclosure before consent

> Navbar receives window-change events from apps on this phone to tell when Pokémon GO opens or closes. It uses the app identity locally to show or remove three navigation buttons. Tapping a button asks Android to open Recents, go Home or go Back. Navbar does not save or share your app history or capture your screen. You can turn it off in Accessibility settings.

Offer **Agree and open settings** and **Cancel**. Persist at most a local disclosure version if necessary. Keep setup accessible after enabling. Omit Internet, Usage Access, broad package queries, `SYSTEM_ALERT_WINDOW`, media projection, notification and privileged permissions.

**Platform** · [Service registration](https://developer.android.com/guide/topics/ui/accessibility/service) · [Service metadata](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo) · [Play disclosure rules](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en)

## 07 · Deciding when to show the bar

**The highest-risk assumption is foreground detection.** A window-state event can describe a pane or dialog. Its package gives a clue about a transition but cannot prove current focus. A missed exit would leave a display-level strip over another app.

With `canRetrieveWindowContent=false`, `FLAG_RETRIEVE_INTERACTIVE_WINDOWS` is ignored. Do not plan on `TYPE_WINDOWS_CHANGED`, `getWindows()` or a root-node query in this configuration. This corrects a potential conflict between reliable focus tracking and minimizing access.

### State transitions for the first prototype

| Observation | Required response |
|---|---|
| Startup, rebind or process recreation | Start detached with unknown foreground. Discard old visibility. Wait for fresh evidence. If already in the game, test whether re-entry is needed. |
| Fresh game window on the primary display | If connected, interactive, unlocked and unblocked, request exactly one attach. Repeated matching events must leave the original view in place. |
| Another app, launcher, overview, permission UI, shade, ambiguous transition or missing identity | Cancel any pending show. Immediately disarm and remove the strip. Do not wait for an animation or a second event. |
| Navbar-generated events | Distinguish an identified event from the overlay itself from the real setup Activity. Ignore only verified self-noise. Opening setup must hide the bar. Test for reattach loops. |
| Screen off, lock, interrupt, unbind or destroy | Clear current evidence, invalidate callbacks and detach. Release listeners when the service ends. Unlock alone cannot reauthorize a show. |
| Resize, rotation, keyboard or system bar reveal | Re-evaluate geometry and suppression. Avoid covering the keyboard, a second bar or sensitive controls. If the state cannot be resolved, prefer hidden. Validate recovery after dismissal. |
| Multi-window, secondary display or picture-in-picture | Outside v1 support. Ignore unrelated display events when safe. Hide on ambiguity. Verify the strip never spans a neighboring app. |

### Prevent races

Serialize decisions and window operations on the main thread. Increment a generation on invalidation. Every queued attach and click must still belong to the current target and generation. A late callback cannot resurrect a hidden window. Copy primitive facts only. Avoid a polling loop, permanent process or periodic watchdog.

> **Stop condition.** If ordinary exits or permission dialogs leave stale controls, the prototype fails. Reproduce the exact sequence, evaluate window attachment in section 08, and explicitly revisit scope or access if necessary. Never silently expand permissions.

**Evidence** · [Window event semantics](https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent) · [Interactive window restrictions](https://developer.android.com/reference/android/accessibilityservice/AccessibilityServiceInfo#FLAG_RETRIEVE_INTERACTIVE_WINDOWS) · [Service lifecycle](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService)

## 08 · Rendering and navigation actions

### First prototype · one small window

Use the connected service’s WindowManager with `TYPE_ACCESSIBILITY_OVERLAY`, a translucent pixel format, bottom-center gravity, screen-width layout and a fixed dp height. Apply `FLAG_NOT_FOCUSABLE` and allow touches outside the window to pass to the application behind it. Keep the strip touchable. Never create a display-sized transparent touch surface.

Use one idempotent `show` and one idempotent `hide`. Check actual attachment, cancel pending work, disarm clicks and call `removeView` on hide. Clear stale references even on failure. Alpha zero alone is insufficient. Handle expected token, display and detach races narrowly. Record a coarse debug reason and wait for a fresh eligible event. Never retry in a tight loop.

Use `WindowInsets.isVisible` as one input and test it on hardware. The overlay’s reported navigation and IME visibility may differ from the game’s. Verify bottom placement, temporary system-bar reveal and restoration empirically. Do not assume that a request to fit or ignore an inset resizes the game.

### Alternative · window-attached surface

`attachAccessibilityOverlayToWindow(windowId, surface)` is available from API 34. It parents a graphical layer to a specific window so it follows that window’s geometry. Android’s UI framework in the target process participates. This does not run Navbar code inside the game or give it reserved space. The API call alone offers no anonymity guarantee.

If needed, prototype `SurfaceControlViewHost` with API 37 nonfocusable layout parameters, a valid current window ID and window-relative coordinates. Test whether the ID and bounds are usable with the existing narrow access. Explicitly unparent the surface and release host and owned handles on exit. The window can outlive focus. If the attachment fails, leave the bar hidden and record the failed transition in debug builds. The display-level surface API also exists, but adds lifecycle work without tying the strip to one game window.

### Tap contract

| Button | On one deliberate click | After dispatch |
|---|---|---|
| Recents | `GLOBAL_ACTION_RECENTS` | Disarm and hide before opening overview. Suppress stale work. |
| Home | `GLOBAL_ACTION_HOME` | Disarm and hide before returning to the launcher. |
| Back | `GLOBAL_ACTION_BACK` | Keep the bar if the game stays in front. Remove it if Back leaves the game. |

At click time validate current eligibility and available system actions. Use `performGlobalAction` once. A failure must never trigger a second action. Handle ACTION_CANCEL, drag-out and multi-touch without stray taps. Give every button a content description and expose its button role.

**References** · [Window flags](https://developer.android.com/reference/android/view/WindowManager.LayoutParams) · [Visibility](https://developer.android.com/reference/android/view/WindowInsets) · [Global actions and overlays](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService) · [Host parameters](https://developer.android.com/reference/android/view/SurfaceControlViewHost.LayoutParams) · [Android 17 attachment](https://android.googlesource.com/platform/frameworks/base/+/android17-release/core/java/android/view/AccessibilityInteractionController.java#2044)

## 09 · Implementation sequence

Work in small, testable changes. A passing emulator experiment establishes feasibility only. The Samsung running the real game is the acceptance device.

### 1. Establish the baseline

Confirm the Android and One UI builds, three-button navigation mode, display size and zoom, Chrome version, game version and exact installed package. Disable the old Navigation Bar utility and unrelated bubbles or overlays during controlled tests. First record normal game launch, swipe reveal, app switching and Chrome permission behavior with Navbar absent.

### 2. Build a release-safe skeleton

Create the app module and pin the toolchain from section 05. Add the disclosure and service declaration. Create a separate debug-only full-screen test application with its own package and two screens for testing Back. Include a tappable circle just above the strip and a normal text field. Never give the test fixture the game’s package ID.

Set a build-time debug target to the fixture for emulator work. Provide a separate owner test variant targeting the game. Release must contain exactly the verified real target and no diagnostic UI, fake target or runtime package editor. Use different application IDs for debug and release. Enable only one service at a time.

### 3. Prove show and hide before implementing buttons

Start with an unmistakable inert 26 dp strip and a pure state machine. Collect only ephemeral transition categories and timing. Exercise target → launcher → target → Chrome → target, including rapid switches and app startup. Fail the experiment if a stale strip covers another app, if it loops, or if focus cannot be established reliably. Test section 08’s alternative when needed.

### 4. Wire actions and finish the visual design

Implement one tap per global action, disarm on exit and add the owner’s preferred icons. Test Back within the fixture first. Compare placement on the real map and profile, then tune constants. Re-run the transition suite with active buttons because their actions generate new window events.

### 5. Validate, then prepare an internal build

Run unit tests, lint, the Chrome experiment, transition timing and the device matrix. Inspect the merged release manifest and package contents. Keep signing credentials out of source control. Capture unresolved problems before producing the signed bundle.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintRelease :app:bundleRelease
```

These are proposed commands for a single `app` module with standard variants. Adjust task names if product flavors are introduced. No build commands have been run against a Navbar project yet.

## 10 · Acceptance tests

Use the companion CSV to capture actual results. Repeat the high-risk transitions on Android 17 with the debug fixture and on the Samsung with the real game. A successful global-action return value alone is insufficient. Observe the resulting UI.

| ID | Exercise | Required observation |
|---|---|---|
| A01 | Fresh install, decline, then enable | Declining leaves the service off. Enabling through Android works without an Appear on top request. Setup reports the current state. |
| A02 | Open the target cold, then from Recents | One strip appears at the correct edge on both paths. No flicker, stacking or manual start of Navbar. |
| A03 | Switch to another full-screen game, video, Chrome and Settings | No Navbar window or intercepted bottom taps in any destination. Return to the target and see exactly one strip. |
| A04 | Recents, Home and Back | Correct left-to-right actions. Back closes an in-game screen without losing the strip. Home and Recents hide it. Returning restores it. |
| A05 | Map, profile X and light surfaces | Game buttons above the strip work. White glyphs remain legible. No duplicate bar or unintended bottom gap. |
| A06 | Drag out, cancel, tap rapidly, use two fingers | No synthetic game taps, unintended repeats or global action after the target loses eligibility. |
| A07 | Reveal native bars, open a keyboard, pull down shade, show a permission dialog | No competing hit areas. System controls remain usable. Closing the interruption restores the correct state. |
| A08 | Chrome website permissions | Complete the four trials in section 11. Both choices work after leaving the game with the service enabled. |
| A09 | Lock, unlock, rotate, change display size | No bar on the lock screen. No stale dimensions or duplicate windows. Record any need to re-enter the game. |
| A10 | Split screen, secondary display or unsupported state | No misplaced controls or global actions over a different app. Defer release if the prototype cannot contain the strip safely. |
| A11 | Disable during use, restart service, kill idle process and reboot | No orphaned window. After rebind and game re-entry, functionality returns without restarting the phone. Explicitly disabling remains respected. |
| A12 | Long run and rapid transitions | Meet the proposed measurements in section 12. No crashes, ANRs, stuck strip, duplicate attachments or escalating resource use. |
| A13 | Inspect the release build and update in place | Only the intended target and service. No test fixture, extra grants, raw event logs or unrelated SDKs. Updates keep a usable setup path. |

### Automated coverage

Feed the pure policy repeated game events, target → Chrome → stale attach, self-noise, unknown package, lock → unlock, rebind and failed-action sequences. Assert at most one live view, zero actions from stale clicks and idempotent cleanup. Keep any automated button tests on the fixture. Verify the real game and sensitive prompts manually.

## 11 · Chrome and the Quick Settings decision

**Question.** Does Chrome accept notification permission taps immediately after switching away from Pokémon GO while Navbar’s accessibility service is still enabled?

Chromium’s Android permission dialog enables touch filtering. Its implementation considers obscured and partially obscured events. Android distinguishes a visible window covering the touch point from another window covering a different part of the receiving window. Android also treats some accessibility windows as trusted. The exact result depends on the window type, OS and Chrome build. A connected service alone is not evidence of an overlapping window.

### Reproduce the test

1. Install the test build. On an API 37 emulator with Chrome, use the separate full-screen fixture. On the Samsung, use the normal game. Enable Chrome notifications at the Android level, use a regular tab and turn off other overlays for the baseline.
2. On the development machine, use Python 3.9 or newer and Android SDK platform-tools. Run one command below from the extracted handoff. The phone requires explicit device selection and an authorized ADB connection.
3. At each prompt follow the terminal instructions. For the switch trials, confirm the bar is visibly present in the target first. Keep the service enabled. Press Enter to open Chrome, then tap **Request notifications** promptly and make the specified choice yourself.
4. Log the actual prompt, choice, warning and window removal. Reset the test site’s permission after each choice. Repeat with ordinary Recents switching and a Chrome tab already open.

```sh
python3 navbar-chrome-check.py
python3 navbar-chrome-check.py --serial YOUR_DEVICE_SERIAL
```

| Trial | Starting state | Expected result |
|---|---|---|
| C01 | Service disabled, Home | Allow returns `granted` without a warning. |
| C02 | Service disabled, Home | Block returns `denied` without a warning. |
| C03 | Service enabled, strip visible, switch to Chrome | Allow returns `granted` without a warning. |
| C04 | Service enabled, strip visible, switch to Chrome | Block returns `denied` without a warning. |

The script uses loopback HTTP, ADB reverse ports and fresh origins. It never sends a notification or answers a prompt. It does not verify attachment, grant Android permissions or install Navbar. Missing prompts, quiet UI, prior decisions and automatic denial are **inconclusive**. A baseline failure invalidates the comparison.

> **Decision.** If C01–C04 pass, omit the tile. If the strip lingers, fix removal first. If failures persist, repeat from Home with the service enabled and no prior game launch. Compare with the disabled baseline. A pause tile that only hides an already removed window would not fix a service-level restriction.

**Sources** · [Android MotionEvent](https://developer.android.com/reference/android/view/MotionEvent#FLAG_WINDOW_IS_PARTIALLY_OBSCURED) · [Chromium dialog model](https://github.com/chromium/chromium/blob/main/components/permissions/android/java/src/org/chromium/components/permissions/PermissionDialogModelFactory.java) · [Touch filter](https://github.com/chromium/chromium/blob/main/components/browser_ui/modaldialog/android/java/src/org/chromium/components/browser_ui/modaldialog/ModalDialogView.java) · [Trusted windows](https://developer.android.com/about/versions/12/behavior-changes-all#untrusted-touch-events)

## 12 · Timing, recovery and evidence

The owner asked for the fastest possible appearance and removal. No latency was measured. These are proposed targets for an initial build, subject to revision after real-device results. Prioritize removing a stale touch target over a fast show.

### Proposed first acceptance targets

| Measure | Target and interpretation |
|---|---|
| Warm appearance | 95th percentile at or below 150 ms from first visible target frame to first visible strip. Report cold launch separately and include the delay from the launch tap. |
| Disappearance | 95th percentile at or below 100 ms from first visible non-target frame to last strip frame. Count zero if it was already gone. No intentional hide delay or exit animation. |
| Interaction safety | Zero unintended global actions in other apps. No blocked permission taps attributable to Navbar. Safety failures outweigh an acceptable average. |
| Stability | At least 50 complete warm transitions, 5 cold launches, 30 minutes of normal play, one reboot and one update. Zero crashes, ANRs, stuck windows or required phone restarts during the run. |

### Measure what the user experiences

Use the same phone settings and consistent animation speed. For each warm cycle, note the destination and count frames from an external camera or an appropriate local recording of the fixture. A 60 fps sample has roughly 16.7 ms resolution. Keep the test independent of production capture permissions. Report sample size, median, p95 and worst case per direction. Sort measurements and use rank `ceil(0.95 × n)` for p95.

For debug builds, record only short-lived relative timing and categories such as TARGET, OTHER, UNKNOWN, ATTACH, FIRST_DRAW and REMOVE. Android event time and callback receipt can be compared using the uptime clock. A draw callback or removal request cannot prove which frame reached the display. Compare these internal intervals with the observed transition. Never store raw app history, text, screenshots or account data in Navbar.

### When something breaks

- **Bar missing after reconnect.** Check service binding and fresh evidence. Try leaving and reopening the target. Track whether this happens on Samsung power saving. Avoid a restart loop.
- **Bar sticks or flashes.** Check missed exits, event filtering, stale queued work and self-generated events. Compare elapsed times and actual attached-window count. Keep an explicit route to Android settings.
- **Process dies.** Release resources during normal teardown. On a fresh process never trust remembered visibility. Separate an OS restart from a user force-stop or revoked permission, which must be respected.
- **Last resort.** The owner can disable Navbar in Android Accessibility settings. Only revisit a quick pause control after reproducing a need and verifying that it would actually resolve it.

**Timing references** · [Event time](https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent#getEventTime()) · [Android clocks](https://developer.android.com/reference/android/os/SystemClock)

## 13 · Private distribution and open decisions

### Release path

1. Use a debug APK for the fixture and local testing. Sideloading is convenient but Android can restrict sensitive settings depending on installation source. Inspect the actual consent flow. Never weaken system protections to pass a test.
2. Confirm the final application ID and signing strategy before the first Play upload. Keep the debug ID distinct. Use Play App Signing and protect the upload key outside the repository. Increment `versionCode` for updates.
3. Prepare an Android App Bundle for the **internal testing track**. Limit the tester list to the owner’s Google account. After authorization to publish, share the opt-in link privately, install through Play and retest setup, service binding, Chrome and an in-place update.
4. Keep production, open and closed releases outside this plan. No public launch is needed for the proposed workflow. Creating the app listing, signing, inviting testers and publishing are separate actions that have not occurred.

### Can the owner stay on internal testing?

Google documents up to 100 testers on this track. The internal-testing guidance reviewed did not specify a fixed lifetime for an active release. That supports an ongoing personal test, without guaranteeing perpetual availability. **Internal app sharing** is a different mechanism with download links that expire after 60 days.

Google says internal tests may skip standard reviews. This is no guarantee of approval or permanent exemption. Recheck Play Console’s current declarations and the AccessibilityService policy before upload. This general navigation utility should not claim to be a disability-focused accessibility tool. Provide accurate disclosure, affirmative consent and any required declaration, review material or demonstration. If the Console blocks publication, record the exact reason and keep the local prototype separate.

### Decisions left for device evidence

| Decision | Default until proven otherwise |
|---|---|
| Which installed game edition? | Start with the recorded package. Verify the owner’s actual install. Do not add a general allowlist. |
| How tall and how dark? | Start at 26 dp and 20% teal. The owner judges readability, accidental taps and reach on the real phone. |
| What if event detection fails? | Hold release. Compare attachment strategies and disclose any proposed permission change before adopting it. |
| Is a quick control needed? | Omit unless a reproducible failure or owner need justifies one. An on/off tile cannot grant accessibility consent. |

**Release references** · [Internal test track](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en) · [Internal sharing](https://support.google.com/googleplay/android-developer/answer/9844679?hl=en) · [Accessibility policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) · [Restricted settings](https://support.google.com/android/answer/12623953?hl=en) · [Signing](https://developer.android.com/studio/publish/app-signing)

## 14 · Start the next session here

### Implementation brief to copy

> Build a personal Android 17 app called Navbar using the attached plan. Keep Samsung’s normal launch experience. Restore a tiny translucent teal strip with white Recents, Home and Back buttons, in that physical order, only while Pokémon GO is in front. Default to 26 dp and hardcoded styling. The release target is `com.nianticlabs.pokemongo` after device verification. Keep the interface to disclosure, status and Accessibility settings.
>
> Start with the narrow service configuration in section 06 and a separate debug-only full-screen target. Prove reliable appearance and removal before styling the buttons. Treat suspended, ambiguous or stale state as unsafe. Verify that another app never receives an unintended navigation action. Do not add screen reading, capture, gesture injection, polling, root, Shizuku, a custom launcher, a Quick Settings tile or an appearance editor.
>
> Run the unit tests and debug build. Test the fixture on an Android 17 emulator with Chrome if available. Run the four Chrome trials and the Samsung matrix wherever device access permits. Record actual results, untested cases, failures and assumptions separately. Deliver reviewable code, build instructions and repeatable evidence. Keep publishing, account access and signing secrets outside the implementation work.

### Evidence at handoff

| Item | Current status |
|---|---|
| Visual target | Based on Kyle’s supplied screenshots. The PDF strip is an original approximation. No screenshot assets or account information are needed in the app. |
| Platform and source review | Android, Samsung, Google Play and Chromium references are linked by topic. Device-dependent behavior is still open. Recheck mutable sources before shipping. |
| Existing Chrome helper | `navbar-chrome-check.py` is ready for manual use. Local HTTP handling, four simulated ADB paths, cleanup and 20 simulated JavaScript outcomes were checked. These checks do not exercise Android Chrome. |
| Emulator and hardware | An earlier attempt to obtain the Android 17 system image timed out in a workspace without KVM. No live Chrome result, One UI result, latency number or reliability result exists. |
| App and distribution | No Android project, APK, AAB, Play release or production account action was created in this planning work. |

### Deliverables for the next engineer

Keep the plan with the project. The companion ZIP includes the Markdown, readable PDF, existing Python helper and `Navbar-Test-Log.csv`. Copy rows for repetitions and record software versions. Mark each test PASS, FAIL, BLOCKED or NOT RUN with a reason. The first milestone is evidence that leaving the game consistently removes the strip without restarting anything.
