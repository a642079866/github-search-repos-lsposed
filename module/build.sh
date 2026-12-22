#!/usr/bin/env bash
# 手动构建 LSPosed 模块 APK（不依赖 gradle / 网络）
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
WORK="$(cd "$ROOT/.." && pwd)"
SDK="${ANDROID_SDK:-$HOME/Android}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
XPOSED="$WORK/libs/xposed-api-82.jar"
JAVA_HOME="${JAVA_HOME:-/home/hml/.local/share/rea/jdk21}"
JAVAC="$JAVA_HOME/bin/javac"
KEYTOOL="$JAVA_HOME/bin/keytool"
[ -x "$JAVAC" ] || JAVAC="javac"
[ -x "$KEYTOOL" ] || KEYTOOL="keytool"

# 编译前自检：源码里的项目地址、清单/资源里的项目地址、本脚本里的项目地址必须一致
URL_CONST="https://github.com/a642079866/github-search-repos-lsposed"
grep -q "$URL_CONST" "$ROOT/src/com/wb/ghsearch/HookEntry.java" || { echo "HookEntry.PROJECT_URL 与预期地址不一致"; exit 1; }
grep -q "$URL_CONST" "$ROOT/res/values/strings.xml" || { echo "strings.xml project_url 与预期地址不一致"; exit 1; }

VERSION_CODE=2
VERSION_NAME="1.0.1"
PROJECT_URL="https://github.com/a642079866/github-search-repos-lsposed"
APK_NAME="GitHubSearchRepos-v${VERSION_NAME}.apk"

OUT="$ROOT/build"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/res" "$WORK/release"

echo "==> project: $PROJECT_URL"
echo "==> building v${VERSION_NAME} (versionCode ${VERSION_CODE})"
echo "==> 1/6 javac"
find "$ROOT/src" -name '*.java' | sed 's/.*/"&"/' > "$OUT/sources.txt"
"$JAVAC" -source 8 -target 8 -nowarn -encoding UTF-8 \
  -cp "$PLATFORM:$XPOSED" \
  -d "$OUT/classes" "@$OUT/sources.txt"

echo "==> 2/6 d8"
mapfile -t CLASSES < <(find "$OUT/classes" -name '*.class')
"$BT/d8" --lib "$PLATFORM" --min-api 26 --output "$OUT/dex" "${CLASSES[@]}"

echo "==> 3/6 aapt2 compile/link"
"$BT/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/base.apk" -I "$PLATFORM" \
  --manifest "$ROOT/AndroidManifest.xml" \
  -A "$ROOT/assets" \
  --min-sdk-version 26 --target-sdk-version 35 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  "$OUT/res.zip"

echo "==> 4/6 打包 dex"
cp "$OUT/dex/classes.dex" "$OUT/classes.dex"
(cd "$OUT" && zip -q -u base.apk classes.dex)

echo "==> 5/6 zipalign"
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"

echo "==> 6/6 签名"
KS="$WORK/libs/ghsearch-debug.keystore"
if [ ! -f "$KS" ]; then
  "$KEYTOOL" -genkeypair -keystore "$KS" -alias ghsearch -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass androidandroid -keypass androidandroid \
    -dname "CN=GitHubSearchRepos, O=WB, C=CN" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:androidandroid \
  --key-pass pass:androidandroid --out "$WORK/release/$APK_NAME" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$WORK/release/$APK_NAME" | head -3

ls -lh "$WORK/release/$APK_NAME"
echo "BUILD OK"
