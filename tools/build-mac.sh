#!/usr/bin/env bash
# Jesson 桌面 macOS / Linux (含 GitHub Actions) 构建脚本
set -euo pipefail

APPLICATION_ID="${1:-com.jesson.desktop}"
if [[ ! "$APPLICATION_ID" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]]; then
  echo "错误：ApplicationId 格式不正确：$APPLICATION_ID" >&2
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
SOURCE="$ROOT/source"
DIST="$ROOT/dist"
VERSION_FILE="$ROOT/version.json"

# 从 version.json 读取版本号与更新说明（支持环境变量覆盖）
read_version_field() {
  python3 - "$VERSION_FILE" "$1" "$2" <<'PY'
import json, sys, pathlib
p, key, fallback = pathlib.Path(sys.argv[1]), sys.argv[2], sys.argv[3]
if p.is_file():
    data = json.loads(p.read_text(encoding="utf-8"))
    val = data.get(key, fallback)
    print("" if val is None else val)
else:
    print(fallback)
PY
}

VERSION_CODE="${VERSION_CODE:-$(read_version_field versionCode 62)}"
VERSION_NAME="${VERSION_NAME:-$(read_version_field versionName 1.0.1)}"
RELEASE_TAG="${RELEASE_TAG:-$(read_version_field tag "v$VERSION_NAME")}"
RELEASE_REPO="${RELEASE_REPO:-jesson1222/jesson-desktop}"

# 自动探测同时具备 platforms (API >= 28) 与完整 build-tools 的 Android SDK 目录
SDK=""
PLATFORM_DIR=""
BUILD_TOOLS_DIR=""

