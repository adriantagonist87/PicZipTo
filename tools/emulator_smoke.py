"""Exercise SAF, Android share-in, MediaStore and outbound Sharesheet on a test AVD."""
import argparse
import json
import hashlib
import re
import subprocess
import struct
import time
import xml.etree.ElementTree as ET
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("adb")
parser.add_argument("serial")
parser.add_argument("fixture", type=Path)
parser.add_argument("--format", choices=["JPG", "JPEG XL"], default="JPG")
parser.add_argument("--exiftool", help="Independent host-side checker for modern-format synthetic attachments")
parser.add_argument("--probe", action="store_true", help="Use the installed androidTest app as sender and recipient")
parser.add_argument("--capture-exif", action="store_true", help="Verify per-image GPS and capture tags from the recipient UID")
parser.add_argument("--encoder", choices=["Jpegli", "Fallback"], help="Select the balanced profile and a size target through the UI")
parser.add_argument("--probe-package", default="dev.piczipto.android.debug.test", help="Application ID of the test-only sharesheet probe")
parser.add_argument("--photo-gps", choices=["allow", "deny", "granted"], help="Check a geotagged synthetic JPEG shared from MediaStore")
parser.add_argument("--restore", action="store_true", help="Reopen the task after Android kills the background process")
parser.add_argument("--rotate", action="store_true", help="Check result across landscape rotation")
parser.add_argument("--affixes", nargs=2, metavar=("PREFIX", "SUFFIX"), help="Set filename fields through the UI and verify the actual attachment names")
parser.add_argument("--automatic", action="store_true", help="Enable automatic sharing in Settings and receive the export without tapping Share")
parser.add_argument("--compare", action="store_true", help="Exercise the synchronized comparison and inline compression settings")
parser.add_argument("--multi", action="store_true", help="Share two images through the test APK and Android chooser")
parser.add_argument("--batch", type=int, choices=range(2, 41), metavar="N", help="Forward N images directly, without browsing or saving")
parser.add_argument("--export-menu", action="store_true", help="Check the four export actions before forwarding a manual or automatic selection")
args = parser.parse_args()
extension = {"JPG": "jpg", "JPEG XL": "jxl"}[args.format]
output_mime = "image/jpeg" if extension == "jpg" else "image/" + extension
if args.capture_exif and extension != "jpg" and not args.exiftool:
    parser.error("Modern --capture-exif requires --exiftool")
count = args.batch or (2 if args.multi else 1)
share_label = f"{count} Bilder teilen" if count > 1 else "Teilen"
if args.capture_exif and (not args.probe or args.fixture.name != "label-gps.jpg"):
    parser.error("--capture-exif requires --probe and the synthetic label-gps.jpg fixture")
if args.affixes and (not args.probe or args.encoder or any(not re.fullmatch(r"[A-Za-z0-9_-]{0,48}", s) for s in args.affixes)):
    parser.error("--affixes requires --probe and ASCII fixture affixes")
if args.automatic and (not args.probe or args.multi or args.compare or args.encoder):
    parser.error("--automatic requires --probe and accepts --batch N")
if count > 1 and not args.probe:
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

def share_from_export_menu():
    label("Aktion für die Auswahl", timeout=120)
    label("Ziel auswählen")
    label("Standardpfad verwenden")
    tap(label("Originalfotos überschreiben"))
    label("Ja, überschreiben")
    tap(label("Abbrechen"))
    if args.automatic:
        label("Aktion für die Auswahl")
    else:
        tap(label(share_label))
    tap(label("Teilen"))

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

def pane_hashes(panes):
    # The ARM64 test AVDs return packed RGBA pixels, preceded by a versioned header.
    raw = adb("exec-out", "screencap")
    width, height, fmt = struct.unpack_from("<III", raw)
    offset = len(raw) - width * height * 4
    assert fmt in (1, 2) and offset in (12, 16)
    hashes = []
    for x, y, right, bottom in panes:
        digest = hashlib.sha256()
        for row in range(y+4, bottom-4, 4):
            start = offset + (row * width + x + 4)*4
            digest.update(raw[start:start+(right-x-8)*4])
        hashes.append(digest.digest())
    return hashes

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

