#!/bin/sh
set -eu
if [ -n "${VARIANT:-}" ]; then
    case "$VARIANT" in
        release) task=assembleRelease ;;
        dev) task=assembleDev ;;
        *) echo "Unsupported Android variant" >&2; exit 1 ;;
    esac
    ./gradlew ":app:$task" "-PutaruVersion=${VERSION_NAME:?}" "-PutaruVersionCode=${CODE:?}" \
        -Pabi=arm64-v8a,x86_64
    cp "app/build/outputs/apk/$VARIANT/app-$VARIANT-unsigned.apk" unsigned.apk
    exit 0
fi

# Preserve the standalone development build for local ARM devices.
mkdir -p dist
./gradlew :app:assembleDev
cp app/build/outputs/apk/dev/app-dev-unsigned.apk dist/Utaru-arm64-v8a.apk
tools="$ANDROID_HOME/build-tools/36.0.0"
apk="dist/Utaru-arm64-v8a.apk"
expected="io.github.yrmuq.utaru.mobile.dev"
if [ "$("$tools/aapt2" dump packagename "$apk")" != "$expected" ]; then
    echo "Refusing to sign $apk with the development key: expected $expected" >&2
    exit 1
fi
"$tools/zipalign" -c -P 16 4 "$apk"
