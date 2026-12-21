# Emulator test results

Tested December 20, 2026 on a Pixel 8 AVD with the API 37 Google APIs ARM64 image (revision 8, build `CE2A.260420.051.A3`), three-button navigation, 1080 × 2400 at 420 dpi, Navbar 0.1.0 debug, and Chrome 145.0.7632.218. The fullscreen test and control apps were local fixtures.

## Mirrored navigation order

The AVD now uses **Recents, Home, Back**, matching the owner’s Samsung layout and the overlay. This is Android’s native three-button order setting. A right-side tap in Android Settings went Back. With both bars visible over the fixture profile, a tap at the right-side Back position closed the profile. Tapping the left-side position opened Recents. The action trace identified Navbar as the recipient for the two overlap taps. [Emulator setting](emulator/mirrored-navigation-setting.png) · [Aligned bars](emulator/mirrored-navigation-overlap.png)

## Accepted emulator limitations

The owner accepts both behaviors. Workarounds are optional improvements, and A07 records the original test result.

Swiping inward from the bottom edge temporarily showed the native Android buttons over the fullscreen fixture. Both rows remained visible. With the AVD’s original Back-left order, tapping the native Back glyph at approximately (230, 2339) opened Recents through Navbar. The mirrored order matches the actions under the two rows at the tested positions. The two bars still share touch space. [Fixture strip](emulator/fixture-strip.png) · [Transient navigation overlap](emulator/transient-navigation-overlap.png)

