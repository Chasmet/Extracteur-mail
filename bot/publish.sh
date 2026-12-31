#!/usr/bin/env bash
set -euo pipefail
apk=$(ls bot/dist/CHK-Bot-*.apk | sort -V | tail -1)
name=$(basename "$apk")
version=${name#CHK-Bot-}
version=${version%.apk}
[[ $version =~ ^1\.0\.([0-9]+)$ ]]
vc=$((1+BASH_REMATCH[1]))
tool=$(find "$ANDROID_HOME/build-tools" -type f -name apksigner | sort -V | tail -1)
"$tool" verify --verbose --print-certs "$apk" | tee /tmp/chkcert
grep -F 'certificate SHA-256 digest: 41968a2c37acd7c787e93b81f2af0d2c0cff5aa91fe71e0b917eeb616ef1cc67' /tmp/chkcert
"$(dirname "$tool")/aapt" dump badging "$apk" >/tmp/chkinfo
grep -F "package: name='com.sync30.bot' versionCode='$vc' versionName='$version'" /tmp/chkinfo
sha256sum "$apk"
if [ "$1" != release ]; then exit 0; fi
tag="bot-v$version"
latest=$(gh api "repos/$GITHUB_REPOSITORY/releases/latest" --jq .tag_name)
if ! gh release view "$tag" >/dev/null 2>&1; then
  python3 bot/sources.py
  gh release create "$tag" "$apk" CHK-Bot-sources.zip CHK-Bot-fichiers.md --latest=false --target "$GITHUB_SHA" --title "CHK Bot $version" --notes-file bot/notes.md
fi
gh release download "$tag" --pattern "$name" --dir "$RUNNER_TEMP/controle"
cmp "$apk" "$RUNNER_TEMP/controle/$name"
test "$(gh api "repos/$GITHUB_REPOSITORY/releases/latest" --jq .tag_name)" = "$latest"
gh api "repos/$GITHUB_REPOSITORY/releases?per_page=30" | jq -e --arg t "$tag" --arg f "$name" 'any(.[]; .tag_name==$t and (.draft|not) and (.prerelease|not) and any(.assets[]; .name==$f and .size>0))'
echo "BOT-QA canal du bot et téléchargement confirmés. Canal principal inchangé."
