@echo off
SET SDK_PATH=D:\Android\Sdk
SET ADB=%SDK_PATH%\platform-tools\adb.exe
SET DHU=%SDK_PATH%\extras\google\auto\desktop-head-unit.exe

echo [1/3] Forwarding Android Auto port (5277)...
"%ADB%" forward tcp:5277 tcp:5277

echo [2/3] Requesting Head Unit Server start (may require manual action)...
"%ADB%" shell am startservice -n com.google.android.projection.gearhead/.companion.DeveloperHeadUnitNetworkService >nul 2>&1

echo [3/3] Launching Desktop Head Unit...
echo -------------------------------------------------------------
echo IMPORTANT: If the DHU window stays black:
echo 1. Go to Emulator Settings - Connected Devices - Android Auto
echo 2. Tap Version 10 times
echo 3. Three-dot menu - Start head unit server
echo -------------------------------------------------------------
start "" "%DHU%"
