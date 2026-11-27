"""Exercise SAF, Android share-in, MediaStore and outbound Sharesheet on a test AVD."""
import argparse
import hashlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("adb")
parser.add_argument("serial")
parser.add_argument("fixture", type=Path)
args = parser.parse_args()
base = [args.adb, "-s", args.serial]
package = "dev.piczipto.android"

def adb(*cmd, data=None):
    return subprocess.run([*base, *cmd], input=data, check=True, capture_output=True).stdout

def shell(*cmd):
    return adb("shell", *cmd).decode().strip()

def wait_node(matches, timeout=30):
    end = time.monotonic() + timeout
    while time.monotonic() < end:
        raw = shell("uiautomator", "dump", "/data/local/tmp/piczipto-tree.xml")
        if "dumped" in raw:
            tree = ET.fromstring(shell("cat", "/data/local/tmp/piczipto-tree.xml"))
            for n in tree.iter("node"):
                if matches(n.attrib):
                    return n.attrib
        time.sleep(.25)
    raise RuntimeError("Expected UI element missing")

def label(value):
    return wait_node(lambda n: value in (n["text"], n["content-desc"]))

def tap(node):
    x, y, x2, y2 = map(int, re.findall(r"\d+", node["bounds"]))
    shell("input", "tap", str((x+x2)//2), str((y+y2)//2))

filename = "PicZipTo-Test-" + str(time.time_ns()) + args.fixture.suffix
mime = "image/heic" if args.fixture.suffix == ".heic" else "image/jpeg"
collection = "content://media/external/images/media"
shell("content", "insert", "--uri", collection, "--bind", "_display_name:s:"+filename,
      "--bind", "mime_type:s:"+mime, "--bind", "relative_path:s:Pictures/")
row = shell("content", "query", "--uri", collection, "--projection", "_id", "--where", "\"_display_name='"+filename+"'\"")
uri = collection + "/" + re.search(r"_id=(\d+)", row).group(1)
source = args.fixture.read_bytes()
adb("shell", "content", "write", "--uri", uri, data=source)
try:
    shell("input", "keyevent", "KEYCODE_WAKEUP")
    shell("wm", "dismiss-keyguard")
    shell("am", "force-stop", package)
    shell("am", "start", "-n", package+"/.MainActivity")
    tap(label("Foto auswählen"))
    wait_node(lambda n: "documentsui" in n["package"] or "photopicker" in n["package"])
    shell("input", "keyevent", "KEYCODE_BACK")
    shell("am", "start", "-n", package+"/.MainActivity", "-a", "android.intent.action.SEND",
          "-t", mime, "--eu", "android.intent.extra.STREAM", uri, "--grant-read-uri-permission", "-d", uri)
    label("JPG-Vorschau")
    tap(label("Speichern"))
    # A new, independently readable MediaStore row must appear.
    saved = ""
    for _ in range(30):
        rows = shell("content", "query", "--uri", collection, "--projection", "_id:_display_name:date_added",
                     "--where", "\"relative_path='Pictures/PicZipTo/'\"", "--sort", "\"_id DESC\"")
        match = re.search(r"_id=(\d+), _display_name=PicZipTo-", rows)
        if match:
            saved = collection + "/" + match.group(1)
            break
        time.sleep(.2)
    assert saved
    output = adb("exec-out", "content", "read", "--uri", saved)
    assert output[:2] == b"\xff\xd8" and output[-2:] == b"\xff\xd9"
    tap(label("Teilen"))
    wait_node(lambda n: "resolver" in n["package"] or n["package"] == "android" and "chooser" in n["resource-id"])
    assert hashlib.sha256(adb("exec-out", "content", "read", "--uri", uri)).digest() == hashlib.sha256(source).digest()
    print(args.serial, mime, "picker, ACTION_SEND, preview, MediaStore, Sharesheet and original SHA-256 passed;", len(output), "output bytes")
    shell("input", "keyevent", "KEYCODE_BACK")
    # Only remove the synthetic rows created by this test.
    shell("content", "delete", "--uri", saved)
finally:
    shell("content", "delete", "--uri", uri)
