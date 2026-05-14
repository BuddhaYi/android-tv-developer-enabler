#!/usr/bin/env bash
# Build android-tv-developer-enabler.apk from sources.
#
# No Gradle — uses raw Android build tools. Requires ANDROID_HOME to point
# at an Android SDK with at least one build-tools/<version>/ subdirectory
# and a platforms/android-<api>/ subdirectory.
#
# Output: ./dev-enabler.apk
set -euo pipefail

PKG="com.gelab.devenab"
APP_NAME="dev-enabler"
TARGET_API=33
MIN_API=21

# ── Resolve Android SDK ────────────────────────────────────────────
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" || ! -d "$SDK" ]]; then
    # macOS default
    if [[ -d "$HOME/Library/Android/sdk" ]]; then
        SDK="$HOME/Library/Android/sdk"
    # Linux default
    elif [[ -d "$HOME/Android/Sdk" ]]; then
        SDK="$HOME/Android/Sdk"
    else
        echo "ERROR: Set ANDROID_HOME to your Android SDK path." >&2
        exit 1
    fi
fi
echo "Android SDK: $SDK"

# Pick latest build-tools
BUILD_TOOLS_DIR="$(ls -1d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)"
if [[ -z "$BUILD_TOOLS_DIR" ]]; then
    echo "ERROR: No build-tools/ found in $SDK" >&2
    exit 1
fi
echo "build-tools: $BUILD_TOOLS_DIR"

# Pick android.jar matching TARGET_API (fallback to highest available)
ANDROID_JAR="$SDK/platforms/android-${TARGET_API}/android.jar"
if [[ ! -f "$ANDROID_JAR" ]]; then
    ANDROID_JAR="$(ls -1 "$SDK"/platforms/android-*/android.jar 2>/dev/null | sort -V | tail -1)"
fi
if [[ ! -f "$ANDROID_JAR" ]]; then
    echo "ERROR: android.jar not found in $SDK/platforms/" >&2
    exit 1
fi
echo "android.jar: $ANDROID_JAR"

# Tool binaries
AAPT="$BUILD_TOOLS_DIR/aapt"
D8="$BUILD_TOOLS_DIR/d8"
ZIPALIGN="$BUILD_TOOLS_DIR/zipalign"
APKSIGNER="$BUILD_TOOLS_DIR/apksigner"

for t in "$AAPT" "$D8" "$ZIPALIGN" "$APKSIGNER"; do
    if [[ ! -x "$t" ]]; then
        echo "ERROR: missing $t" >&2
        exit 1
    fi
done

# ── Build pipeline ─────────────────────────────────────────────────
BUILD="build"
rm -rf "$BUILD"
mkdir -p "$BUILD/classes" "$BUILD/dex"

echo "[1/5] aapt package resources + manifest"
"$AAPT" package -f \
    -M AndroidManifest.xml \
    -I "$ANDROID_JAR" \
    -F "$BUILD/unsigned.apk"

echo "[2/5] javac compile sources"
find src -name "*.java" > "$BUILD/sources.txt"
javac -source 1.8 -target 1.8 \
    -bootclasspath "$ANDROID_JAR" \
    -d "$BUILD/classes" \
    @"$BUILD/sources.txt"

echo "[3/5] d8 → classes.dex"
"$D8" --min-api "$MIN_API" \
    --output "$BUILD/dex" \
    $(find "$BUILD/classes" -name "*.class")

echo "[4/5] add classes.dex to APK"
(cd "$BUILD" && cp unsigned.apk staged.apk && \
    cp dex/classes.dex . && \
    "$AAPT" add staged.apk classes.dex)

echo "[5/5] zipalign + apksigner"
"$ZIPALIGN" -f 4 "$BUILD/staged.apk" "$BUILD/aligned.apk"

# Create debug keystore on first build
KEYSTORE="debug.keystore"
if [[ ! -f "$KEYSTORE" ]]; then
    echo "Creating debug keystore..."
    keytool -genkey -v \
        -keystore "$KEYSTORE" \
        -storepass android -keypass android \
        -alias androiddebugkey \
        -dname "CN=Android Debug,O=Android,C=US" \
        -keyalg RSA -keysize 2048 -validity 10000
fi

"$APKSIGNER" sign \
    --ks "$KEYSTORE" \
    --ks-pass pass:android \
    --key-pass pass:android \
    --out "${APP_NAME}.apk" \
    "$BUILD/aligned.apk"

echo
echo "✓ Built ${APP_NAME}.apk ($(stat -f%z "${APP_NAME}.apk" 2>/dev/null || stat -c%s "${APP_NAME}.apk") bytes)"
echo "  Install: adb install ${APP_NAME}.apk"
