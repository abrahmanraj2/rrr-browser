"""Emulator smoke test: four profile windows attach and a page field opens the keyboard."""
import base64
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.nexa.multibrowser.debug"


def adb(*args):
    return subprocess.run(["adb", *args], capture_output=True, text=True, errors="replace").stdout


def nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    try:
        return list(ET.fromstring(adb("shell", "cat", "/sdcard/ui.xml")).iter("node"))
    except ET.ParseError:
        return []


def tap(node):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))


def report(name, text):
    with open(f"report/{name}", "w") as f:
        f.write(text)


def screenshot(name):
    png = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout
    with open(f"report/{name}", "wb") as f:
        f.write(png)
    # Also in the job log, so it can be read where artifacts cannot be downloaded.
    data = base64.b64encode(png).decode()
    print(f"BEGIN-PNG {name}")
    for i in range(0, len(data), 4000):
        print("PNG:" + data[i:i + 4000])
    print(f"END-PNG {name}")


os.makedirs("report", exist_ok=True)
failures = []
print(adb("install", "-r", sys.argv[1]))
adb("logcat", "-c")
adb("shell", "am", "start", "-W", "-n", f"{PKG}/com.nexa.multibrowser.MainActivity")
time.sleep(20)

tabs = next((n for n in nodes() if n.get("text") == "Tabs"), None)
if tabs is None:
    failures.append("Tabs button not found")
else:
    tap(tabs)
    time.sleep(20)
screenshot("tabs.png")

processes = adb("shell", "ps", "-A")
report("processes.txt", processes)
for i in range(1, 5):
    if f"{PKG}:p{i}" not in processes:
        failures.append(f"Profile process :p{i} is not running")

windows = adb("shell", "dumpsys", "window", "windows")
report("windows.txt", windows)
# Dialog windows are named by the bare package, the Activity by package/class.
for line in windows.splitlines():
    if re.search(r"Window #|mAttrs=|Frame|mHasSurface|isVisible", line):
        print("WIN", line.strip()[:220])
count = len(re.findall(r"Window #\d+ Window\{[^}]*%s[/}]" % re.escape(PKG), windows))
print("app windows:", count)
if count < 5:
    failures.append(f"Expected the Activity and 4 profile windows, found {count}")
for line in adb("logcat", "-d").splitlines():
    if re.search(r"NexaProfile|NexaNative|AndroidRuntime|BadToken|WindowManager.*nexa", line):
        print("LOG", line[:300])

def keyboard_shown():
    return "mInputShown=true" in adb("shell", "dumpsys", "input_method")


def shell(command, wait):
    adb("shell", command)
    time.sleep(wait)


# Profile isolation: one WebView data directory per profile process.
dirs = adb("shell", "run-as", PKG, "ls", ".")
print("data dirs:", dirs.split())
for i in range(1, 5):
    if f"app_webview_nexa_p{i}" not in dirs:
        failures.append(f"WebView data directory for profile {i} is missing")

# Coordinates are for the pixel_6 profile (1080x2400) used by the workflow.
def check_keyboard(name, x, y):
    shell(f"input tap {x} {y}", 6)
    shown = keyboard_shown()
    print(name, "page field keyboard:", shown)
    screenshot(f"keyboard_{name}.png")
    if not shown:
        failures.append(f"Keyboard did not open for the page field in {name}")
    else:
        shell("input text hello", 3)
        screenshot(f"typed_{name}.png")
        shell("input keyevent 111", 4)  # ESC closes the keyboard


check_keyboard("W1", 200, 800)
shell("input tap 846 1363", 8)  # W4 Home button: reload so the page is unscrolled
check_keyboard("W4", 730, 1790)

# A shortcut card is an ordinary page link.
shell("input tap 316 1363", 8)  # W3 Home button
shell("input tap 180 1960", 15)
screenshot("link.png")

# Address bar in W2, then a real sign-in page.
shell("input tap 700 286", 4)
shell("input keycombination 113 29", 1)  # Ctrl+A
shell("input text m.facebook.com", 2)
shell("input keyevent 66", 25)
shell("input keyevent 111", 4)
screenshot("login.png")

def window_count():
    dump = adb("shell", "dumpsys", "window", "windows")
    return len(re.findall(r"Window #\d+ Window\{[^}]*%s[/}]" % re.escape(PKG), dump))


# Leave the app and come back.
shell("input keyevent 3", 15)
shell(f"am start -W -n {PKG}/com.nexa.multibrowser.MainActivity", 15)
print("app windows after return:", window_count())
screenshot("resume.png")
if window_count() < 5:
    failures.append("Profile windows did not come back after returning to the app")

# A profile process killed by the system must come back with its page.
pid = adb("shell", "pidof", f"{PKG}:p3").strip()
shell(f"run-as {PKG} kill -9 {pid}", 20)
new_pid = adb("shell", "pidof", f"{PKG}:p3").strip()
print("p3 pid:", pid, "->", new_pid, "windows:", window_count())
screenshot("restore.png")
if not new_pid or new_pid == pid or window_count() < 5:
    failures.append("Profile 3 did not recover after its process was killed")

log = adb("logcat", "-d")
report("logcat.txt", log)
for marker in ("attach failed", "BadTokenException", "FATAL EXCEPTION"):
    hits = [line for line in log.splitlines() if marker in line]
    if hits:
        failures.append(f"logcat has '{marker}': {hits[0]}")

for failure in failures:
    print("::error::" + failure)
sys.exit(1 if failures else 0)