def saved_rows():
    rows = shell("content", "query", "--uri", collection, "--projection", "_id",
                 "--where", "\"relative_path='Pictures/PicZipTo/'\"")
    return set(re.findall(r"_id=(\d+)", rows))

def configure_affixes(prefix, suffix):
    tap(label("Einstellungen"))
    tap(label("Export"))
    for field, value in [("Dateinamen-Präfix", prefix), ("Dateinamen-Suffix", suffix)]:
        tap(wait_node(lambda n: n["content-desc"] == field))
        tap(wait_node(lambda n: n["class"] == "android.widget.EditText"))
        shell("input", "keycombination", "KEYCODE_CTRL_LEFT", "KEYCODE_A")
        shell("input", "keyevent", "KEYCODE_DEL")
        if value:
            shell("input", "text", value)
        tap(label("Übernehmen"))
    label("Dateiname: " + prefix + "IMG_1234" + suffix + "." + extension)
    tap(label("Übernehmen"))

def verify_names():
    if args.affixes:
        start, end = args.affixes
        stems = [Path(filename).stem] + [second_name + "-" + str(i) for i in range(1, count)]
        names = [start + stem + end + "." + extension for stem in stems]
        wait_node(lambda n: n["content-desc"] == " | ".join(names))
        print(args.serial, count, "attachment name(s) confirmed via recipient DISPLAY_NAME")

def configure_format(value):
    tap(label("Einstellungen"))
    tap(label("Bild"))
    field = wait_node(lambda n: n["text"].split("  ▾")[0] in ("JPG", "JPEG XL") and "▾" in n["text"])
    previous = field["text"].split("  ▾")[0]
    if previous != value:
        tap(field)
        tap(label(value))
    tap(label("Übernehmen"))
    return previous

def check_received_exif():
    if extension == "jpg" or not args.capture_exif:
        return
    for i in range(count):
        path = f"cache/qa-received-{i}.{extension}"
        data = adb("exec-out", "run-as", args.probe_package, "cat", path)
        row = json.loads(subprocess.run([args.exiftool, "-j", "-n", "-MIMEType", "-GPSLatitude",
            "-GPSLongitude", "-DateTimeOriginal", "-Model", "-ImageWidth", "-ImageHeight", "-"],
            input=data, capture_output=True, check=True).stdout)[0]
        assert row["MIMEType"] == output_mime and row["ImageWidth"] > 0 and row["ImageHeight"] > 0
        assert abs(row["GPSLatitude"] - (1.2 if i == 0 else -(1 + i/60))) < .00001
        assert abs(row["GPSLongitude"] - (-2.5 if i == 0 else 2)) < .00001
        assert row.get("DateTimeOriginal") == (None if i == 0 else f"2001:02:03 04:05:{i:02}")
        if i:
            assert row["Model"] == f"QA-{i}"
        shell("run-as", args.probe_package, "rm", path)
    print(args.serial, count, args.format, "attachments independently verified with ExifTool")

