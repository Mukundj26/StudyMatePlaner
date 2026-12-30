@echo off
cd /d "%~dp0"
java -jar StudyMate.jar
if errorlevel 1 (
  echo Check that Java 17 or newer is installed and on your PATH.
  pause
)
