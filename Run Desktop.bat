@echo off
rem Run the desktop app. Same thing the old shortcut did, minus the binary mystery meat.
cd /d "%~dp0"
call gradlew.bat :desktopApp:run
pause
