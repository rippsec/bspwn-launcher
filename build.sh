#!/usr/bin/env bash
# Build build/bspwn-launcher.apk. "./build.sh install" also installs it over adb.
set -euo pipefail
cd "$(dirname "$0")"
# javac, java and keytool come from JAVA_HOME when set, otherwise from PATH
if [[ -n ${JAVA_HOME:-} ]]; then PATH="$JAVA_HOME/bin:$PATH"; fi
SDK=${ANDROID_HOME:-$HOME/Android/Sdk}
BT=$SDK/build-tools/35.0.0
JAR=$SDK/platforms/android-35/android.jar

rm -rf build
mkdir -p build/classes build/test build/dex
javac -encoding UTF-8 -d build/test src/dev/bspwn/launcher/{Pins,Sort,Format,Palette,Marks,Symbols,Names,Saved,Pending,Web,Layout,Drawing,Backup}.java test/*.java
java -cp build/test dev.bspwn.launcher.PinsTest
java -cp build/test dev.bspwn.launcher.SortTest
java -cp build/test dev.bspwn.launcher.FormatTest
java -cp build/test dev.bspwn.launcher.PaletteTest
java -cp build/test dev.bspwn.launcher.MarksTest
java -cp build/test dev.bspwn.launcher.SymbolsTest
java -cp build/test dev.bspwn.launcher.NamesTest
java -cp build/test dev.bspwn.launcher.SavedTest
java -cp build/test dev.bspwn.launcher.PendingTest
java -cp build/test dev.bspwn.launcher.WebTest
java -cp build/test dev.bspwn.launcher.LayoutTest
java -cp build/test dev.bspwn.launcher.BackupTest

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml -A assets -o build/unaligned.apk build/res.zip
javac -encoding UTF-8 -source 8 -target 8 -Xlint:-options -classpath "$JAR:$BT/core-lambda-stubs.jar" -d build/classes src/dev/bspwn/launcher/*.java
"$BT/d8" --release --min-api 21 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unaligned.apk classes.dex)
"$BT/zipalign" -f 4 build/unaligned.apk build/bspwn-launcher.apk
# local signing key: keep it, updates must be signed with the same one
[[ -f signing.keystore ]] || keytool -genkeypair -keystore signing.keystore -storepass android -keypass android \
    -alias launcher -keyalg RSA -keysize 2048 -validity 10000 -dname CN=bspwn
"$BT/apksigner" sign --ks signing.keystore --ks-pass pass:android build/bspwn-launcher.apk
"$BT/apksigner" verify build/bspwn-launcher.apk
ls -lh build/bspwn-launcher.apk

if [[ ${1:-} == install ]]; then
    adb install --no-incremental -r build/bspwn-launcher.apk
    # some phones drop the default home app on update
    adb shell cmd package set-home-activity dev.bspwn.launcher/.Main
    # updating kills the app and leaves the stock launcher in front: go home again
    adb shell input keyevent KEYCODE_HOME
fi
