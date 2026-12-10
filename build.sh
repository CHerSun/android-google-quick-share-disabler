#!/usr/bin/env bash
# Builds build/quick-share-keeper.apk from AndroidManifest.xml and src/. Needs a JDK (javac, java, jar, keytool)
# and the Android SDK packages build-tools 35.0.0 and platform 35 under $ANDROID_HOME. No Gradle.
#   ANDROID_HOME=/path/to/sdk ./build.sh
#   BUILD_TOOLS=android-15 ./build.sh      build-tools 35.0.0 unpacks itself into a folder named android-15
#   KEYSTORE=/path/to/keystore.jks KEYSTORE_PASSWORD=... ./build.sh
#                                          sign with that keystore, which must hold exactly one key
# Without KEYSTORE the APK is signed with a throwaway key made in build/, good enough to install.
# KEY_PASSWORD is only needed when the key's password differs from the keystore's.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-}"
BT="$SDK/build-tools/${BUILD_TOOLS:-35.0.0}"
AJ="$SDK/platforms/android-35/android.jar"
# The tools end in .exe on Windows
if [ -f "$BT/aapt2.exe" ]; then EXT=.exe; else EXT=; fi
if [ -z "$SDK" ] || [ ! -f "$AJ" ] || [ ! -f "$BT/aapt2$EXT" ]; then
    echo "Android build-tools 35.0.0 and platform 35 were not found. Set ANDROID_HOME to the Android SDK." >&2
    exit 1
fi
rm -rf build/classes build/dex      # only these two directories are removed, nothing else under build/
mkdir -p build/classes build/dex

# 1. manifest -> APK skeleton with the binary AndroidManifest.xml
"$BT/aapt2$EXT" link -o build/base.apk --manifest AndroidManifest.xml -I "$AJ"
# 2. sources -> class files -> one dex
# shellcheck disable=SC2046  # one argument per file is what javac and D8 need
javac --release 8 -nowarn -cp "$AJ" -d build/classes $(find src -name '*.java')
# shellcheck disable=SC2046
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --lib "$AJ" --min-api 24 --output build/dex $(find build/classes -name '*.class')
# 3. put the dex into the APK
jar uf build/base.apk -C build/dex classes.dex
# 4. align; Android 11+ needs at least a v2 signature, which apksigner adds next
"$BT/zipalign$EXT" -f -p 4 build/base.apk build/aligned.apk
# 5. sign. Without KEYSTORE a throwaway key is made in build/: good enough to install, different on every machine.
if [ -z "${KEYSTORE:-}" ]; then
    [ -f build/throwaway.jks ] || keytool -genkeypair -keystore build/throwaway.jks -alias keeper -keyalg RSA \
        -keysize 2048 -validity 10950 -storepass android -keypass android -dname "CN=Quick Share Keeper"
    KEYSTORE=build/throwaway.jks
    KEYSTORE_PASSWORD=android
    export KEYSTORE_PASSWORD
fi
# apksigner reads the passwords from the environment, which keeps them out of the process list
export KEY_PASSWORD="${KEY_PASSWORD:-$KEYSTORE_PASSWORD}"
java -jar "$BT/lib/apksigner.jar" sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASSWORD \
    --key-pass env:KEY_PASSWORD --out build/quick-share-keeper.apk build/aligned.apk
java -jar "$BT/lib/apksigner.jar" verify build/quick-share-keeper.apk
echo "built build/quick-share-keeper.apk ($(wc -c < build/quick-share-keeper.apk | tr -d ' ') bytes)"
