"""Tests des actions groupées sur un émulateur jetable sans réseau."""
from pathlib import Path
import re
import sqlite3
import tempfile
import smoke as q

old="1.5.0"
new="1.6.0"
q.OLD_VERSION=old
q.NEW_VERSION=new
q.OLD_SHA256="4923c9793f6d1d4e3f2d55e46e264943085e6afbe64df88be2272f92e31d3814"

def capture(name,pattern):
    return q.capture(name,q.wait(pattern))

def click(pattern):
    q.click(pattern)

def verify_only_legacy():
    if q.shell("getprop","ro.kernel.qemu")!="1" or q.shell("getprop","ro.debuggable")!="1":
        raise RuntimeError("Réservé aux émulateurs jetables")
    q.shell("am","force-stop",q.PKG)
    q.adb("root")
    q.adb("wait-for-device")
    try:
        if q.shell("id","-u")!="0":raise RuntimeError("Émulateur sans accès de contrôle")
        with tempfile.TemporaryDirectory() as tmp:
            local=Path(tmp)/"local.db"
            q.adb("pull",q.DB,str(local))
            for extension in ("-wal","-journal"):
                if q.shell("test -s "+q.DB+extension+" && echo present",check=False):
                    q.adb("pull",q.DB+extension,str(local)+extension)
            with sqlite3.connect(local) as db:
                assert db.execute("PRAGMA integrity_check").fetchone()==("ok",)
                assert sorted(db.execute("SELECT mail,source FROM contacts"))==sorted(q.LEGACY)
    finally:
        q.adb("unroot")
        q.adb("wait-for-device")
    print("OK : suppression du carnet visible et intégrité des 20 anciennes lignes masquées.",flush=True)

def main():
    q.OUT.mkdir(exist_ok=True)
    q.boot()
    before=q.install(old)
    q.launch()
    q.wait(r"Accès rapides")
    q.check_database(seed=True)
    q.launch()
    click(r"^Contacts$")
    capture("00-v150",r"^20 contacts$")
    q.shell("am","force-stop",q.PKG)
    after=q.install(new)
    assert before and before==after, "Date d’installation modifiée"
    q.launch()
    click(r"^Contacts$")
    tree=q.wait(r"^20 contacts$")
    for label in ("Tout sélectionner","Tout copier","Tout effacer"):
        if not q.coords(tree,r"^"+label+"$"):
            raise RuntimeError("Bouton direct absent "+label)
    q.capture("01-actions",tree)
    click(r"^Tout sélectionner$")
    capture("02-selection",r"^20 sélectionnés sur 20$")
    click(r"^Copier \(20\)$")
    click(r"^Tout désélectionner$")
    q.wait(r"^20 contacts$")
    click(r"^Ajouter des contacts$")
    click(r"^Coller$")
    if "mInputShown=true" in q.shell("dumpsys","input_method"):
        q.shell("input","keyevent","KEYCODE_BACK")
    click(r"^Analyser$")
    tree=q.wait(r"Aucune nouvelle adresse")
    if not q.coords(tree,r"20 adresses uniques") or not q.coords(tree,r"20 déjà enregistrées"):
        raise RuntimeError("Le presse-papiers ne contient pas les 20 contacts")
    q.capture("03-copie-verifiee",tree)
    click(r"^Annuler$")
    click(r"^Tout effacer$")
    capture("04-confirmation",r"Supprimer 20 contacts")
    click(r"^Annuler$")
    q.wait(r"^20 contacts$")
    print("OK : sélection intégrale, copie de 20 adresses vérifiée par collage, désélection et annulation de la suppression.",flush=True)
    click(r"^Rechercher un contact$")
    q.shell("input","text","studio17")
    capture("05-recherche",r"1 contact sur 20")
    click(r"^Effacer les résultats$")
    capture("06-suppression-filtre",r"Supprimer 1 contact")
    click(r"^Supprimer$")
    q.wait(r"Aucun résultat")
    click(r"^Effacer la recherche$")
    q.wait(r"^19 contacts$")
    print("OK : un filtre de recherche protège les autres 19 contacts.",flush=True)
    click(r"^Tout effacer$")
    capture("07-effacer-tout",r"Supprimer 19 contacts")
    click(r"^Supprimer$")
    capture("08-vide",r"^Aucun contact$")
    q.check_crashes()
    verify_only_legacy()

if __name__=="__main__":
    try:
        main()
    except Exception:
        try:
            (q.OUT/"failure.png").write_bytes(q.adb("exec-out","screencap","-p",check=False))
            (q.OUT/"failure.log").write_bytes(q.adb("logcat","-d","-t","500",check=False))
        except Exception as e:
            print("Diagnostic indisponible",e)
        raise
