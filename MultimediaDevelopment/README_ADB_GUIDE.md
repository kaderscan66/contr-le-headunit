# Multimedia development — Guide ac8257_demo (Super Max) & Test sur 2 Téléphones

Véhicule configuré : **Geely Coolray Super Max (SX11 / ac8257_demo (2025-2026))**
Version Android cible : **Android 9 (API 28) — userdebug** · SoC : **ac8257 (arm64-v8a)** · Résolution : **1920x720**

## 1. Générer les 2 fichiers APK (App A Téléphone + App B Tablette)

- **Option rapide (sans installer Android Studio)** : Créez un dépôt privé GitHub et poussez ce dossier. Le workflow inclus `.github/workflows/build_apks.yml` compile automatiquement **app-A-phone-client-apk** et **app-B-tablet-server-apk**.
- **Option locale (Android Studio / Gradle)** : Lancez `build_apks.bat` (Windows) ou `./build_apks.sh` (Mac/Linux).

## 2. Tester facilement sur 2 téléphones Android (avant d'aller dans la voiture)

1. Installez **App B** (`tablet-server-debug.apk`) sur le téléphone 2 (qui simule la tablette auto).
2. Installez **App A** (`phone-client-debug.apk`) sur votre téléphone principal.
3. Connectez les deux téléphones au même Wi-Fi (ou partage de connexion).
4. Activez le service d'accessibilité sur le téléphone 2, puis testez depuis le téléphone 1.

## 3. Commandes ADB réelles pour votre tablette Geely Coolray (ac8257_demo userdebug)

```bash
# 1. Connexion ADB (USB ou Wi-Fi)
adb connect 192.168.1.45:5555

# 2. Trouver l'activité exacte de climatisation et réglages véhicule Simba
adb shell dumpsys package com.simba.aircondition | grep -A 5 "Activity Resolver"
adb shell dumpsys package com.simba.vehiclesettings | grep -A 5 "Activity Resolver"

# 3. Ouvrir l'écran Climatisation puis capturer le XML UI Automator
adb shell monkey -p com.simba.aircondition -c android.intent.category.LAUNCHER 1
adb shell uiautomator dump /sdcard/hvac_dump.xml
adb pull /sdcard/hvac_dump.xml ./hvac_dump.xml

# 4. Installer App B sur la tablette et activer l'Accessibilité sans root
adb install -r tablet-server/build/outputs/apk/debug/tablet-server-debug.apk
adb shell settings put secure enabled_accessibility_services com.multimediadev.tablet/.service.HeadUnitAccessibilityService
adb shell settings put secure accessibility_enabled 1
```
