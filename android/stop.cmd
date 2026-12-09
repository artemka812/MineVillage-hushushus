@echo off
cd /d "%~dp0"
".tools\sdk\platform-tools\adb.exe" -s emulator-5554 emu kill
