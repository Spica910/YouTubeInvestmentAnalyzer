@echo off
echo Building YouTube Investment Analyzer (Debug)...
echo.

REM Clean previous builds
echo Cleaning previous builds...
call gradlew.bat clean

echo.
echo Building debug APK...
call gradlew.bat assembleDebug

echo.
if %ERRORLEVEL% EQU 0 (
    echo Build successful!
    echo APK location: app\build\outputs\apk\debug\app-debug.apk
) else (
    echo Build failed! Check the errors above.
)

pause