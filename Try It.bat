@echo off
rem Double-click while the app is running to see what it allows and refuses.
title Try the Security Starter
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0demo.ps1"
echo.
pause