The strip suppressed input for ordinary navigation insets. The swipe reveal did not provide a usable inset change to that overlay, including in a separate build that checked all public system-bar inset types. Android’s inset policy can adjust the visibility dispatched to windows during transient reveals. [AOSP InsetsPolicy](https://android.googlesource.com/platform/frameworks/base/+/master/services/core/java/com/android/server/wm/InsetsPolicy.java)

A separate reproduction left a live, touchable strip over the fixture’s Android notification permission prompt. Android reported the permission controller as the focused window, while WindowManager still showed the Navbar surface and the service recorded no removal. Tapping the left strip opened Recents. The final mirrored build again retained the window immediately after opening the prompt. Leaving the task and returning removed it in that run. [Permission dialog overlap](emulator/permission-dialog-overlay.png)

The minimal service also received an undefined window ID even for fullscreen fixture events. The prototype uses fullscreen window-event hints and no interactive window capability. A per-window surface experiment would need a usable window ID. Foreground and multi-window behavior still need broader device testing.

## Chrome website permissions

The supplied loopback page used four fresh ADB reverse origins per run. All four trials passed on both the initial and final mirrored builds. Chrome notifications were enabled in Android and Chrome ran signed out. Both switch trials started from the fixture with the strip present and the Navbar service enabled. The actual Navbar window was absent when Chrome displayed the prompt.

| Trial | Site prompt choice | JavaScript result | Overlay warning |
| --- | --- | --- | --- |
| C01, service disabled | Allow | `granted` | None |
| C02, service disabled | Block | `denied` | None |
| C03, switched from fixture | Allow | `granted` | None |
| C04, switched from fixture | Block | `denied` | None |

## Recovery and display scope

Locking the AVD removed the strip. Unlocking with the fixture still active brought it back. Landscape removed it, and returning to portrait required a fresh fixture entry. A density change recreated one strip at the new density. Keyboard and notification shade dismissal restored the strip.

Disabling the service removed the window. Android rebound it after a debug-process kill and after a reboot. After the reboot, the AVD remembered its temporary secondary-display setting. Explicitly launching a new fixture task on display 0 restored the strip. The secondary-display fixture and picture-in-picture had zero Navbar windows in the tested states. In split screen, checking display-wide navigation and caption insets kept the fixture’s strip transparent and flagged `NOT_TOUCHABLE`. Focusing Settings removed its window. Attachments and brief inset transitions can schedule up to two checks after the native bars start moving. Arming or detaching the strip cancels pending checks. The second check restored input after the notification shade’s longer dismissal animation in three consecutive emulator cycles. [Split-screen result](emulator/split-screen.png)

### Process loss and battery settings

Android manages the Accessibility service binding and can reclaim its process under memory pressure. The emulator check simulates process loss by killing only Navbar’s debug process. Android removed the dead process’s strip and rebound the service in about 1.4 seconds in the fixture and 4.3 seconds in the control app. The control app remained clear when it was in front. Returning to the fixture restored exactly one touchable strip. A restart into the same fullscreen activity can leave the strip hidden until Android delivers a fresh window event. [Android process lifecycle](https://developer.android.com/guide/components/activities/process-lifecycle) · [Accessibility service lifecycle](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService)

With default battery settings, forced deep Doze kept the strip absent while the emulator slept. Waking into the same fixture restored the strip directly in one run and required an app switch in another. Switching away and back restored the strip without re-enabling the service. Battery optimization exemptions address Doze and App Standby restrictions such as network access and wake locks. Android’s memory-pressure process decisions still apply. [Android power-management guidance](https://developer.android.com/training/monitoring-device-state/doze-standby)

### Volume panel recovery

On the API 37 emulator, the volume-key event opened a dialog while the fullscreen fixture kept focus. The baseline build removed Navbar, and the dialog timed out without sending a new fixture event. The revised build kept one touchable strip across two final volume cycles. Switching to the control app with the volume dialog still open removed the strip. Notification shade dismissal still restored it.

An earlier build with the same emulator volume rule also passed three cold and ten warm app-switch cycles and both process-rebind checks. Eight unit tests passed on the final build, and debug and owner lint passed. Game Booster was exercised on the Samsung. [Samsung panel retest](samsung-test-results.md#automatic-volume-and-game-booster-recovery)

## Repeated transitions

A six-cycle stress check used the actual Navbar buttons and selected the fixture card in Recents. Back closed the fixture’s profile on all six runs. Home and Recents removed the strip on each exit, and reopening the fixture restored it. Opening and dismissing the keyboard suspended and restored strip input. Back from the fixture’s root screen cleared Navbar. On the build with transition rechecks, 5 cold launches, 50 warm round trips, and both process-recovery cases passed. Android’s emulator crash buffer had no Navbar entry during the check.

The baseline smoke check passed 5 cold launches and 50 warm round trips alternating between the fixture, a second fullscreen app, and Settings. Every sampled fixture state had one Navbar window, and the other app states had zero. [Per-run observations](emulator/transition-observations.csv)

| In-process interval | Samples | Median | p95 | Worst |
| --- | ---: | ---: | ---: | ---: |
| Eligible window event to armed overlay, cold | 5 | 13 ms | 18 ms | 18 ms |
| Eligible window event to armed overlay, warm | 50 | 9 ms | 29 ms | 34 ms |
| Non-target event to window removal request | 55 | 18 ms | 53 ms | 68 ms |

These intervals begin at the service callback. They measure work inside the app and exclude delay before the event or until the compositor presents the result.

In the earlier mirrored timing run, a stricter check confirmed that the window had a surface and accepted input. All 5 cold and 15 warm round trips passed. The appearance p95 was 283 ms cold and 27 ms warm. The removal p95 was 34 ms. That build used a single delayed inset check to keep the strip disarmed while native bars were still reported. [Mirrored timing observations](emulator/mirrored-transition-observations.csv)

A separate 540 × 1200 emulator recording sampled eight warm fixture/Settings round trips. Using stable color probes in the fixture body and the teal strip, the observed appearance difference had a 0 ms median and a 108 ms p95 and worst case. The strip probe cleared no later than the fixture body probe in all eight exits. The recording measures the sampled color changes during transitions. Acceptance timing from the first visible content frame on the Samsung remains pending.

## Build checks

The debug APK, debug-signed owner APK, fullscreen and control APKs, and unsigned release AAB built. Six local Kotlin policy tests passed. Debug and release lint reported zero errors with an advisory about the intentionally pinned Gradle version. The merged release manifest contains one accessibility service, protected by its bind permission, with zero requested permissions. The bundled DEX contains the proposed Pokémon GO package and has no fixture target.

The [acceptance log](Navbar-Test-Log.csv) records individual observations and remaining checks. Pokémon GO, Samsung One UI and Play installation are outside this emulator run.

## Android 16 and 17 compatibility

The same Navbar debug APK and fixture APKs ran on a disposable Android 16 API 36 AVD and the existing Android 17 API 37 AVD. Each passed two cold and six warm app-switch cycles and both process-rebind scenarios. The Android 16 setup screen reported the service enabled after the normal setup and confirmation flow.

The Android 16 test image used the native Back, Home, Recents order. The Android 17 AVD used the reversed native order that matches Navbar. The Samsung running Android 16 already had the matching production-target owner code installed.

The debug, owner and release APK manifests declare minimum API 36 and target API 37. The release bundle built, all nine unit tests passed, and lint found no newer-API calls at the new minimum. A separate build of the owner app and fixture against the Android 16 SDK also succeeded.
