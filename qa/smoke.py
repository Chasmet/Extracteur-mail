"""Run from repository root on a disposable Android 15 emulator."""
import hashlib
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PKG = "com.sync30.extracteurmail"
OUT = Path("captures")
OLD_SHA256 = "fafe4cc6451753425606523708c436a5eff08e8e8782e2e13189085775132b8f"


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
    shell("wm", "size", "1080x2400")
    shell("wm", "density", "440")
    time.sleep(2)
    adb("logcat", "-c")


def install(version):
    apk = Path(f"dist/Extracteur-Mail-{version}.apk")
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    if version == "1.2.0" and digest != OLD_SHA256:
        raise RuntimeError("L’APK de référence a changé")
    print("APK", version, digest, flush=True)
    response = adb("install", "-r", str(apk), timeout=80).decode()
    if "Success" not in response:
        raise RuntimeError(response)
    info = shell("dumpsys", "package", PKG)
    if f"versionName={version}" not in info:
        raise RuntimeError(f"Version installée incohérente : {version}")
    fields = [x.strip() for x in info.splitlines()
              if re.match(r"\s*(firstInstallTime|lastUpdateTime|versionCode|versionName|userId)=", x)]
    print(fields, flush=True)
    (OUT / f"version-{version}.txt").write_text("\n".join(fields))
    return next((x for x in fields if x.startswith("firstInstallTime=")), None)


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


def check_crashes():
    errors = adb("logcat", "-b", "crash", "-d", check=False).decode(errors="replace")
    (OUT / "crash.log").write_text(errors)
    if PKG in errors or not shell("pidof", PKG, check=False):
        raise RuntimeError("Plantage de l’application détecté")


def main():
    OUT.mkdir(exist_ok=True)
    boot()
    before = install("1.2.0")
    # L'ancienne démo utilise about:blank sur certains moteurs WebView.
    # Placer un jeu vérifiable de contacts fictifs dans la base 1.2.0,
    # exclusivement sur une image de test hors ligne préalablement contrôlée.
    launch()
    capture("00-v120", wait("Synthèse"))
    shell("am", "force-stop", PKG)
    assert shell("getprop", "ro.kernel.qemu") == "1"
    assert shell("getprop", "ro.debuggable") == "1"
    print(adb("root").decode(), flush=True)
    time.sleep(2)
    adb("wait-for-device")
    db = "/data/data/" + PKG + "/databases/local.db"
    if shell("id", "-u") != "0":
        raise RuntimeError("Image Android non adaptée aux fixtures de test")
    owner = shell("stat", "-c", "%u", db)
    if not owner.isdigit() or int(owner)<10000:
        raise RuntimeError("Propriétaire de la base de test inattendu")
    values = ",".join("('studio%d@example.org','demo.invalid')" % n for n in range(1,21))
    field = "INSERT INTO contacts(mail,source) VALUES " + values + ";"
    # Le fichier est fermé et la base ne contient que les tables neuves.
    import sqlite3, tempfile
    with tempfile.TemporaryDirectory() as tmp:
        seed = Path(tmp)/"local.db"
        adb("pull", db, str(seed))
        con = sqlite3.connect(seed)
        con.execute(field)
        con.commit()
        assert con.execute("SELECT COUNT(*) FROM contacts").fetchone()==(20,)
        con.close()
        adb("push", str(seed), "/data/local/tmp/test-fixture.db")
        shell("cat /data/local/tmp/test-fixture.db > "+db)
    shell("rm", "-f", "/data/local/tmp/test-fixture.db")
    adb("unroot")
    time.sleep(2)
    adb("wait-for-device")
    launch()
    click("Contacts$")
    capture("01-v120-contacts", wait(r"studio\d+@example\.org"))
    check_crashes()
    print("OK : 20 contacts de test sur la version 1.2.0 avant migration.",flush=True)
    shell("am", "force-stop", PKG)
    after = install("1.3.0")
    if before and after and before != after:
        raise RuntimeError("Réinstallation détectée")
    launch()
    previous = capture("02-web", wait(r"\bCollectes\b"))
    issues = []
    for name, label in [("03-collectes", "Collectes"), ("04-contacts", "Contacts"),
                        ("05-reglages", "Réglages"), ("06-retour-web", "Web")]:
        click("^"+label+"$")
        tree = wait(r"^20 contacts$" if label=="Contacts" else None)
        current = capture(name, tree)
        if current == previous:
            issues.append("Écran inchangé après appui sur " + label)
        if label == "Contacts" and not coords(tree, r"studio\d+@example\.org"):
            issues.append("Présence du contact 1.2.0 non confirmée après mise à jour")
        previous = current
        check_crashes()
    if issues:
        raise RuntimeError(", ".join(issues))
    print("OK : mise à jour par-dessus la 1.2.0 et 4 écrans vérifiés.")
    print("OK : contact fictif conservé.")
    # Tester uniquement les données synthétiques de l'émulateur, hors ligne.
    click(r"^Réglages$")
    click(r"^Clair$")
    tree = wait(r"^Clair$")
    if not any(n.get("selected") == "true" and n.get("text") == "Clair" for n in tree.iter("node")):
        raise RuntimeError("Thème clair non sélectionné")
    capture("07-clair", tree)
    click(r"^Web$")
    capture("08-clair-web", wait(r"Accès rapides"))
    click(r"^Réglages$")
    click(r"^Sombre$")
    click(r"^Web$")
    click("Tester la collecte")
    capture("09-navigateur", wait(r"Extraire les e-mails|^Extraire$"))
    click(r"Extraire les e-mails|^Extraire$")
    click(r"^Lancer$")
    capture("10-demo", wait(r"20 sur 20 détectés", timeout=48))
    click(r"^Contacts$")
    wait(r"^20 contacts$")
    click(r"^Sélectionner studio\d+@example.org$")
    capture("11-selection", wait(r"1 sélectionné"))
    click(r"^Exporter$")
    capture("12-export", wait(r"Exporter 1 contact"))
    click(r"^Annuler$")
    click(r"^Annuler la sélection$")
    click(r"^Rechercher un contact$")
    shell("input", "text", "studio17")
    capture("13-recherche", wait(r"1 contact sur 20"))
    print("OK : recherche et export ciblé jusqu’au choix du format.")
    check_crashes()
    print("OK : thèmes et démonstration vérifiés.")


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
