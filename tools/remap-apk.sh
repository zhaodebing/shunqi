#!/bin/sh
# 构建产物 → remap dex（补回上游 remap 插件做的事）→ 重打包 → zipalign → 签名
# 用法: remap-apk.sh <unsigned.apk> <output.apk> <version>
set -e
JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export JAVA_HOME
export PATH=$JAVA_HOME/bin:$PATH
BT=/opt/android-sdk/build-tools/37.0.0
KS=${SHUNQI_KEYSTORE:?set SHUNQI_KEYSTORE}
IN=$1
OUT=$2
PASS=${SHUNQI_KEYSTORE_PASS:?set SHUNQI_KEYSTORE_PASS}
W=/tmp/remap-work
rm -rf "$W"
mkdir -p "$W"
cd "$W"
cp "$IN" app.apk
unzip -o -q app.apk classes.dex
java -cp "/tmp/dxlib:/tmp/dxlib/*" RemapDex classes.dex classes.remap.dex
python3 /tmp/repack1.py app.apk app.remap.apk classes.dex classes.remap.dex
$BT/zipalign -f -P 16 4 app.remap.apk "$W/aligned.apk"
$BT/apksigner sign --ks "$KS" --ks-key-alias lingxi --ks-pass pass:$PASS --key-pass pass:$PASS \
  --v1-signing-enabled false --out "$OUT" "$W/aligned.apk"
$BT/apksigner verify --print-certs "$OUT" | grep -E "SHA-256|Verified" | head -2
$BT/aapt dump badging "$OUT" 2>/dev/null | head -2
ls -l "$OUT"
sha256sum "$OUT"
