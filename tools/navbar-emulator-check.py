#!/usr/bin/env python3
"""Check fixture app switching and process recovery on an Android 16 or 17 emulator."""

import argparse
import re
import subprocess
import time

TARGET = "io.github.kylemit.navbar.fixture"
FIXTURE = "io.github.kylemit.navbar.fixture.FixtureActivity"
NAVBAR = "io.github.kylemit.navbar.debug"
SERVICE = f"{NAVBAR}/io.github.kylemit.navbar.NavbarService"
STRIP_WINDOW = re.compile(r"^  Window #\d+ Window\{(\S+) u\d+ Navbar strip\}:", re.MULTILINE)
WINDOW_FLAGS = re.compile(r"^\s+fl=([^\n]+)", re.MULTILINE)
FOCUSED_WINDOW = re.compile(r"mCurrentFocus=Window\{\S+ u\d+ ([^}\s]+)\}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="Emulator serial, such as emulator-5554")
    parser.add_argument("--warm", type=int, default=50, help="Number of warm round trips")
    parser.add_argument("--cold", type=int, default=5, help="Number of cold fixture launches")
    parser.add_argument("--recovery", action="store_true", help="Kill only Navbar's debug process and check rebind and window cleanup")
    args = parser.parse_args()
    if not re.fullmatch(r"emulator-\d+", args.serial):
        parser.error("Select a disposable emulator.")
    if args.warm < 0 or args.cold < 0:
        parser.error("Repetition counts must be non-negative.")

    def shell(*command):
        return subprocess.check_output(
            ["adb", "-s", args.serial, "shell", *command], text=True, stderr=subprocess.STDOUT, timeout=15
        )

    def start(package):
        output = shell("am", "start", "-n", f"{package}/{FIXTURE}")
        if "Error" in output:
            raise RuntimeError(output.strip())

    def window_state():
        state = shell("dumpsys", "window")
        focused = FOCUSED_WINDOW.search(state)
        component = focused.group(1) if focused else ""
        strips = list(STRIP_WINDOW.finditer(state))
        if len(strips) > 1:
            raise AssertionError(f"{len(strips)} Navbar windows; focused window is {component}")
        if not strips:
            return component, None, False

        strip = strips[0]
        details = state[strip.end():].split("\n  Window #", 1)[0]
        flags = WINDOW_FLAGS.search(details)
        armed = "mHasSurface=true" in details and flags is not None and "NOT_TOUCHABLE" not in flags.group(1)
        return component, strip.group(1), armed

    def require_window(expected_package, expected_count):
        deadline = time.monotonic() + 4
        consecutive = 0
        while time.monotonic() < deadline:
            component, strip, armed = window_state()
            count = int(strip is not None)
            if component.startswith(expected_package + "/") and count == expected_count and (count == 0 or armed):
                consecutive += 1
                if consecutive == 2:
                    return strip
            else:
                consecutive = 0
            time.sleep(0.13)
        raise AssertionError(f"Expected {expected_package} and {expected_count} strip(s), saw {component}, {count} strip(s), armed={armed}")

    def check_process_recovery(package, control):
        start(package)
        on_target = package == TARGET
        old_window = require_window(package, int(on_target))
        old_pid = shell("pidof", NAVBAR).strip()
        if not old_pid.isdecimal():
            raise AssertionError(f"Expected one Navbar process, got {old_pid!r}")

        started = time.monotonic()
        shell("run-as", NAVBAR, "kill", "-9", old_pid)
        while time.monotonic() - started < 15:
            new_pid = shell(f"pidof {NAVBAR} || true").strip()
            component, strip, armed = window_state()
            if not component.startswith(package + "/") or (not on_target and strip):
                raise AssertionError(f"Unexpected window state after killing Navbar: {component}, strip={strip}")
            if new_pid.isdecimal() and new_pid != old_pid and (not old_window or strip != old_window):
                break
            time.sleep(0.2)
        else:
            raise AssertionError("Android did not replace the Navbar process and clear its old window")

        context = "in the fixture" if on_target else "outside the fixture"
        print(f"PASS process rebind {context} in {time.monotonic() - started:.2f}s; strip armed at rebind={armed}", flush=True)
        start(control)
        require_window(control, 0)
        start(TARGET)
        require_window(TARGET, 1)
        print("PASS one touchable strip after returning to the fixture", flush=True)

    enabled = shell("settings", "get", "secure", "enabled_accessibility_services").strip()
    if SERVICE not in enabled.split(":"):
        parser.error("Install the debug APK and both fixture APKs, then turn on Navbar Fixture Test in Accessibility settings.")
    if shell("getprop", "ro.build.version.sdk").strip() not in {"36", "37"}:
        parser.error("Use an Android 16 (API 36) or Android 17 (API 37) emulator.")

    control = TARGET + ".control"
    start(control)
    require_window(control, 0)
    for index in range(args.cold + args.warm):
        cold = index < args.cold
        if cold:
            shell("am", "force-stop", TARGET)
        start(TARGET)
        require_window(TARGET, 1)
        if index % 2 == 0:
            start(control)
            require_window(control, 0)
        else:
            shell("am", "start", "-a", "android.settings.SETTINGS")
            require_window("com.android.settings", 0)
        print(f"PASS {'cold' if cold else 'warm'} cycle {index + 1}", flush=True)

    if args.recovery:
        check_process_recovery(TARGET, control)
        check_process_recovery(control, control)

    print("These are WindowManager surface and input checks. Measure visible frame latency separately.")


if __name__ == "__main__":
    main()
