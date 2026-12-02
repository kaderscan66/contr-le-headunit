#!/usr/bin/env bash
set -e
echo "Compilation de App A (Téléphone) et App B (Tablette)..."
gradle :phone-client:assembleDebug :tablet-server:assembleDebug
echo "App A : phone-client/build/outputs/apk/debug/phone-client-debug.apk"
echo "App B : tablet-server/build/outputs/apk/debug/tablet-server-debug.apk"
