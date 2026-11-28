@echo off
setlocal
cd /d "%~dp0"
call "%~dp0gradlew.bat" runClient
set "launchExitCode=%ERRORLEVEL%"
if not "%launchExitCode%"=="0" (
    echo.
    echo Client launch failed. The error details are shown above.
    pause
)
exit /b %launchExitCode%
