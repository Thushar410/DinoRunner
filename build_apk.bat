@echo off
set "JAVA_HOME=C:\Users\Thushar\.jdks\jbr-17.0.14"
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo ============================================
echo   Building Dino Runner Universal Release APK...
echo ============================================

call gradlew.bat assembleRelease

if %ERRORLEVEL% EQU 0 (
    copy /Y "app\build\outputs\apk\release\app-release.apk" "DinoRunner.apk"
    echo.
    echo ============================================
    echo   BUILD SUCCESSFUL!
    echo   Universal APK generated: DinoRunner.apk
    echo ============================================
) else (
    echo.
    echo [ERROR] Build failed. Please check above logs.
)
pause
