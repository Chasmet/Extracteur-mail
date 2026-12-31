"""Run from repository root on a disposable Android 15 emulator."""
import hashlib
from pathlib import Path
import re
import sqlite3
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET

PKG = "com.sync30.bot"
OUT = Path("captures")
def adb(*args, timeout=25, check=True):
    p = subprocess.run(["adb", *args], stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                       timeout=timeout)
    if p.returncode and check:
        raise RuntimeError(f"adb {args}: {p.stderr.decode()} {p.stdout.decode(errors='replace')}")
    return p.stdout


def shell(*args, **kwargs):
    return adb("shell", *args, **kwargs).decode(errors="replace").strip()


def boot():
    adb("wait-for-device", timeout=160)
    if not shell("getprop", "ro.kernel.qemu") == "1":
        raise RuntimeError("Ce test est réservé aux émulateurs jetables.")
    for _ in range(90):
        if shell("getprop", "sys.boot_completed") == "1":
            break
        time.sleep(2)
    else:
        raise TimeoutError("Démarrage Android")
    if shell("getprop", "ro.build.version.sdk") != "35":
        raise RuntimeError("Image Android API 35 attendue")
    shell("input", "keyevent", "KEYCODE_WAKEUP")
    shell("wm", "dismiss-keyguard")
    for setting in ["window_animation_scale", "transition_animation_scale", "animator_duration_scale"]:
        shell("settings", "put", "global", setting, "0")
    # Keep data synthetic; no access to real social profiles or remote updates.
    shell("cmd", "connectivity", "airplane-mode", "enable", check=False)
    shell("svc", "wifi", "disable", check=False)
    shell("svc", "data", "disable", check=False)
    if shell("settings", "get", "global", "airplane_mode_on") != "1":
        raise RuntimeError("L’émulateur doit être hors ligne")
    shell("wm", "size", "1080x2400")
    shell("wm", "density", "440")
    time.sleep(2)
    adb("logcat", "-c")


def launch():
    message = shell("am", "start", "-W", "-n", PKG + "/.MainActivity", timeout=45)
    print(message, flush=True)
    if "Error:" in message or "Status: ok" not in message:
        raise RuntimeError(message)
    time.sleep(2)


def ui():
    shell("rm", "-f", "/sdcard/qa-ui.xml")
    shell("uiautomator", "dump", "/sdcard/qa-ui.xml", timeout=20, check=False)
    data = adb("exec-out", "cat", "/sdcard/qa-ui.xml", check=False)
    if not data.startswith(b"<"):
        return None
    (OUT / "last.xml").write_bytes(data)
    return ET.fromstring(data)


def coords(tree, pattern):
    hits = []
    for node in tree.iter("node"):
        if node.get("package") != PKG or node.get("enabled") != "true":
            continue
        if not any(re.search(pattern, node.get(k, ""), re.I) for k in ("text", "content-desc")):
            continue
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if bounds:
            x, y, right, bottom = map(int, bounds.groups())
            if right > x and bottom > y:
                hits.append(((x + right) // 2, (y + bottom) // 2))
    return max(hits, key=lambda p: p[1]) if hits else None


def tap(point):
    shell("input", "tap", *map(str, point))
    time.sleep(.45)


def wait(pattern=None, timeout=24):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        tree = ui()
        if tree is not None:
            later = coords(tree, r"^Plus tard$")
            if later:
                tap(later)
                continue
            if pattern is None and any(n.get("package") == PKG for n in tree.iter("node")):
                return tree
            if pattern and coords(tree, pattern):
                return tree
        if not shell("pidof", PKG, check=False):
            raise RuntimeError("Le processus Android s’est arrêté")
        time.sleep(.5)
    raise RuntimeError(f"Écran ou contrôle absent : {pattern}")


def click(pattern):
    tap(coords(wait(pattern), pattern))


def capture(name, tree):
    print("Capture", name, flush=True)
    ET.ElementTree(tree).write(OUT / (name + ".xml"), encoding="utf-8")
    png = adb("exec-out", "screencap", "-p")
    if not png.startswith(b"\x89PNG") or len(png) < 5000:
        raise RuntimeError("Capture Android non valide")
    (OUT / (name + ".png")).write_bytes(png)
    return tuple(n.get("text") or n.get("content-desc") for n in tree.iter("node")
                 if n.get("package") == PKG)



def test():
    import sys
    apk=sys.argv[1]
    boot()
    assert "Success" in adb("install","-r",apk,timeout=80).decode()
    launch()
    capture("accueil",wait("^Essayer sur le fil local$"))
    click("^Essayer sur le fil local$")
    tree=wait("Objectif atteint|Envoi incertain|Fin du fil|interrompue|reconnue|indisponible|modifi[ée]|ambigu|répond plus",timeout=68)
    capture("mission",tree)
    assert coords(tree,"Objectif atteint") and coords(tree,"3 confirmés"),"Échec du parcours"
    click("^Journal$")
    def journal():
        tree=wait("Confirmé sur la page")
        results=capture("journal",tree)
        assert len([r for r in results if r and 'Confirmé sur la page' in r])==3,results
        assert all(any(name in r for r in results if r) for name in ['Nora','Sami','Maya'])
    journal()
    shell("input","keyevent","KEYCODE_BACK")
    click("^Réglages$")
    time.sleep(1)
    shell("input","swipe","570","1770","570","620","550")
    capture("reglages",wait("Vérifier les mises à jour"))
    click("Vérifier les mises à jour")
    wait("Vérification impossible|Impossible de vérifier|Vérification en cours")
    shell("am","force-stop",PKG)
    assert "Success" in adb("install","-r",apk,timeout=80).decode()
    launch()
    click("^Journal$")
    journal()
    errors=adb("logcat","-b","crash","-d",check=False).decode(errors="replace")
    assert PKG not in errors,errors[-1600:]
    print("BOT-QA · Installation, atelier, trois réponses distinctes, réglages, vérification hors connexion et conservation après réinstallation réussis.")

if __name__=="__main__":
    OUT.mkdir(exist_ok=True)
    try:test()
    except Exception:
        try:
            (OUT/"echec.png").write_bytes(adb("exec-out","screencap","-p"))
            crash=adb("logcat","-b","crash","-d",check=False)
            (OUT/"crash.txt").write_bytes(crash)
            print(crash.decode(errors="replace")[-4200:])
            data=adb("logcat","-d","-t","7000",check=False).decode(errors="replace")
            (OUT/"logs.txt").write_text(data)
            print((OUT/"last.xml").read_text()[-2500:] if (OUT/"last.xml").exists() else data[-1800:])
        finally:raise
