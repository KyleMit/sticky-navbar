#!/usr/bin/env python3
"""Manual Chrome permission check for Navbar. Python 3.9+ and Android SDK platform-tools.

Start a disposable Android 17 emulator with Chrome, finish Chrome setup, and ensure
Android permits Chrome notifications. Run python3 navbar-chrome-check.py
or specify the serial of a connected test device with --serial SERIAL.
Use regular Chrome tabs. Disable other overlays. Test after installing Navbar
or use another overlay app to rehearse the check. An emulator can use a
fullscreen test app if that app is the target in the Navbar debug build. This script installs nothing,
changes no Android settings, and never answers a permission dialog for you.
"""

import argparse
import contextlib
import os
from pathlib import Path
import shutil
import subprocess
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PAGE = """<!doctype html>
<html lang="en"><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Navbar · Chrome check</title>
<style>
:root{font:18px/1.45 system-ui;color:#153433;background:#f2f8f7}
body{max-width:26rem;margin:8vh auto;padding:0 1.2rem}
header{color:#09645d;letter-spacing:.1em;font-weight:650;font-size:.78rem}
h1{line-height:1.1;font-size:1.85rem}
button{background:#006b63;color:white;border:0;border-radius:1rem;
font:inherit;font-weight:600;padding:.9rem 1rem;width:100%}
button:disabled{background:#486863}
output{display:block;font-weight:600;margin:1rem 0}
small{color:#496662}
</style>
<header>NAVBAR / CHROME CHECK</header>
<h1 id="step"></h1>
<p id="action"></p>
<button disabled>Request notifications</button>
<output aria-live="polite"></output>
<small>This local page never sends notifications. Only count a tap if Chrome
showed a site prompt and accepted your choice without an overlay warning.
Reset the test site's permission in Chrome after the check.</small>
<script>
const button = document.querySelector("button"), result = document.querySelector("output");
const [trial, choice] = location.pathname.slice(1).split("/");
const allow = choice === "allow";
document.querySelector("#step").textContent = trial === "baseline" ?
    "Baseline · bar off" : "After leaving the game";
document.querySelector("#action").textContent = allow ?
    "Choose Allow on the site prompt." : "Choose Block or Don’t allow on the site prompt.";
if (!window.isSecureContext || !("Notification" in window)) {
    result.textContent = "Unavailable. Use Chrome on the local test address.";
} else if (Notification.permission !== "default") {
    result.textContent = "Already decided. Reset this site's notifications and reload.";
} else {
    button.disabled = false;
    button.onclick = async () => {
        button.disabled = true;
        result.textContent = "Waiting for Chrome…";
        try {
            const state = await Notification.requestPermission();
            result.textContent = "Chrome returned “" + state + "”. " +
                (state === (allow ? "granted" : "denied") ?
                "Expected result if you saw the prompt." : "Inconclusive. Retry with a fresh prompt.");
        } catch (e) {
            result.textContent = "Inconclusive. " + e.message;
        }
    };
}
</script></html>""".encode("utf-8")


class Page(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path not in {"/baseline/allow", "/baseline/block", "/switch/allow", "/switch/block"}:
            return self.send_error(404)
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(PAGE)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Security-Policy",
                         "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; frame-ancestors 'none'")
        self.end_headers()
        self.wfile.write(PAGE)

    def log_message(self, *_):
        pass


def find_adb():
    if shutil.which("adb"):
        return "adb"
    for home in [os.getenv("ANDROID_HOME"), os.getenv("ANDROID_SDK_ROOT"),
                 Path.home() / "Library/Android/sdk", Path.home() / "Android/Sdk"]:
        if home and (Path(home) / "platform-tools/adb").is_file():
            return str(Path(home) / "platform-tools/adb")
    raise SystemExit("Install Android SDK platform-tools or put adb on PATH.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--serial", help="Explicit test device serial. Defaults to a single emulator.")
    args = parser.parse_args()
    selector = ["-s", args.serial] if args.serial else ["-e"]
    command = [find_adb(), *selector]

    def adb(*parts):
        return subprocess.check_output(command + list(parts), text=True, timeout=20).strip()

    serial = adb("get-serialno")
    if not args.serial and not serial.startswith("emulator-"):
        raise SystemExit("To test a physical device, select it explicitly with --serial SERIAL.")
    command[1:] = ["-s", serial]
    print("Testing", serial, "on Android", adb("shell", "getprop", "ro.build.version.release"))
    print("Finish Chrome setup. Use a normal tab and allow Chrome notifications in Android.")
    print("Turn off unrelated overlays. Use a test device and reset each site's permission afterwards.")
    with ThreadingHTTPServer(("127.0.0.1", 0), Page) as http, contextlib.ExitStack() as cleanup:
        threading.Thread(target=http.serve_forever, daemon=True).start()
        cleanup.callback(http.shutdown)
        for trial in ("baseline", "switch"):
            for choice in ("allow", "block"):
                port = int(adb("reverse", "tcp:0", f"tcp:{http.server_port}"))
                if not 0 < port <= 65535:
                    raise SystemExit("Could not reserve an Android port.")
                cleanup.callback(adb, "reverse", "--remove", f"tcp:{port}")
                print(f"\n{trial.upper()} · {choice.upper()}")
                if trial == "baseline":
                    print("Disable the bar's service and start from the home screen.")
                else:
                    print("Enable the service. Open the target app and confirm the bar is visible.")
                    print("Keep that app in front. Leave the service enabled for the switch.")
                input("Press Enter to open Chrome now. ")
                url = f"http://127.0.0.1:{port}/{trial}/{choice}"
                info = adb("shell", "am", "start", "-W", "-a", "android.intent.action.VIEW",
                           "-d", url, "-p", "com.android.chrome")
                if "Error" in info:
                    raise SystemExit(info)
                print("Tap Request notifications. Record any overlay warning separately.")
                input("After checking the result and resetting the test permission, press Enter. ")
    print("\nCompare both choices with the baseline. A missing prompt is inconclusive.")


if __name__ == "__main__":
    try:
        main()
    except (KeyboardInterrupt, EOFError):
        raise SystemExit("Stopped.")
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired) as exc:
        raise SystemExit(f"ADB failed. Check the connection and Chrome installation. {exc}")
