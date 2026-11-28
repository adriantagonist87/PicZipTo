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
parser.add_argument("--probe", action="store_true", help="Use the installed androidTest app as sender and recipient")
parser.add_argument("--encoder", choices=["Jpegli", "Fallback"], help="Select the balanced profile and a size target through the UI")
parser.add_argument("--probe-package", default="dev.piczipto.android.debug.test", help="Application ID of the test-only sharesheet probe")
parser.add_argument("--photo-gps", choices=["allow", "deny", "granted"], help="Check a geotagged synthetic JPEG shared from MediaStore")
parser.add_argument("--restore", action="store_true", help="Reopen the task after Android kills the background process")
parser.add_argument("--rotate", action="store_true", help="Check result across landscape rotation")
parser.add_argument("--compare", action="store_true", help="Exercise the synchronized comparison and inline compression settings")
parser.add_argument("--multi", action="store_true", help="Share two images through the test APK and Android chooser")
args = parser.parse_args()
if args.multi and not args.probe:
    parser.error("--multi requires --probe")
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

def label(value, timeout=30):
    return wait_node(lambda n: value in (n["text"], n["content-desc"]), timeout)

def chooser_target(name):
    try:
        return label(name, 4)
    except RuntimeError:
        size = re.findall(r"(\d+)x(\d+)", shell("wm", "size"))[-1]
        w, h = map(int, size)
        shell("input", "swipe", str(w//2), str(h*3//4), str(w//2), str(h//5), "350")
        return label(name)

def tap(node):
    x, y, x2, y2 = map(int, re.findall(r"\d+", node["bounds"]))
    shell("input", "tap", str((x+x2)//2), str((y+y2)//2))

def find_control(matches, down=True):
    for _ in range(10):
        try:
            return wait_node(matches, 1)
        except RuntimeError:
            scroll = wait_node(lambda n: n["scrollable"] == "true")
            x, y, x2, y2 = map(int, re.findall(r"\d+", scroll["bounds"]))
            near, far = y + (y2-y)//5, y2 - (y2-y)//5
            start, end = (far, near) if down else (near, far)
            shell("input", "swipe", str((x+x2)//2), str(start), str((x+x2)//2), str(end), "280")
    raise RuntimeError("Control not found after scrolling")

filename = "PZT-" + str(time.time_ns())[-10:] + args.fixture.suffix
second_name = "PZT-QA-second-" + Path(filename).stem + ".jpg"
mime = "image/heic" if args.fixture.suffix == ".heic" else "image/jpeg"
collection = "content://media/external/images/media"
shell("content", "insert", "--uri", collection, "--bind", "_display_name:s:"+filename,
      "--bind", "mime_type:s:"+mime, "--bind", "relative_path:s:Pictures/")
row = shell("content", "query", "--uri", collection, "--projection", "_id", "--where", "\"_display_name='"+filename+"'\"")
uri = collection + "/" + re.search(r"_id=(\d+)", row).group(1)
source = args.fixture.read_bytes()
adb("shell", "content", "write", "--uri", uri, data=source)
if args.photo_gps:
    # Finish indexing the synthetic row before testing MediaStore's redacted view.
    shell("content", "call", "--uri", "content://media", "--method", "scan_file",
          "--arg", "/storage/emulated/0/Pictures/" + filename)
picker_file = "/sdcard/Download/" + filename
if args.probe:
    adb("push", str(args.fixture), picker_file)
    shell("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", "file://" + picker_file)
try:
    shell("input", "keyevent", "KEYCODE_WAKEUP")
    shell("wm", "dismiss-keyguard")
    shell("am", "force-stop", package)
    shell("am", "start", "-f", "0x10008000", "-n", package+"/.MainActivity")
    if args.encoder:
        tap(label("Einstellungen"))
        tap(wait_node(lambda n: "▾" in n["text"] and any(n["text"].startswith(p) for p in ("Schnell", "Ausgewogen", "Maximale", "Benutzerdefiniert"))))
        tap(label("Ausgewogen"))
        for _ in range(5):
            try:
                method = wait_node(lambda n: "▾" in n["text"] and ("Manuelle Qualität" in n["text"] or "Ziel-Dateigröße" in n["text"]), 2)
                if "Manuelle Qualität" in method["text"]:
                    tap(method)
                    tap(label("Ziel-Dateigröße"))
                break
            except RuntimeError:
                size = re.findall(r"(\d+)x(\d+)", shell("wm", "size"))[-1]
                w, h = map(int, size)
                shell("input", "swipe", str(w//2), str(h*3//4), str(w//2), str(h//3), "300")
        else:
            raise RuntimeError("Target-size control missing")
        tap(label("Übernehmen"))
        wait_node(lambda n: "Ausgewogen" in n["text"] and "Ziel" in n["text"])
        shell("am", "force-stop", package)
        shell("am", "start", "-f", "0x10008000", "-n", package+"/.MainActivity")
        wait_node(lambda n: "Ausgewogen" in n["text"] and "Ziel" in n["text"])
    tap(label("Foto auswählen"))
    wait_node(lambda n: "documentsui" in n["package"] or "photopicker" in n["package"])
    if args.probe:
        tap(wait_node(lambda n: n["content-desc"] in ("Show roots", "Navigation öffnen", "Stammverzeichnisse anzeigen")))
        tap(wait_node(lambda n: n["text"] == "Downloads"))
        tap(wait_node(lambda n: n["text"] == filename or filename in n["content-desc"]))
        label("JPG-Vorschau")
        extra = ["--es", "qaSecondFilename", second_name] if args.multi else []
        shell("am", "start", "-n", args.probe_package+"/dev.piczipto.qa.ShareProbe", "-a", "dev.piczipto.qa.SEND",
              "-t", "image/*" if args.multi else mime, "--eu", "android.intent.extra.STREAM", uri,
              "--grant-read-uri-permission", "-d", uri, *extra)
        tap(chooser_target("PicZipTo"))
    else:
        shell("input", "keyevent", "KEYCODE_BACK")
        shell("am", "start", "-n", package+"/.MainActivity", "-a", "android.intent.action.SEND",
              "-t", mime, "--eu", "android.intent.extra.STREAM", uri, "--grant-read-uri-permission", "-d", uri)
    label("JPG-Vorschau")
    if args.multi:
        label("Bild 1 von 2")
        tap(label("Weiter"))
        label("Bild 2 von 2")
        label("Fertiges JPG")
        tap(label("Zurück"))
        label("Bild 1 von 2")
    label("Fertiges JPG")
    if args.compare:
        tap(label("Vergleichen"))
        label("Original")
        label("1:1 JPG")
        tap(label("Vergrößern"))
        label("2,0×")
        # The images expose their labels as descriptions, independently of the headers.
        pane = wait_node(lambda n: n["content-desc"] == "JPG")
        x, y, x2, y2 = map(int, re.findall(r"\d+", pane["bounds"]))
        shell("input", "swipe", str((x+x2)//2), str((y+y2)//2), str(x+10), str(y+10), "280")
        tap(find_control(lambda n: "▾" in n["text"] and (" px" in n["text"] or "Originalgröße" in n["text"])))
        tap(label("1280 px"))
        find_control(lambda n: "→ 1280 ×" in n["text"], down=False)
        label("2,0×")
        previous = find_control(lambda n: " · Q " in n["text"] and " ms" in n["text"], down=False)["text"]
        previous_quality = int(re.search(r" · Q (\d+)", previous)[1])
        slider = find_control(lambda n: n["content-desc"] in ("JPEG-Qualität", "Jpegli-Qualität"))
        x, y, x2, y2 = map(int, re.findall(r"\d+", slider["bounds"]))
        fraction = .18 if previous_quality > 65 else .82
        shell("input", "tap", str(int(x + (x2-x)*fraction)), str((y+y2)//2))
        find_control(lambda n: " · Q " in n["text"] and f" · Q {previous_quality} · " not in n["text"], down=False)
        label("2,0×")
        tap(label("1:1 JPG"))
        wait_node(lambda n: n["content-desc"] == "Original")
    if args.photo_gps:
        present = lambda n: "GPS vorhanden" in n["text"]
        if args.photo_gps != "granted":
            find_control(lambda n: "GPS in dieser Freigabe" in n["text"])
            tap(find_control(lambda n: n["text"] == "Foto-GPS freigeben"))
            if args.photo_gps == "allow":
                tap(wait_node(lambda n: n["resource-id"].split("/")[-1] in ("permission_allow_all_button", "permission_allow_button")))
            else:
                tap(wait_node(lambda n: n["resource-id"].split("/")[-1] in ("permission_deny_button", "permission_deny_and_dont_ask_again_button")))
                wait_node(lambda n: "Fotobearbeitung ist weiter möglich" in n["text"])
        if args.photo_gps != "deny":
            find_control(present)
    if args.restore:
        shell("input", "keyevent", "KEYCODE_HOME")
        time.sleep(.7)
        shell("am", "kill", package)
        shell("am", "start", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", "-n", package+"/.MainActivity")
        label("JPG-Vorschau")
    if args.encoder:
        wait_node(lambda n: args.encoder in n["text"] and "ms" in n["text"])
    if args.rotate:
        original_rotation = shell("settings", "get", "system", "user_rotation")
        original_auto = shell("settings", "get", "system", "accelerometer_rotation")
        try:
            shell("settings", "put", "system", "accelerometer_rotation", "0")
            shell("settings", "put", "system", "user_rotation", "1")
            label("Teilen")
            shell("settings", "put", "system", "user_rotation", "0")
            label("Teilen")
        finally:
            for key, value in [("user_rotation", original_rotation), ("accelerometer_rotation", original_auto)]:
                if value == "null": shell("settings", "delete", "system", key)
                else: shell("settings", "put", "system", key, value)
    def saved_rows():
        rows = shell("content", "query", "--uri", collection, "--projection", "_id:_display_name",
                     "--where", "\"relative_path='Pictures/PicZipTo/'\"")
        return set(re.findall(r"_id=(\d+), _display_name=PicZipTo-", rows))
    before = saved_rows()
    tap(label("Speichern"))
    # A new, independently readable MediaStore row must appear.
    saved = ""
    for _ in range(30):
        new = saved_rows() - before
        if len(new) == 1:
            saved = collection + "/" + new.pop()
            break
        time.sleep(.2)
    assert saved
    output = adb("exec-out", "content", "read", "--uri", saved)
    assert output[:2] == b"\xff\xd8" and output[-2:] == b"\xff\xd9"
    tap(label("Teilen"))
    wait_node(lambda n: "resolver" in n["package"] or n["package"] == "android" and "chooser" in n["resource-id"])
    if args.probe:
        tap(chooser_target("PicZipTo QA"))
        label("QA " + hashlib.sha256(output).hexdigest())
    assert hashlib.sha256(adb("exec-out", "content", "read", "--uri", uri)).digest() == hashlib.sha256(source).digest()
    action = "ACTION_SEND_MULTIPLE" if args.multi else "ACTION_SEND"
    print(args.serial, mime, action, "picker, preview, MediaStore, Sharesheet and original SHA-256 passed;", len(output), "output bytes")
    shell("input", "keyevent", "KEYCODE_BACK")
    # Only remove the synthetic rows created by this test.
    shell("content", "delete", "--uri", saved)
finally:
    shell("content", "delete", "--uri", uri)
    if args.multi:
        shell("content", "delete", "--uri", collection, "--where", "\"_display_name='" + second_name + "'\"")
    if args.probe:
        shell("rm", picker_file)
