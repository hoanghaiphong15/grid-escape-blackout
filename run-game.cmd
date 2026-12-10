@echo off
cd /d "%~dp0"
java -jar "%~dp0GridEscape.jar"
if errorlevel 1 (
  echo.
  echo Grid Escape requires Java 17 or newer. See PLAY_GAME.md.
  pause
)
