@echo off
cd /d "%~dp0"
java -jar PathfindingSandbox.jar
if errorlevel 1 pause
