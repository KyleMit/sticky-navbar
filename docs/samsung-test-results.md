# Attached Samsung test results

On December 20, 2026, the attached Samsung SM-G990U1 reported Android 16 (API 36), One UI 8.0, and build `BP2A.250605.031.A3`. It runs Pokémon GO 0.441.2 (version code 2026121002), installed as `com.nianticlabs.pokemongo`, and Chrome 159.0.8154.81.

The debug-signed Navbar Owner Test APK built, installed, and opened successfully. It uses `io.github.kylemit.navbar.owner` and a minimum SDK of 36. In the initial test only the owner build used that minimum. The app now uses API 36 as the minimum for all build types. Owner lint reported zero errors, and all six policy unit tests passed in the initial test.

## Setup

The owner enabled Navbar through Android Accessibility settings, and Android bound the service. The updated setup screen displayed a checkmark beside **Accessibility service enabled** on the Samsung. On the emulator, the checkmark appeared, cleared, and reappeared as the service was toggled while the same setup activity stayed open. [Samsung setup screenshot](samsung-setup-enabled.png)

## Pokémon GO

The first run launched the real game but showed no persistent strip. Samsung’s launcher sent a non-fullscreen navigation-frame event after Pokémon GO gained focus. Navbar now disregards those specific frame events while it already has evidence that the target is in front. Samsung’s fullscreen Home and Recents events still go through the ordinary visibility rules.

On the revised build, Navbar attached to Pokémon GO and was removed on switching to Settings and Chrome. Returning to Pokémon GO attached a new strip. Five emulator switch checks also passed after the Samsung change.

## Isolated button test

The owner turned off the older Navigation Bar service and left Navbar Owner Test enabled. Pokémon GO could leave the top status bar visible while hiding Android’s bottom navigation bar. Navbar now checks the navigation bar, window caption, and keyboard insets before accepting taps. A visible top status bar alone leaves the strip touchable.

| Button | Result on the phone |
| --- | --- |
| Home | Opened Nova Launcher and removed the strip. Returning to Pokémon GO restored one touchable strip. |
| Recents | Opened Samsung’s recent apps overview and removed the strip. Returning to Pokémon GO restored one touchable strip. |
| Back | Closed Pokémon GO’s main menu. The game remained in focus with one Navbar strip. |

The inset change also passed four emulator app-switch checks. The strip remained untouchable with the fixture focused in split screen.

## System panel recovery

Tested over Pokémon GO 0.441.2 with Navbar Owner Test 0.1.0, including the latest inset recovery changes. The older Navigation Bar service was off. Android's window and input diagnostics confirmed each panel and whether one touchable Navbar strip was present after dismissal. Each trial started with a touchable strip and kept the same Pokémon GO task.

| Panel | While open | After dismissal |
| --- | --- | --- |
| Notification shade | Navbar was removed. | Closing the shade restored one touchable strip. |
| Volume controls | Navbar was removed. Pokémon GO kept focus. | Navbar stayed missing for at least six seconds after the volume panel timed out, twice. Showing the panel left media volume unchanged. |
| Power menu | Navbar was removed. | Back closed the Phone options menu and returned directly to Pokémon GO with one touchable strip. The menu was opened through Quick Settings. |
| Edge panel | The expanded Samsung panel took focus. Navbar stayed attached. | Back collapsed the panel and returned focus to Pokémon GO with one touchable strip. |
| Game Booster | Samsung's panel appeared above Pokémon GO while the game kept focus. | Tapping the backdrop closed the panel. Navbar stayed missing for six seconds on the first trial and eight on the second. |

Opening and closing the notification shade restored Navbar after both failures without an app switch or service restart. The debug trace showed Navbar removing its strip during the volume and Game Booster sequences and receiving a qualifying Pokémon GO event only after the shade closed. The process stayed alive through the repeat trials.

## Automatic volume and Game Booster recovery

On the same Samsung, the volume popup and Game Booster opened without taking focus from Pokémon GO. Dismissing them sent no new Pokémon GO window event. The new build preserves the confirmed fullscreen state across these specific window events and continues checking the system insets. The service uses its existing accessibility access.

The Android 17 emulator passed the volume recovery and foreground-switch checks before the final owner APK was installed on the Samsung. In three compact volume trials, two expanded volume trials, and three Game Booster trials, one touchable strip was already present when the panel closed. Both volume panels timed out, and tapping the backdrop dismissed Game Booster. The tests stayed in the same Pokémon GO task with the shade closed, the media volume at its original level, and the same Navbar service process. [Emulator results](emulator-results.md#volume-panel-recovery)

## Panel and navigation regression on the recovery build

The installed owner APK matched the workspace APK used for the volume and Game Booster fix. The retest used Pokémon GO 0.441.2 on the same Samsung with the older Navigation Bar service off.

| Panel | Dismissal result | Back | Home | Recents |
| --- | --- | --- | --- | --- |
| Notification shade | Navbar was removed while the shade was open and returned on dismissal. | Pass | Pass | Pass |
| Power menu | Navbar was removed while Phone options was open and returned after pressing Back. | Pass | Pass | Pass |
| Edge panel | Navbar stayed attached. Back dismissed the panel and restored game focus with one touchable strip. | Pass | Pass | Pass |

After each panel, the Navbar Back button closed the Pokémon GO main menu. Home opened Nova Launcher and Recents opened Samsung’s overview. Both exits removed the strip, and reopening the existing game task restored exactly one touchable strip. All nine taps produced the matching Navbar service action in the debug log.

### Secure lock and unlock

The Samsung was securely locked with Pokémon GO open. Navbar was absent while the display was off and while the secure lock screen was visible. After the owner unlocked normally, the first sample of the same Pokémon GO task already had one touchable strip. It remained touchable on the following check. The app stayed in the same task throughout the trial, and the Navbar service process stayed running.

## Game Booster Touch protection

Navbar went missing after Samsung automatically activated Touch protection while Pokémon GO was idle. When protection ended, the game still had focus and Android sent no new Pokémon GO window event. Opening and closing the notification shade restored the strip in the same task.

The fix keeps the existing strip hidden and untouchable during Touch protection. It observes the Samsung Touch protection setting and briefly waits for the covering window to close before restoring input. App switches still clear foreground evidence. The fix uses the existing service access. [Samsung’s Touch protection instructions](https://www.samsung.com/latin_en/support/apps-services/how-to-use-touch-protection-in-the-game-booster-app/)

On the Android 17 emulator, simulated protection suspended and restored the same input window. Rapid reactivation kept it disarmed, and clearing protection after switching apps left the strip absent. On the Samsung, three actual Touch protection cycles kept the strip untouchable while active and restored the same touchable strip after dragging the lock icon, with Pokémon GO in the original task throughout.
