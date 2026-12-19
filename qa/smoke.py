"""Run from repository root on a disposable Android 15 emulator."""
import hashlib
from pathlib import Path
import re
import sqlite3
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET

PKG = "com.sync30.extracteurmail"
OUT = Path("captures")
OLD_VERSION = "1.3.0"
NEW_VERSION = "1.5.0"
OLD_SHA256 = "aa50d22af134d474e93af669291f974f519734a4291fd0294f4b21efbbc3a9f3"
DB = f"/data/data/{PKG}/databases/local.db"
LEGACY = [(f"studio{i}@example.org", "demo.invalid") for i in range(1, 21)]
VISIBLE = [(f"studio{i}@qa-fr.fr", "contacts.qa-fr.fr") for i in range(1, 21)]
IMPORTED = ("studio21@qa-fr.fr", "Saisie manuelle")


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


def install(version):
    apk = Path(f"dist/Extracteur-Mail-{version}.apk")
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    if version == OLD_VERSION and digest != OLD_SHA256:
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


def scroll_click(pattern):
    """Expose off-screen controls in a vertical Android ScrollView."""
    for _ in range(4):
        point = coords(wait(), pattern)
        if point:
            tap(point)
            return
        shell("input", "swipe", "530", "1740", "530", "720", "430")
        time.sleep(.5)
    raise RuntimeError(f"Contrôle introuvable après défilement : {pattern}")


def check_database(seed=False):
    """Seed the stopped 1.3.0 instance once, then inspect the upgraded DB read-only."""
    if (shell("getprop", "ro.kernel.qemu") != "1"
            or shell("getprop", "ro.debuggable") != "1"
            or shell("settings", "get", "global", "airplane_mode_on") != "1"):
        raise RuntimeError("Ce contrôle exige un émulateur de test hors ligne")
    shell("am", "force-stop", PKG)
    print(adb("root").decode(), flush=True)
    time.sleep(2)
    adb("wait-for-device")
    try:
        if shell("id", "-u") != "0":
            raise RuntimeError("Image Android non adaptée au jeu de données de test")
        owner = shell("stat", "-c", "%u", DB)
        if not owner.isdigit() or int(owner) < 10000:
            raise RuntimeError("Propriétaire de la base de test inattendu")
        with tempfile.TemporaryDirectory() as tmp:
            local = Path(tmp) / "local.db"
            adb("pull", DB, str(local))
            if not seed:
                for extension in ("-wal", "-journal"):
                    if shell("test -s " + DB + extension + " && echo present", check=False):
                        adb("pull", DB + extension, str(local) + extension)
            con = sqlite3.connect(local)
            try:
                if seed:
                    if con.execute("SELECT COUNT(*) FROM contacts").fetchone() != (0,):
                        raise RuntimeError("Le test nécessite une base initiale vide")
                    con.executemany("INSERT INTO contacts(mail,source) VALUES (?,?)", LEGACY + VISIBLE)
                    con.commit()
                expected = sorted(LEGACY + VISIBLE + ([] if seed else [IMPORTED]))
                actual = sorted(con.execute("SELECT mail,source FROM contacts"))
                if actual != expected or con.execute("PRAGMA integrity_check").fetchone() != ("ok",):
                    raise RuntimeError(f"Base inattendue, attendu {len(expected)}, trouvé {len(actual)}")
                if not seed:
                    linked = con.execute("SELECT c.mail, r.added, r.dupes FROM contacts c "
                                         "JOIN runs r ON c.batch=r.batch").fetchall()
                    if linked != [(IMPORTED[0], 1, 1)]:
                        raise RuntimeError("Import et contact ne sont pas correctement associés")
            finally:
                con.close()
            if seed:
                adb("push", str(local), "/data/local/tmp/test-fixture.db")
                shell("cat /data/local/tmp/test-fixture.db > " + DB)
                shell("rm", "-f", "/data/local/tmp/test-fixture.db")
    finally:
        adb("unroot")
        time.sleep(2)
        adb("wait-for-device")


def preview(addresses):
    click(r"^Ajouter des contacts$")
    click(r"^Adresses e-mail$")
    shell("input", "text", addresses.replace(" ", "%s"))
    if "mInputShown=true" in shell("dumpsys", "input_method"):
        shell("input", "keyevent", "KEYCODE_BACK")
    click(r"^Analyser$")


