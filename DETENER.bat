@echo off
setlocal EnableExtensions
title Aprendo IA - Detener

for %%N in (8080 8081 8082 8083 8761) do (
  for /f "tokens=5" %%A in ('netstat -ano ^| findstr ":%%N " ^| findstr "LISTENING"') do taskkill /PID %%A /F >nul 2>&1
)
taskkill /FI "WINDOWTITLE eq ms-puntos*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq ms-jugadores*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq ms-notificaciones*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq eureka-server*" /T /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq api-gateway*" /T /F >nul 2>&1
taskkill /IM scrcpy.exe /F >nul 2>&1

set "ADB="
where adb >nul 2>&1
where adb >nul 2>&1
if not errorlevel 1 set "ADB=adb"
if not defined ADB if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if defined ADB "%ADB%" reverse --remove-all >nul 2>&1

echo Todo detenido.
pause
