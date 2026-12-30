@echo off
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0Fahrtest.ps1" -Automatisch
pause
