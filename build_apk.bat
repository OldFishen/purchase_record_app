@echo off
chcp 65001 >nul
title AccountBook APK Builder (D: drive)
color 0A

echo ========================================
echo   AccountBook - APK Builder
echo   Project: D:\Codex_project
echo ========================================
echo.

set JAVA_HOME=D:\Codex_project\tools\jdk-17.0.19+10
set ANDROID_HOME=D:\Codex_project\tools\android-sdk
set PATH=%JAVA_HOME%\bin;%PATH%

cd /d D:\Codex_project

echo [OK] Java:
java -version 2>&1 | find "openjdk"
echo.

echo Cleaning old cache...
if exist ".gradle" rmdir /s /q ".gradle" 2>nul

echo.
echo ========================================
echo  Building Debug APK
echo ========================================
echo.

call .\gradlew.bat assembleDebug --no-daemon

echo.
if %ERRORLEVEL% EQU 0 (
    echo ========================================
    echo      BUILD SUCCESSFUL!
    echo ========================================
    echo.
    set APK=D:\Codex_project\app\build\outputs\apk\debug\app-debug.apk
    if exist "!APK!" (
        echo APK: !APK!
        for %%F in ("!APK!") do echo Size: %%~zF bytes
    )
) else (
    echo.
    echo Build failed. See errors above.
)

echo.
pause
