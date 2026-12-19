"""Contrôle du script réellement compilé. Aucun site tiers, seulement un fichier de test."""
from pathlib import Path
import tempfile
import shutil
import subprocess
import sys
import sqlite3

single, scrolling, where = Path(sys.argv[1]).read_text().split("\n", 2)
db = sqlite3.connect(":memory:")
db.execute("CREATE TABLE contacts(mail TEXT PRIMARY KEY, source TEXT, batch TEXT)")
db.executemany("INSERT INTO contacts VALUES(?,?,?)", [
    ("contact@exemple.fr","site.fr","a"), ("test@example.org","site.fr",None),
    ("autre@exemple.fr","demo.invalid",None), ("mail@exemple.fr","site.fr","b")])
assert db.execute("SELECT COUNT(*) FROM contacts WHERE "+where).fetchone() == (2,)
assert db.execute("SELECT mail FROM contacts WHERE "+where+" AND batch=?", ("a",)).fetchall() == [("contact@exemple.fr",)]

fixture = """<!doctype html><meta charset="utf-8"><style>body{height:4000px}</style>
<p>Contact public contact@exemple.fr</p><p style="display:none">invisible@exemple.fr</p>
<a href="MAILTO:Info+Pro%40exemple.fr?body=private@exemple.fr">Écrire</a>
<a style="visibility:hidden" href="mailto:hidden@exemple.fr">Masqué</a>
<script>
const page=()=>SINGLE;
const scrollPage=()=>SCROLLING;
function check(ok,msg){if(!ok)throw new Error(msg)}
try{
 const r=page();
 check(r[1].includes('Info+Pro%40exemple.fr') && r[1].includes('contact@exemple.fr'),'contact');
 check(!/private|hidden|invisible/.test(r[1]),'texte invisible ou paramètres');
 check(scrollY===0,'déplacement inattendu');
 scrollPage();check(scrollY>0,'pas de défilement');
 document.body.innerHTML='<h1>Too many requests</h1>';check(scrollPage()[1]===null,'limite');
 document.body.innerHTML='<iframe title="CAPTCHA"></iframe>';check(page()[1]===null,'captcha');
 document.body.innerText='x'.repeat(200001);check(page()[4]===true,'texte trop long');
 document.body.innerText='OK_SCAN';
}catch(e){document.body.innerText=String(e)}
</script>""".replace("SINGLE",single).replace("SCROLLING",scrolling)

with tempfile.TemporaryDirectory() as tmp:
    page = Path(tmp)/"page.html"
    page.write_text(fixture)
    chrome = shutil.which("google-chrome") or shutil.which("chromium")
    result = subprocess.run([chrome, "--headless", "--no-sandbox", "--disable-background-networking",
                             "--disable-gpu", "--user-data-dir="+tmp+"/chrome", "--dump-dom", page.as_uri()],
                            capture_output=True, timeout=40, check=True, text=True)
    if ">OK_SCAN</body>" not in result.stdout:
        raise AssertionError(result.stdout[-350:])
    print("OK : page fixe, défilement, liens visibles, contrôles d’accès, taille et filtre du journal.")
