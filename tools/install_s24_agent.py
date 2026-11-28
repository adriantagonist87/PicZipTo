"""Register the PicZipTo release updater in the current macOS login session."""

import os
import plistlib
import shutil
import subprocess
import sys
from pathlib import Path

from update_s24 import STATE


def main():
    label = "dev.piczipto.s24-update"
    domain = f"gui/{os.getuid()}"
    gh = shutil.which("gh")
    if not gh:
        sys.exit("GitHub CLI (gh) fehlt.")
    STATE.mkdir(mode=0o700, parents=True, exist_ok=True)
    script = STATE / "update_s24.py"
    staging = STATE / "update_s24.py.new"
    shutil.copyfile(Path(__file__).with_name("update_s24.py"), staging)
    staging.replace(script)

    agents = Path.home() / "Library/LaunchAgents"
    agents.mkdir(parents=True, exist_ok=True)
    plist = agents / f"{label}.plist"
    env = {"PATH": f"{Path(gh).parent}:/usr/bin:/bin:/usr/sbin:/sbin"}
    for key in ("ANDROID_HOME", "JAVA_HOME"):
        if os.environ.get(key):
            env[key] = os.environ[key]
    job = {
        "Label": label,
        "ProgramArguments": [sys.executable, str(script), "update"],
        "EnvironmentVariables": env,
        "RunAtLoad": True,
        "StartInterval": 300,
        "StandardOutPath": str(STATE / "update.log"),
        "StandardErrorPath": str(STATE / "update-errors.log"),
    }
    plist.write_bytes(plistlib.dumps(job))
    check = subprocess.run(["launchctl", "print", f"{domain}/{label}"], capture_output=True)
    if check.returncode == 0:
        subprocess.run(["launchctl", "bootout", f"{domain}/{label}"], check=True)
    subprocess.run(["launchctl", "bootstrap", domain, str(plist)], check=True)
    print("Der lokale PicZipTo-Updater ist registriert.")


if __name__ == "__main__":
    main()
