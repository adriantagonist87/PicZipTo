"""Install the latest stable PicZipTo release on one enrolled Android Wi-Fi device."""

import argparse
import fcntl
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path


STATE = Path.home() / "Library/Application Support/PicZipTo"
TARGET = STATE / "s24.json"
SDK = Path(os.environ.get("ANDROID_HOME", Path.home() / "Library/Android/sdk"))
ADB = SDK / "platform-tools/adb"
BUILD_TOOLS = SDK / "build-tools/36.0.0"
REPO = "github.com/adriantagonist87/PicZipTo"
PACKAGE = "dev.piczipto.android"
SIGNER = "7e5f8eeec4397a6289162992af500e99962b5a0a068655dcf3298a92d32c1f10"


def run(*args):
    return subprocess.check_output(args, text=True, timeout=120).strip()


def wifi_transports():
    for line in run(ADB, "devices", "-l").splitlines():
        fields = line.split()
        transport = re.search(r"\btransport_id:(\d+)\b", line)
        if len(fields) < 2 or fields[1] != "device" or not transport:
            continue
        address = fields[0]
        tid = transport[1]
        if address.rstrip(".").endswith("._adb-tls-connect._tcp"):
            yield address, tid
        elif re.fullmatch(r"(?:[\d.]+|\[[\da-fA-F:%\w.]+\]):\d+", address):
            # A manually connected endpoint must use Android's current TLS port.
            port = run(ADB, "-t", tid, "shell", "getprop", "service.adb.tls.port")
            if port.isdecimal() and port == address.rsplit(":", 1)[1]:
                yield address, tid


def s24_identity(tid):
    def prop(name):
        return run(ADB, "-t", tid, "shell", "getprop", name)

    if prop("ro.product.manufacturer").lower() != "samsung":
        return None
    if not re.match(r"^SM-S(?:921|926|928|721)", prop("ro.product.model")):
        return None
    if prop("ro.kernel.qemu") == "1":
        return None
    serial = prop("ro.serialno")
    if not serial or serial.lower() == "unknown":
        return None
    return hashlib.sha256(serial.encode()).hexdigest()


def enroll(address, server_port):
    if not 1 <= server_port <= 65535:
        raise ValueError("Ungültiger lokaler ADB-Serverport.")
    os.environ["ANDROID_ADB_SERVER_PORT"] = str(server_port)
    for candidate, tid in wifi_transports():
        if candidate == address:
            fingerprint = s24_identity(tid)
            if fingerprint:
                if TARGET.exists() and json.loads(TARGET.read_text())["fingerprint"] != fingerprint:
                    raise ValueError("Ein anderes S24 ist bereits hinterlegt.")
                entry = {"fingerprint": fingerprint, "server_port": server_port}
                staging = TARGET.with_suffix(".new")
                staging.write_text(json.dumps(entry) + "\n")
                staging.replace(TARGET)
                print("Dieses Galaxy S24 ist für WLAN-Updates hinterlegt.")
                return
    raise ValueError("Kein gekoppeltes Galaxy S24 unter dieser WLAN-Adresse erreichbar.")


def latest_release():
    fields = "tagName,isDraft,isPrerelease,assets"
    release = json.loads(run("gh", "release", "view", "--repo", REPO, "--json", fields))
    tag = release["tagName"]
    if release["isDraft"] or release["isPrerelease"] or not re.fullmatch(r"v\d+\.\d+\.\d+", tag):
        raise ValueError("Kein stabiles PicZipTo-Release gefunden.")
    filename = f"PicZipTo-{tag[1:]}.apk"
    for asset in release["assets"]:
        digest = asset.get("digest") or ""
        if asset["name"] == filename and re.fullmatch(r"sha256:[0-9a-f]{64}", digest):
            return tag, filename, digest[7:]
    raise ValueError("Release-APK oder GitHub-Prüfsumme fehlt.")


def download_verified(directory, tag, filename, digest):
    apk = directory / filename
    run("gh", "release", "download", tag, "--repo", REPO, "--pattern", filename, "--dir", directory)
    if hashlib.sha256(apk.read_bytes()).hexdigest() != digest:
        raise ValueError("APK-Prüfsumme weicht vom GitHub-Release ab.")
    output = run(BUILD_TOOLS / "apksigner", "verify", "--print-certs", apk)
    if re.findall(r"^Signer #\d+ certificate SHA-256 digest: (\w+)$", output, re.M) != [SIGNER]:
        raise ValueError("Die APK trägt nicht den PicZipTo-Release-Schlüssel.")
    package = run(BUILD_TOOLS / "aapt", "dump", "badging", apk).splitlines()[0]
    if f"name='{PACKAGE}'" not in package.split() or f"versionName='{tag[1:]}'" not in package.split():
        raise ValueError("Paketname oder Version stimmen nicht mit dem Release überein.")
    return apk


def installed_digest(tid):
    shell = [ADB, "-t", tid, "shell"]
    packages = run(*shell, "pm", "list", "packages", PACKAGE).splitlines()
    if f"package:{PACKAGE}" not in packages:
        return None
    paths = run(*shell, "pm", "path", PACKAGE).splitlines()
    for path in paths:
        if re.fullmatch(r"package:/[\w/+=.~%-]+/base\.apk", path):
            return run(*shell, "sha256sum", path[len("package:"):]).split()[0]
    raise ValueError("Pfad der installierten PicZipTo-APK konnte nicht bestätigt werden.")


def update():
    if not TARGET.exists():
        print("Die einmalige Kopplung und Zuordnung zum S24 stehen aus.")
        return
    target = json.loads(TARGET.read_text())
    os.environ["ANDROID_ADB_SERVER_PORT"] = str(target["server_port"])
    for _, tid in wifi_transports():
        if s24_identity(tid) != target["fingerprint"]:
            continue
        tag, filename, digest = latest_release()
        if installed_digest(tid) == digest:
            print(f"PicZipTo {tag} ist bereits installiert.")
            return
        with tempfile.TemporaryDirectory() as directory:
            apk = download_verified(Path(directory), tag, filename, digest)
            print(run(ADB, "-t", tid, "install", "-r", apk))
        if installed_digest(tid) != digest:
            raise ValueError("Die installierte APK konnte nicht bestätigt werden.")
        print(f"PicZipTo {tag} auf dem S24 installiert und geprüft.")
        return
    print("Das hinterlegte S24 ist über WLAN-Debugging gerade nicht erreichbar.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    enrollment = commands.add_parser("enroll")
    enrollment.add_argument("address")
    enrollment.add_argument("--server-port", type=int, default=5037, help="Lokaler ADB-Serverport am Mac")
    commands.add_parser("update")
    commands.add_parser("verify-release")
    args = parser.parse_args()
    os.environ.setdefault("JAVA_HOME", "/Applications/Android Studio.app/Contents/jbr/Contents/Home")
    if args.command == "verify-release":
        with tempfile.TemporaryDirectory() as directory:
            apk = download_verified(Path(directory), *latest_release())
            print(f"{apk.name} geprüft.")
        return
    STATE.mkdir(mode=0o700, parents=True, exist_ok=True)
    with (STATE / "update.lock").open("a") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        if args.command == "enroll":
            enroll(args.address, args.server_port)
        else:
            update()


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, subprocess.SubprocessError) as error:
        sys.exit(str(error))
