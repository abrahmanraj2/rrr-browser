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

field = next((n for n in nodes() if n.get("class") == "android.widget.EditText"
              and "Search the web" in (n.get("text", "") + n.get("hint", "") + n.get("content-desc", ""))), None)
if field is None:
    print("::warning::Page search field not visible to uiautomator; keyboard not checked")
else:
    tap(field)
    time.sleep(5)
    screenshot("keyboard.png")
    if "mInputShown=true" not in adb("shell", "dumpsys", "input_method"):
        failures.append("Keyboard did not open for a page field")

log = adb("logcat", "-d")
report("logcat.txt", log)
for marker in ("attach failed", "BadTokenException", "FATAL EXCEPTION"):
    hits = [line for line in log.splitlines() if marker in line]
    if hits:
        failures.append(f"logcat has '{marker}': {hits[0]}")

for failure in failures:
    print("::error::" + failure)
sys.exit(1 if failures else 0)
