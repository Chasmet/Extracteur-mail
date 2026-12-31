"""Generate the Gradle project archive and an index with every source file unabridged."""
from pathlib import Path
import base64, hashlib, zipfile, stat
base=Path("bot")
paths=sorted(p for p in base.rglob("*") if p.is_file() and not p.name.endswith((".apk",".idsig",".pyc")) and not any(part in {"dist",".gradle","build",".github","__pycache__"} for part in p.parts))
paths+=sorted(Path(".github/workflows").glob("bot-*.yml"))
doc=["# CHK Bot · Projet Android complet", "", "La racine Gradle est le dossier bot. Les trois workflows se trouvent à la racine du dépôt. Le JAR du wrapper est représenté en Base64 dans ce document. L’archive contient le binaire directement.", "", "## Arborescence", "", "```text", *[str(p) for p in paths], "```", ""]
with zipfile.ZipFile("CHK-Bot-sources.zip","w",compression=zipfile.ZIP_DEFLATED) as z:
    for p in paths:
        z.write(p)
        lang={".java":"java",".md":"markdown",".gradle":"groovy",".html":"html",".js":"javascript",".xml":"xml",".py":"python",".yml":"yaml",".sh":"bash"}.get(p.suffix,"text")
        text=base64.encodebytes(p.read_bytes()).decode() if p.suffix==".jar" else p.read_text()
        doc.extend(["## "+str(p),"","````"+lang,text.rstrip("\n"),"````",""])
Path("CHK-Bot-fichiers.md").write_text("\n".join(doc))
with zipfile.ZipFile("CHK-Bot-sources.zip") as z:
    assert z.testzip() is None
    assert "bot/gradle/wrapper/gradle-wrapper.jar" in z.namelist()
    assert len(z.namelist())==len(paths)
print(f"{len(paths)} fichiers de projet vérifiés.")
