"""Start the local Android game and show its interactive window on Windows."""
from pathlib import Path
import hashlib
import os
import subprocess
import time

root = Path(__file__).resolve().parent
tools = root / ".tools"
adb = tools / "sdk/platform-tools/adb.exe"
emulator = tools / "sdk/emulator/emulator.exe"
mirror = tools / "scrcpy/scrcpy.exe"
apk = root / "app/build/outputs/apk/debug/app-debug.apk"
device = "emulator-5554"
hidden = getattr(subprocess, "CREATE_NO_WINDOW", 0)
env = dict(os.environ)
env.update(ANDROID_HOME=str(tools / "sdk"), ANDROID_SDK_ROOT=str(tools / "sdk"),
           ANDROID_USER_HOME=str(tools / "android-user"), ANDROID_AVD_HOME=str(tools / "avd"), ADB=str(adb))

def command(*args, check=True):
    return subprocess.run([str(adb), "-s", device, *args], env=env, check=check,
                          capture_output=True, text=True, encoding="utf-8", errors="replace", creationflags=hidden)

def main():
    for path in (adb, emulator, mirror, apk):
        if not path.is_file():
            raise RuntimeError(f"Missing local development file: {path}. See README.md.")
    devices = subprocess.check_output([str(adb), "devices"], env=env, creationflags=hidden, text=True)
    if device not in devices:
        with (tools / "emulator-play.log").open("w") as log:
            subprocess.Popen([str(emulator), "-avd", "MineVillage_MVP", "-no-window", "-no-snapshot", "-no-audio",
                              "-no-boot-anim", "-gpu", "swiftshader", "-camera-back", "none", "-camera-front", "none", "-port", "5554"],
                             env=env, stdout=log, stderr=subprocess.STDOUT, creationflags=hidden)
    deadline = time.monotonic() + 240
    while time.monotonic() < deadline:
        if command("shell", "getprop", "sys.boot_completed", check=False).stdout.strip() == "1":
            break
        time.sleep(2)
    else:
        raise RuntimeError("Android startup timed out. See .tools/emulator-play.log.")
    fingerprint = hashlib.sha256(apk.read_bytes()).hexdigest()
    installed = tools / "installed-apk.sha256"
    if not installed.exists() or installed.read_text().strip() != fingerprint:
        command("install", "-r", str(apk))
        installed.write_text(fingerprint, encoding="ascii")
    command("shell", "wm", "dismiss-keyguard")
    command("shell", "am", "start", "--activity-clear-top", "--activity-single-top", "-n", "com.minevillage.app/.MainActivity")
    with (tools / "game-window.log").open("w") as log:
        subprocess.Popen([str(mirror), "--serial", device, "--no-audio", "--stay-awake", "--max-fps", "30",
                          "--window-title", "MineVillage", "--window-height", "900", "--window-x", "80", "--window-y", "40"],
                         cwd=mirror.parent, env=env, stdout=log, stderr=subprocess.STDOUT, creationflags=hidden)
    print("MineVillage window launched")

if __name__ == "__main__":
    main()
