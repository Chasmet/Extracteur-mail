#!/bin/bash
set -euo pipefail
T=${TOOLS:-/tmp/android}
B=${BUILD_TOOLS:-$T/android-15}
A=${ANDROID_JAR:-$T/android-35/android.jar}
rm -rf out
mkdir -p out/{classes,dex}
"$B/aapt2" compile --dir res -o out/res.zip
"$B/aapt2" link -I "$A" --manifest AndroidManifest.xml -o out/base.apk out/res.zip
java -jar "$T/ecj.jar" -proc:none -nowarn -1.8 -cp "$A:$T/jsoup.jar" -d out/classes src/*.java
(cd out/classes && zip -qr ../code.jar .)
"$B/d8" --min-api 28 --lib "$A" --output out/dex out/code.jar "$T/jsoup.jar"
(cd out/dex && zip -q ../base.apk classes*.dex)
zip -q out/base.apk ICON-LICENSE.txt
"$B/zipalign" -f 4 out/base.apk out/aligned.apk
"$B/apksigner" sign --ks "$KEYSTORE" --ks-pass env:STOREPASS --out out/Extracteur-Mail-1.4.0.apk out/aligned.apk
"$B/apksigner" verify --verbose --print-certs out/Extracteur-Mail-1.4.0.apk
