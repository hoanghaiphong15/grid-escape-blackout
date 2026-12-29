@echo off
cd /d "%~dp0"
java -jar GridEscape.jar --demo
if errorlevel 1 pause
