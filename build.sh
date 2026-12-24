#!/bin/sh
set -eu
cd "$(dirname "$0")"

sdk=${ANDROID_HOME:-$HOME/Android/Sdk}
tools=$sdk/build-tools/37.0.0
platform=$sdk/platforms/android-37.0/android.jar
[ -x "$tools/aapt2" ] && [ -f "$platform" ] || {
  echo "needs the Android SDK: sdkmanager 'build-tools;37.0.0' 'platforms;android-37.0'" >&2
  exit 1
}
export PATH="${JAVA_HOME:+$JAVA_HOME/bin:}$tools:$PATH"

version=$(cat VERSION)
code=$(echo "$version" | awk -F. '{ print $1 * 10000 + $2 * 100 + $3 }')
key=${USAGEHOOK_KEY:-$HOME/.android/debug.keystore}
export USAGEHOOK_KEY_PASS="${USAGEHOOK_KEY_PASS:-android}"

rm -rf ./build
mkdir -p build/classes build/dex

aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$platform" --manifest AndroidManifest.xml --min-sdk-version 29 --target-sdk-version 36 \
  --version-code "$code" --version-name "$version" --java build/gen -o build/bare.apk build/res.zip
javac --release 17 -Xlint:all,-serial -Werror -classpath "$platform" -d build/classes \
  $(find src build/gen -name '*.java')
d8 --release --min-api 29 --lib "$platform" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../bare.apk classes.dex)
zipalign -f 4 build/bare.apk build/aligned.apk

if [ ! -f "$key" ]; then
  mkdir -p "$(dirname "$key")"
  keytool -genkeypair -keystore "$key" -storetype PKCS12 -alias androiddebugkey -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Android Debug,O=Android,C=US" -storepass:env USAGEHOOK_KEY_PASS
fi
apksigner sign --ks "$key" --ks-pass env:USAGEHOOK_KEY_PASS --out "build/usagehook-$version.apk" build/aligned.apk
apksigner verify "build/usagehook-$version.apk"
echo "build/usagehook-$version.apk"
