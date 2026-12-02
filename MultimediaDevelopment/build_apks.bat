@echo off
echo Compilation des deux applications Android (.apk)...
call gradlew.bat :phone-client:assembleDebug :tablet-server:assembleDebug
echo.
echo APK App A (Telephone) : phone-client\build\outputs\apk\debug\phone-client-debug.apk
echo APK App B (Tablette)  : tablet-server\build\outputs\apk\debug\tablet-server-debug.apk
pause
