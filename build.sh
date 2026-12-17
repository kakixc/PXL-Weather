#!/bin/bash
set -eu
B=${B:-/tmp/android-15}
A=${A:-/tmp/android-35/android.jar}
T=$(mktemp -d)
mkdir "$T/classes"
"$B/aapt2" compile --dir res -o "$T/res.zip"
"$B/aapt2" link --java "$T" -I "$A" --manifest AndroidManifest.xml -o "$T/app.apk" "$T/res.zip"
java -jar "${ECJ:-/tmp/ecj.jar}" -1.8 -nowarn -classpath "$A" -d "$T/classes" *.java "$T"/winter/flurry/R.java
"$B/d8" --min-api 26 --lib "$A" --output "$T" "$T"/classes/winter/flurry/*.class
zip -qj "$T/app.apk" "$T/classes.dex"
"$B/zipalign" -f 4 "$T/app.apk" "$T/aligned.apk"
K=${KEY:-/tmp/snow.jks}
if [ ! -f "$K" ];then keytool -genkeypair -keystore "$K" -storepass "$PASS" -alias snow -keyalg RSA -validity 10000 -dname CN=Snow;fi
"$B/apksigner" sign --ks "$K" --ks-pass env:PASS --out ../PXL-Weather-2.7.apk "$T/aligned.apk"
"$B/apksigner" verify --verbose ../PXL-Weather-2.7.apk
