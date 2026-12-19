"""Vérifie hors ligne la mise à jour des deux APK de distribution sur Android 15."""
import hashlib
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "com.sync30.extracteurmail"
OUT = Path("captures")
OLD_SHA256 = "aa50d22af134d474e93af669291f974f519734a4291fd0294f4b21efbbc3a9f3"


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
    # La CI isole aussi l’émulateur et le serveur ADB dans un réseau sans sortie.
    shell("svc", "wifi", "disable")
    shell("svc", "data", "disable")
    shell("cmd", "connectivity", "airplane-mode", "enable")
    shell("wm", "size", "1080x2400")
    shell("wm", "density", "440")
    time.sleep(2)
    check_offline()
    if shell("pm", "path", PKG, check=False).startswith("package:"):
        raise RuntimeError("Il faut un émulateur neuf pour contrôler la mise à jour")
    adb("logcat", "-c")


def check_offline():
    if shell("settings", "get", "global", "airplane_mode_on") != "1":
        raise RuntimeError("Mode avion désactivé")
    # La valeur persistée peut conserver le réglage antérieur au mode avion.
    # Vérifier l’état radio courant en plus de l’isolation réseau de la VM.
    for _ in range(10):
        shell("cmd", "wifi", "set-wifi-enabled", "disabled", check=False)
        time.sleep(1)
        state = shell("cmd", "wifi", "status", check=False)
        if re.search(r"wi-?fi is disabled", state, re.I):
            return
        if not state and shell("settings", "get", "global", "wifi_on") in {"0", "3"}:
            return
    raise RuntimeError("État radio inattendu sur l’émulateur : " + state[:160])


def install(version, code):
    apk = Path(f"dist/Extracteur-Mail-{version}.apk")
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    if version == "1.3.0" and digest != OLD_SHA256:
        raise RuntimeError("L’APK de référence a changé")
    print("APK", version, digest, flush=True)
    response = adb("install", "-r", str(apk), timeout=80).decode()
    if "Success" not in response:
        raise RuntimeError(response)
    info = shell("dumpsys", "package", PKG)
    if (f"versionName={version}" not in info.split()
            or f"versionCode={code}" not in info.split()):
        raise RuntimeError(f"Version installée incohérente : {version}")
    fields = [x.strip() for x in info.splitlines()
              if re.match(r"\s*(firstInstallTime|lastUpdateTime|versionCode|versionName|userId)=", x)]
    print(fields, flush=True)
    (OUT / f"version-{version}.txt").write_text("\n".join(fields))
    first = next((x for x in fields if x.startswith("firstInstallTime=")), None)
    if not first:
        raise RuntimeError("Heure de première installation inaccessible")
    return first


def launch():
    message = shell("am", "start", "-W", "-n", PKG + "/.Main", timeout=45)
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


def wait(pattern, timeout=24):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        tree = ui()
        if tree is not None and coords(tree, pattern):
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
    check_crashes()


def check_crashes():
    errors = adb("logcat", "-b", "crash", "-d", check=False).decode(errors="replace")
    (OUT / "crash.log").write_text(errors)
    if PKG in errors or not shell("pidof", PKG, check=False):
        raise RuntimeError("Plantage de l’application détecté")


def require_selected(tree, label):
    if not any(n.get("package") == PKG and n.get("selected") == "true"
               and label in (n.get("text"), n.get("content-desc"))
               for n in tree.iter("node")):
        raise RuntimeError(f"Sélection attendue absente : {label}")


def check_no_demo(tree):
    for node in tree.iter("node"):
        if node.get("package") != PKG:
            continue
        for key in ("text", "content-desc", "hint"):
            if re.search(r"\bd[ée]mo\b|\bd[ée]monstration|\bficti[fv]|tester la collecte|faire un essai",
                         node.get(key, ""), re.I):
                raise RuntimeError("Un élément de démonstration est encore visible")


def screen(name, tab, marker):
    tree = wait(marker)
    require_selected(tree, tab)
    check_no_demo(tree)
    capture(name, tree)
    return tree


def main():
    OUT.mkdir(exist_ok=True)
    boot()
    before = install("1.3.0", 4)
    launch()
    wait(r"^Accès rapides$")
    click(r"^Réglages$")
    require_selected(wait(r"^Clair$"), "Sombre")
    click(r"^Clair$")
    tree = wait(r"^Apparence$")
    require_selected(tree, "Clair")
    capture("01-v130-clair", tree)
    # Quitter normalement avant l’arrêt pour laisser Android enregistrer le réglage.
    shell("input", "keyevent", "KEYCODE_HOME")
    shell("am", "force-stop", PKG)
    check_offline()
    after = install("1.4.0", 5)
    if before != after:
        raise RuntimeError("Réinstallation détectée")
    launch()
    screen("02-v140-web", "Web", r"^Accès rapides$")
    click(r"^Réglages$")
    require_selected(screen("03-v140-clair", "Réglages", r"^Apparence$"), "Clair")
    print("OK : thème clair conservé après mise à jour.", flush=True)

    click(r"^Contacts$")
    screen("04-contacts", "Contacts", r"^Aucun contact$")
    click(r"^Collectes$")
    screen("05-collectes", "Collectes", r"^Aucune collecte enregistrée$")
    click(r"^Ouvrir le navigateur$")
    screen("06-navigateur", "Web", r"^Menu du navigateur$")
    click(r"^Menu du navigateur$")
    menu = wait(r"^Navigateur$")
    check_no_demo(menu)
    capture("07-menu", menu)
    shell("input", "keyevent", "KEYCODE_BACK")
    wait(r"^Accès rapides$")
    click(r"^Contacts$")
    wait(r"^Aucun contact$")
    click(r"^Web$")
    screen("08-retour-web", "Web", r"^Profils et contacts$")
    click(r"^Profils et contacts$")
    panel = wait(r"^ActuIA$")
    for label in ("Profils et contacts", "Presse-citron", "Page contact", "Profil X"):
        if not coords(panel, "^" + re.escape(label) + "$"):
            raise RuntimeError(f"Élément du panneau de profils absent : {label}")
    check_no_demo(panel)
    capture("09-profils", panel)
    check_offline()
    print("OK : mise à jour 1.3.0 → 1.4.0, quatre onglets, menu et profils hors ligne.")


if __name__ == "__main__":
    try:
        main()
    except Exception:
        try:
            (OUT / "failure.png").write_bytes(adb("exec-out", "screencap", "-p", check=False))
            (OUT / "failure.log").write_bytes(adb("logcat", "-d", "-t", "500", check=False))
        except Exception as exc:
            print("Diagnostic indisponible", exc)
        raise
