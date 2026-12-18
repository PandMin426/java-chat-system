@echo off
rem Build user.jar, admin.jar, server.jar and copy them with config.example.properties into release\.
rem Run from anywhere: build_release.bat
setlocal
cd /d "%~dp0.."

call .\mvnw.cmd -DskipTests package
if errorlevel 1 (
    echo Build failed.
    exit /b 1
)

if not exist release mkdir release
copy /y src\user\target\user.jar release\user.jar >nul || exit /b 1
copy /y src\admin\target\admin.jar release\admin.jar >nul || exit /b 1
copy /y src\server\target\server-1.0.0-SNAPSHOT.jar release\server.jar >nul || exit /b 1
copy /y config.example.properties release\config.example.properties >nul || exit /b 1

echo.
echo release\ ready: user.jar, admin.jar, server.jar, config.example.properties
echo Copy config.example.properties to config.properties next to the jars and fill it in.
endlocal
