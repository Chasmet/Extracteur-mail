"""Offline-only UI tests, no X login or publication."""
import smoke as q
import sqlite3
import tempfile
from pathlib import Path
import time

q.OLD_VERSION="1.6.0"
q.NEW_VERSION="1.7.0"
q.OLD_SHA256="71b09958b0a1a5b086dd3f521d34fbe2c18c9cc10b13edc69b328c621caafc73"

def hide_keyboard():
    if "mInputShown=true" in q.shell("dumpsys","input_method"):
        q.shell("input","keyevent","KEYCODE_BACK")
        time.sleep(.5)

def verify_database():
    if q.shell("getprop","ro.kernel.qemu")!="1" or q.shell("getprop","ro.debuggable")!="1":
        raise RuntimeError("Émulateur jetable requis")
    q.shell("am","force-stop",q.PKG)
    q.adb("root");q.adb("wait-for-device")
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
                assert sorted(db.execute("SELECT mail,source FROM contacts"))==sorted(q.LEGACY+q.VISIBLE)
                assert db.execute("SELECT handle,state FROM reply_history").fetchall()==[("qa_fictive","sent")]
    finally:
        q.adb("unroot");q.adb("wait-for-device")
    print("OK : historique normalisé persistant, les 40 contacts historiques sont intacts.",flush=True)

def main():
    q.OUT.mkdir(exist_ok=True)
    q.boot()
    before=q.install(q.OLD_VERSION)
    q.launch();q.wait(r"Accès rapides")
    q.check_database(seed=True)
    after=q.install(q.NEW_VERSION)
    assert before and before==after, "Date d'installation modifiée"
    q.launch();q.click(r"^Contacts$");q.wait(r"^20 contacts$")
    q.click(r"^Web$");q.click(r"^Réponses préparées$")
    q.wait(r"Destinataire X")
    q.click(r"^@utilisateur$")
    q.shell("input","text","QA_Fictive");hide_keyboard()
    q.click(r"Écris ta réponse à personnaliser")
    q.shell("input","text","studio1@qa-fr.fr");hide_keyboard()
    q.capture("01-modele",q.wait(r"Copier et fermer"))
    q.click(r"^Copier et fermer$")
    q.wait(r"Accès rapides")
    # Android clipboard preview may intercept the first outside touch.
    time.sleep(8)
    q.click(r"^Contacts$")
    try:q.wait(r"^20 contacts$",timeout=6)
    except RuntimeError:q.click(r"^Contacts$");q.wait(r"^20 contacts$")
    q.click(r"^Ajouter des contacts$")
    q.click(r"^Coller$");hide_keyboard()
    q.click(r"^Analyser$")
    tree=q.wait(r"Aucune nouvelle adresse")
    assert q.coords(tree,r"1 déjà enregistrée")
    q.capture("02-copie",tree)
    q.click(r"^Annuler$")
    q.click(r"^Web$");q.wait(r"Accès rapides");q.click(r"^Réponses préparées$")
    q.capture("03-pending",q.wait(r"Réponse préparée pour @qa_fictive"))
    # Simule uniquement la confirmation utilisateur d'une publication FICTIVE.
    q.click(r"^Marquer comme publiée$")
    q.wait(r"Accès rapides")
    q.shell("am","force-stop",q.PKG);q.launch()
    q.click(r"^Réponses préparées$")
    q.click(r"^@utilisateur$");q.shell("input","text","QA_FICTIVE");hide_keyboard()
    tree=q.wait(r"Déjà répondu à @qa_fictive")
    assert not q.coords(tree,r"^Copier et fermer$")
    assert any("studio1@qa-fr.fr" in n.get("text","") for n in tree.iter("node"))
    q.capture("04-doublon",tree)
    print("OK : modèle sauvegardé, presse-papiers vérifié, détection du même compte après redémarrage.",flush=True)
    q.click(r"^Historique des réponses$")
    q.capture("05-historique",q.wait(r"^@qa_fictive$"))
    q.check_crashes()
    verify_database()

if __name__=="__main__":
    try:main()
    except Exception:
        try:
            (q.OUT/"failure.png").write_bytes(q.adb("exec-out","screencap","-p",check=False))
            (q.OUT/"failure.log").write_bytes(q.adb("logcat","-d","-t","500",check=False))
        except Exception as e:print("Diagnostic indisponible",e)
        raise
