@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ========================================================
echo   BIEN DICH NHANH FILE EXE (C# .NET CO SAN CUA WINDOWS)
echo ========================================================
set CSC=%SystemRoot%\Microsoft.NET\Framework64\v4.0.30319\csc.exe
if not exist "%CSC%" set CSC=%SystemRoot%\Microsoft.NET\Framework\v4.0.30319\csc.exe
if not exist "%CSC%" (
    echo Khong tim thay trinh bien dich csc.exe cua Windows!
    pause
    exit /b 1
)
"%CSC%" /target:winexe /win32icon:build\icon.ico /out:BQ_VocaPlay_Launcher.exe /reference:System.Windows.Forms.dll Launcher.cs
if %ERRORLEVEL% EQU 0 (
    echo [THANH CONG] Da tao file BQ_VocaPlay_Launcher.exe tai thu muc hien tai!
) else (
    echo [LOI] Bien dich that bai!
)
pause
