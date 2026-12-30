@echo off
chcp 65001 >nul
cd /d "%~dp0"
set INDEX=%~dp0src\index.html
set PROFILE=%LOCALAPPDATA%\BQVocaPlayAppMode

set EDGE=%ProgramFiles(x86)%\Microsoft\Edge\Application\msedge.exe
if not exist "%EDGE%" set EDGE=%ProgramFiles%\Microsoft\Edge\Application\msedge.exe
set CHROME=%ProgramFiles%\Google\Chrome\Application\chrome.exe
if not exist "%CHROME%" set CHROME=%ProgramFiles(x86)%\Google\Chrome\Application\chrome.exe

if exist "%EDGE%" (
    start "" "%EDGE%" --app="file:///%INDEX:\=/%" --window-size=1280,820 --user-data-dir="%PROFILE%"
    exit /b 0
)
if exist "%CHROME%" (
    start "" "%CHROME%" --app="file:///%INDEX:\=/%" --window-size=1280,820 --user-data-dir="%PROFILE%"
    exit /b 0
)
start "" "%INDEX%"
