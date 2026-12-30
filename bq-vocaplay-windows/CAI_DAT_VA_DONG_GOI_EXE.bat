@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ============================================================
echo   CAI DAT ELECTRON VA DONG GOI FILE CAI DAT .EXE (NSIS)
echo ============================================================
where node >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [LOI] May chua cai dat Node.js. Vui long tai tai https://nodejs.org/
    pause
    exit /b 1
)
call npm.cmd install
if %ERRORLEVEL% NEQ 0 (
    echo [LOI] npm install that bai!
    pause
    exit /b 1
)
call npm.cmd run dist
if %ERRORLEVEL% EQU 0 (
    echo [HOAN TAT] File cai dat .exe nam trong thu muc dist\
)
pause
