@echo off
rem Double-click to start the app. Press Ctrl+C or close this window to stop it.
title Spring Boot Security Starter
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java was not found. Install a Java 21 JDK, for example from https://adoptium.net/
  echo.
  pause
  exit /b 1
)
echo Starting. The first time can take a few minutes because Maven downloads the libraries.
echo When you see "Started StarterApplication", double-click "Try It.bat".
echo.
call "%~dp0mvnw.cmd" -q spring-boot:run
echo.
pause
