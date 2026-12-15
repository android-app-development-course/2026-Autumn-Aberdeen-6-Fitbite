@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0refresh-emulator-gallery.ps1" %*
echo.
pause