pick_sdk_components() {
  local cand="$1"
  [[ -d "$cand/platforms" && -d "$cand/build-tools" ]] || return 1

  local best_api=0
  local best_plat=""
  local d base api
  for d in "$cand/platforms"/android-*; do
    [[ -d "$d" && -f "$d/android.jar" ]] || continue
    base="$(basename "$d")"
    if [[ "$base" =~ ^android-([0-9]+)$ ]]; then
      api="${BASH_REMATCH[1]}"
      if (( api >= 28 && api > best_api )); then
        best_api="$api"
        best_plat="$d"
      fi
    fi
  done
  [[ -n "$best_plat" ]] || return 1

  local best_bt=""
  local bt
  while IFS= read -r bt; do
    [[ -n "$bt" ]] || continue
    if [[ -x "$bt/aapt" && -x "$bt/d8" && -x "$bt/zipalign" && -x "$bt/apksigner" ]]; then
      best_bt="$bt"
      break
    fi
  done < <(find "$cand/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -Vr)
  [[ -n "$best_bt" ]] || return 1

  SDK="$cand"
  PLATFORM_DIR="$best_plat"
  BUILD_TOOLS_DIR="$best_bt"
  return 0
}

CANDIDATES=()
[[ -n "${ANDROID_HOME:-}" ]] && CANDIDATES+=("$ANDROID_HOME")
[[ -n "${ANDROID_SDK_ROOT:-}" ]] && CANDIDATES+=("$ANDROID_SDK_ROOT")
CANDIDATES+=(
  "/opt/homebrew/share/android-commandlinetools"
  "/usr/local/share/android-commandlinetools"
  "/usr/local/lib/android/sdk"
  "$HOME/Library/Android/sdk"
  "$HOME/Android/Sdk"
)

for cand in "${CANDIDATES[@]}"; do
  if pick_sdk_components "$cand"; then
    break
  fi
done

if [[ -z "$SDK" ]]; then
  echo "错误：未找到包含 platforms (API >= 28) 和 build-tools (含 aapt/d8/zipalign/apksigner) 的 Android SDK。" >&2
  exit 1
fi

# 优先使用 JDK 17（与 build-tools 34 的 d8 兼容；避免 JDK 21 触发 d8 8.2.2 空指针）
if [[ -z "${JAVA_HOME:-}" ]]; then
  for jcand in \
    "/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home" \
    "/opt/homebrew/opt/openjdk@17" \
    "/usr/local/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home" \
    "/usr/local/opt/openjdk@17"; do
    if [[ -x "$jcand/bin/javac" ]]; then
      export JAVA_HOME="$jcand"
      export PATH="$JAVA_HOME/bin:$PATH"
      break
    fi
  done
fi

find_java_tool() {
  local name="$1"
  if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/$name" ]]; then
    echo "$JAVA_HOME/bin/$name"
    return 0
  fi
  if command -v "$name" >/dev/null 2>&1; then
    command -v "$name"
    return 0
  fi
  echo "错误：未找到 $name。请安装 JDK 17 并设置 JAVA_HOME。" >&2
  exit 1
}

JAVAC="$(find_java_tool javac)"
JAR="$(find_java_tool jar)"
KEYTOOL="$(find_java_tool keytool)"

AAPT="$BUILD_TOOLS_DIR/aapt"
D8="$BUILD_TOOLS_DIR/d8"
ZIPALIGN="$BUILD_TOOLS_DIR/zipalign"
APKSIGNER="$BUILD_TOOLS_DIR/apksigner"
ANDROID_JAR="$PLATFORM_DIR/android.jar"

# 签名密钥默认保存在项目目录外；CI 环境通过 KEYSTORE_PATH 注入同一份签名证书以支持 OTA 无损覆盖升级
SIGNING_DIR="$HOME/.local/share/ShanlanCommunity/Signing"
KEYSTORE="${KEYSTORE_PATH:-$SIGNING_DIR/debug.jks}"
KEYSTORE_PASS="${KEYSTORE_PASS:-android}"
KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"
KEY_PASS="${KEY_PASS:-android}"
mkdir -p "$DIST" "$(dirname "$KEYSTORE")"

if [[ ! -f "$KEYSTORE" ]]; then
  "$KEYTOOL" -genkeypair \
    -keystore "$KEYSTORE" \
    -storepass "$KEYSTORE_PASS" \
    -keypass "$KEY_PASS" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi

WORK="$(mktemp -d "${TMPDIR:-/tmp}/jesson-desktop.XXXXXX")"
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$WORK/classes"

# 生成目标包名与版本号的临时 AndroidManifest.xml
python3 - "$SOURCE/AndroidManifest.xml" "$WORK/AndroidManifest.xml" "$APPLICATION_ID" "$VERSION_CODE" "$VERSION_NAME" <<'PY'
import sys, pathlib
src, dst, app_id, vcode, vname = sys.argv[1:6]
text = pathlib.Path(src).read_text(encoding="utf-8")
replacements = [
    ('package="cn.vv5.shanlan"', f'package="{app_id}"'),
    ('android:versionCode="40"', f'android:versionCode="{vcode}"'),
    ('android:versionName="1.0"', f'android:versionName="{vname}"'),
    ('android:name=".Main$Boot"', 'android:name="cn.vv5.shanlan.Main$Boot"'),
    ('android:name=".Main$Listener"', 'android:name="cn.vv5.shanlan.Main$Listener"'),
    ('android:name=".Main"', 'android:name="cn.vv5.shanlan.Main"'),
    ('android:name=".VehicleReceiver"', 'android:name="cn.vv5.shanlan.VehicleReceiver"'),
    ('android:name=".ApkFileProvider"', 'android:name="cn.vv5.shanlan.ApkFileProvider"'),
    ('android:authorities="cn.vv5.shanlan.updateprovider"', f'android:authorities="{app_id}.updateprovider"'),
]
for old, new in replacements:
    text = text.replace(old, new)
pathlib.Path(dst).write_text(text, encoding="utf-8")
PY

shopt -s nullglob
JAVA_FILES=("$SOURCE/src/"*.java)
if (( ${#JAVA_FILES[@]} == 0 )); then
  echo "错误：source/src 中没有 Java 源文件。" >&2
  exit 1
fi

echo "使用 SDK：$SDK"
echo "使用 Platform：$(basename "$PLATFORM_DIR") | Build-Tools：$(basename "$BUILD_TOOLS_DIR")"
echo "目标包名：$APPLICATION_ID | 版本：v$VERSION_NAME ($VERSION_CODE)"

"$JAVAC" -encoding UTF-8 -Xlint:-options -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$WORK/classes" "${JAVA_FILES[@]}"
"$JAR" cf "$WORK/code.jar" -C "$WORK/classes" cn
"$D8" --lib "$ANDROID_JAR" --min-api 26 --output "$WORK" "$WORK/code.jar"
"$AAPT" package -f -M "$WORK/AndroidManifest.xml" -S "$SOURCE/res" -A "$SOURCE/assets" -I "$ANDROID_JAR" -F "$WORK/raw.apk"
(cd "$WORK" && "$AAPT" add raw.apk classes.dex >/dev/null)
"$ZIPALIGN" -f 4 "$WORK/raw.apk" "$WORK/aligned.apk"

OUTPUT="$DIST/Jesson-desktop-debug.apk"
RELEASE_APK="$DIST/Jesson-desktop.apk"
"$APKSIGNER" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASS" \
  --key-pass "pass:$KEY_PASS" \
  --out "$OUTPUT" \
  "$WORK/aligned.apk"

"$APKSIGNER" verify --min-sdk-version 26 "$OUTPUT"
cp -f "$OUTPUT" "$RELEASE_APK"

# 生成供 GitHub Release 与 App OTA 读取的 latest.json
python3 - "$VERSION_FILE" "$RELEASE_APK" "$DIST/latest.json" "$VERSION_CODE" "$VERSION_NAME" "$RELEASE_TAG" "$RELEASE_REPO" <<'PY'
import hashlib, json, pathlib, sys
vfile, apk_path, out_path, vcode, vname, tag, repo = sys.argv[1:8]
notes = ""
if pathlib.Path(vfile).is_file():
    notes = json.loads(pathlib.Path(vfile).read_text(encoding="utf-8")).get("notes", "")
apk = pathlib.Path(apk_path)
sha = hashlib.sha256(apk.read_bytes()).hexdigest()
payload = {
    "versionCode": int(vcode),
    "versionName": vname,
    "tag": tag,
    "notes": notes,
    "apkName": apk.name,
    "size": apk.stat().st_size,
    "sha256": sha,
    "downloadUrl": f"https://github.com/{repo}/releases/download/{tag}/{apk.name}",
}
pathlib.Path(out_path).write_text(json.dumps(payload, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(f"构建完成：{apk_path}")
print(f"SHA256：{sha}")
print(f"已生成：{out_path}")
PY