def export_switch(name, enabled):
    tap(label("Einstellungen"))
    tap(label("Export"))
    x, y, right, bottom = map(int, re.findall(r"\d+", label(name)["bounds"]))
    def contains_label(n):
        if n["checkable"] != "true":
            return False
        l, t, r, b = map(int, re.findall(r"\d+", n["bounds"]))
        return l <= x and t <= y and right <= r and bottom <= b
    switch = wait_node(contains_label)
    old = switch["checked"] == "true"
    if old != enabled:
        tap(switch)
    tap(label("Übernehmen"))
    return old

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
    if args.format != "JPG":
        previous_format = configure_format(args.format)
    if args.affixes:
        configure_affixes(*args.affixes)
    if args.export_menu or args.automatic:
        previous_menu = export_switch("Filepicker beim Teilen aufrufen", args.export_menu)
    if args.automatic:
        previous_automatic = export_switch("Automatisch weiterteilen", True)
        original_rows = saved_rows()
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
        # DocumentsUI exposes a separate thumbnail action that only previews the file.
        tap(wait_node(lambda n: n["text"] == filename or n["content-desc"].startswith(filename)))
        label(args.format + "-Vorschau")
        extra = ["--es", "qaPrefix", second_name, "--ei", "qaCount", str(count)] if count > 1 else []
        extra += ["--es", "qaOutputType", output_mime]
        if args.capture_exif:
            extra += ["--ez", "qaCaptureExif", "true"]
        shell("am", "start", "-n", args.probe_package+"/dev.piczipto.qa.ShareProbe", "-a", "dev.piczipto.qa.SEND",
              "-t", "image/*" if count > 1 else mime, "--eu", "android.intent.extra.STREAM", uri,
              "--grant-read-uri-permission", "-d", uri, *extra)
        tap(chooser_target("PicZipTo"))
    else:
        shell("input", "keyevent", "KEYCODE_BACK")
        shell("am", "start", "-n", package+"/.MainActivity", "-a", "android.intent.action.SEND",
              "-t", mime, "--eu", "android.intent.extra.STREAM", uri, "--grant-read-uri-permission", "-d", uri)
    if args.automatic:
        # The SAF picker above still opened the editor; this incoming share must skip it.
        if args.export_menu:
            share_from_export_menu()
        tap(chooser_target("PicZipTo QA"))
        prefix = f"QA {count} {extension.upper()} " if count > 1 else "QA "
        wait_node(lambda n: n["text"].startswith(prefix) and len(n["text"]) == len(prefix) + 64)
        verify_names()
        check_received_exif()
        assert saved_rows() == original_rows
        assert hashlib.sha256(adb("exec-out", "content", "read", "--uri", uri)).digest() == hashlib.sha256(source).digest()
        print(args.serial, count, args.format, "automatic outputs, recipient, order, grants and original verified")
        raise SystemExit(0)
    label(args.format + "-Vorschau")
    if count > 1:
        label(f"Bild 1 von {count}")
    if args.multi:
        tap(label("Weiter"))
        label("Bild 2 von 2")
        label("Fertiges " + args.format)
        tap(label("Zurück"))
        label("Bild 1 von 2")
    label("Fertiges " + args.format)
    if args.compare:
        tap(label("Vergleichen"))
        label("Original")
        label("100 %")
        tap(label("Vergrößern"))
        wait_node(lambda n: n["content-desc"].startswith("Zoom "))
        # The images expose their labels as descriptions, independently of the headers.
        pane = wait_node(lambda n: n["content-desc"] == args.format)
        x, y, x2, y2 = map(int, re.findall(r"\d+", pane["bounds"]))
        shell("input", "swipe", str((x+x2)//2), str((y+y2)//2), str(x+10), str(y+10), "280")
        tap(find_control(lambda n: "▾" in n["text"] and (" px" in n["text"] or "Originalgröße" in n["text"])))
        tap(label("1280 px"))
        find_control(lambda n: "→ 1280 ×" in n["text"], down=False)
        wait_node(lambda n: n["content-desc"].startswith("Zoom "))
        previous = find_control(lambda n: " · Q " in n["text"] and " ms" in n["text"], down=False)["text"]
        previous_quality = int(re.search(r" · Q (\d+)", previous)[1])
        slider = find_control(lambda n: n["content-desc"] in ("JPEG-Qualität", "Jpegli-Qualität"))
        x, y, x2, y2 = map(int, re.findall(r"\d+", slider["bounds"]))
        fraction = .18 if previous_quality > 65 else .82
        shell("input", "tap", str(int(x + (x2-x)*fraction)), str((y+y2)//2))
        find_control(lambda n: " · Q " in n["text"] and f" · Q {previous_quality} · " not in n["text"], down=False)
        wait_node(lambda n: n["content-desc"].startswith("Zoom "))
        tap(label("100 %"))
        label("Zoom 100 %")
        panes = [list(map(int, re.findall(r"\d+", wait_node(lambda n: n["content-desc"] == name)["bounds"])))
                 for name in ("Original", args.format)]
        normal = pane_hashes(panes)
        tap(label("1.500 %"))
        label("Zoom 1500 %")
        for _ in range(12):
            enlarged = pane_hashes(panes)
            if all(a != b for a, b in zip(normal, enlarged)):
                break
            time.sleep(.2)
        else:
            raise AssertionError("Zoom did not change the actual pixels of both panes")
        tap(wait_node(lambda n: n["text"] == "100 %"))
        label("Zoom 100 %")
        def select_sharpening(level):
            control = find_control(lambda n: n["text"].strip(" ▾") in ("Aus", "Leicht", "Mittel", "Stark") and "▾" in n["text"])
            tap(control)
            tap(label(level))
            label(level + "  ▾")
            wait_node(lambda n: n["text"] == "Einstellungen" and n["enabled"] == "true")
            label("Zoom 100 %")

        # Same photograph and viewport. Only the right-hand JPEG may change.
        select_sharpening("Aus")
        off = pane_hashes(panes)
        select_sharpening("Stark")
        for _ in range(20):
            strong = pane_hashes(panes)
            if strong[0] == off[0] and strong[1] != off[1]:
                break
            time.sleep(.15)
        else:
            raise AssertionError("Strong sharpening did not update the JPG at fixed zoom")
        select_sharpening("Aus")
        for _ in range(20):
            if pane_hashes(panes) == off:
                break
            time.sleep(.15)
        else:
            raise AssertionError("Switching sharpening off did not restore the original comparison")
        print(args.serial, "100% comparison verified: Off -> Strong -> Off")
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
        label(args.format + "-Vorschau")
    if args.encoder:
        wait_node(lambda n: args.encoder in n["text"] and "ms" in n["text"])
    if args.rotate:
        original_rotation = shell("settings", "get", "system", "user_rotation")
        original_auto = shell("settings", "get", "system", "accelerometer_rotation")
        try:
            shell("settings", "put", "system", "accelerometer_rotation", "0")
            shell("settings", "put", "system", "user_rotation", "1")
            label(share_label)
            shell("settings", "put", "system", "user_rotation", "0")
            label(share_label)
        finally:
            for key, value in [("user_rotation", original_rotation), ("accelerometer_rotation", original_auto)]:
                if value == "null": shell("settings", "delete", "system", key)
                else: shell("settings", "put", "system", key, value)
    before = saved_rows()
    output = b""
    saved = None
    if not args.batch:
        tap(label("Bild speichern" if count > 1 else "Speichern"))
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
        if extension == "jpg":
            assert output[:2] == b"\xff\xd8" and output[-2:] == b"\xff\xd9"
        else:
            assert len(output) > 20
    public_before_share = saved_rows()
    tap(label(share_label))
    if args.export_menu:
        share_from_export_menu()
    wait_node(lambda n: "resolver" in n["package"] or n["package"] == "android" and "chooser" in n["resource-id"], timeout=120 if count > 1 else 30)
    if args.probe:
        tap(chooser_target("PicZipTo QA"))
        prefix = f"QA {count} {extension.upper()} " if count > 1 else "QA "
        if saved:
            label(prefix + hashlib.sha256(output).hexdigest())
        else:
            wait_node(lambda n: n["text"].startswith(prefix) and len(n["text"]) == len(prefix) + 64)
        verify_names()
        check_received_exif()
        assert saved_rows() == public_before_share
    assert hashlib.sha256(adb("exec-out", "content", "read", "--uri", uri)).digest() == hashlib.sha256(source).digest()
    action = "ACTION_SEND_MULTIPLE" if count > 1 else "ACTION_SEND"
    print(args.serial, output_mime, action, count, "attachments, chooser, grants and original SHA-256 passed")
    shell("input", "keyevent", "KEYCODE_BACK")
    # Only remove the synthetic rows created by this test.
    if saved: shell("content", "delete", "--uri", saved)
finally:
    shell("content", "delete", "--uri", uri)
    if count > 1:
        shell("content", "delete", "--uri", collection, "--where", "\"_display_name LIKE '" + second_name + "-%.jpg'\"")
    if args.probe:
        shell("rm", picker_file)
    if {"previous_format", "previous_automatic", "previous_menu"} & locals().keys():
        shell("am", "force-stop", package)
        shell("am", "start", "-f", "0x10008000", "-n", package+"/.MainActivity")
        if "previous_automatic" in locals():
            export_switch("Automatisch weiterteilen", previous_automatic)
        if "previous_menu" in locals():
            export_switch("Filepicker beim Teilen aufrufen", previous_menu)
        if "previous_format" in locals():
            configure_format(previous_format)