def test_import():
    # Deux fois la même nouvelle adresse et une adresse déjà présente.
    preview(f"{IMPORTED[0]} {IMPORTED[0]} {VISIBLE[0][0]}")
    tree = wait(r"^Ajouter 1 contact$")
    if not coords(tree, r"1 déjà enregistrée") or not coords(tree, r"1 nouvelle"):
        raise RuntimeError("Décompte de l’aperçu incorrect")
    capture("14-apercu", tree)
    click(r"^Modifier$")
    wait(r"^Adresses e-mail$")
    click(r"^Analyser$")
    click(r"^Ajouter 1 contact$")
    tree = wait(r"^21 contacts$")
    if not coords(tree, re.escape(IMPORTED[0])):
        raise RuntimeError("Nouvelle adresse introuvable")
    capture("15-carnet", tree)
    preview(IMPORTED[0])
    tree = wait(r"Aucune nouvelle adresse")
    if coords(tree, r"^Ajouter \d+ contacts?$"):
        raise RuntimeError("La même adresse peut être ajoutée deux fois")
    capture("16-doublon", tree)
    click(r"^Annuler$")
    wait(r"^21 contacts$")
    click(r"^Collectes$")
    wait(r"Saisie manuelle")
    scroll_click(r"Voir les ajouts")
    tree = wait(re.escape(IMPORTED[0]))
    if not coords(tree, r"^1 contact sur 21$"):
        raise RuntimeError("Le filtre ne contient pas exactement le nouveau contact")
    capture("17-ajouts", tree)
    click(r"^Exporter$")
    tree = wait(r"Exporter 1 contact$")
    if not coords(tree, r"^CSV\b") or not coords(tree, r"^TXT\b"):
        raise RuntimeError("Choix du format CSV ou TXT absent")
    capture("18-export-ajouts", tree)
    click(r"^Annuler$")
    check_crashes()
    print("OK : aperçu, modification, doublons, filtre par collecte et export d’un ajout jusqu’au choix du format.")


def main():
    OUT.mkdir(exist_ok=True)
    boot()
    before = install(OLD_VERSION)
    launch()
    capture("00-v130", wait(r"Accès rapides"))
    check_database(seed=True)
    launch()
    click(r"^Contacts$")
    capture("01-v130-contacts", wait(r"^40 contacts$"))
    check_crashes()
    print("OK : 40 contacts de test sur la version 1.3.0 avant migration.", flush=True)
    shell("am", "force-stop", PKG)
    if Path("dist/Extracteur-Mail-1.4.0.apk").is_file():
        middle = install("1.4.0")
        if not before or before != middle:
            raise RuntimeError("Date d’installation modifiée lors du passage en 1.4.0")
        launch()
        click(r"^Contacts$")
        capture("01-v140-contacts", wait(r"^20 contacts$"))
        check_crashes()
        shell("am", "force-stop", PKG)
        print("OK : migration intermédiaire 1.4.0, 20 contacts visibles.", flush=True)
    after = install(NEW_VERSION)
    if not before or before != after:
        raise RuntimeError("Date d’installation initiale modifiée ou indisponible")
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
        if label == "Contacts" and (not coords(tree, r"studio\d+@qa-fr\.fr")
                                    or coords(tree, r"@example\.org|demo\.invalid")):
            issues.append("Échec du filtrage des anciens exemples dans le carnet")
        previous = current
        check_crashes()
    if issues:
        raise RuntimeError(", ".join(issues))
    print("OK : mise à jour par-dessus la 1.3.0 et 4 écrans vérifiés.")
    print("OK : 20 contacts affichés hors exemples.")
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
    tree = wait(r"Accès rapides")
    if coords(tree, r"Tester la collecte|Essayer la démo"):
        raise RuntimeError("La démonstration est toujours visible")
    shell("input", "swipe", "530", "1740", "530", "720", "430")
    time.sleep(.5)
    tree = wait()
    capture("09-web", tree)
    if coords(tree, r"Tester la collecte|Essayer la démo"):
        raise RuntimeError("La démonstration est toujours visible en bas de page")
    shell("input", "swipe", "530", "720", "530", "1740", "430")
    time.sleep(.5)
    scroll_click(r"^Profils et contacts$")
    tree = wait(r"Page contact")
    if not coords(tree, r"Profil X"):
        raise RuntimeError("Raccourci de profil absent")
    capture("10-profils", tree)
    click(r"^Fermer$")
    click(r"^Contacts$")
    wait(r"^20 contacts$")
    click(r"^Sélectionner studio\d+@qa-fr\.fr$")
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
    print("OK : thèmes et panneau de profils vérifiés hors ligne.")
    click(r"^Effacer la recherche$")
    wait(r"^20 contacts$")
    test_import()
    check_database()
    print("OK : intégrité SQLite, 40 lignes d’origine préservées, une seule nouvelle adresse.")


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
