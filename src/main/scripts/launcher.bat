@echo off
set SCRIPT_DIR=%~dp0
"%SCRIPT_DIR%cross-platform-app-%os.detected.classifier%.exe" %*