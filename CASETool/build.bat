@echo off
REM ─── Build Script for CASE Tool (Windows) ───────────────────────────────────
cd /d "%~dp0"
echo === CASE Tool Build Script ===
echo.

where javac >nul 2>&1
if errorlevel 1 (
    echo ERROR: javac not found.
    echo Please install JDK 17+ and add it to your PATH.
    echo Download: https://adoptium.net/
    pause
    exit /b 1
)

for /f "tokens=2" %%v in ('javac -version 2^>^&1') do set JVER=%%v
echo Java version: %JVER%

mkdir out 2>nul
dir /s /b src\*.java > sources.txt
echo Compiling...
javac -cp lib\gson-2.10.1.jar -d out @sources.txt
if errorlevel 1 (
    echo Compilation FAILED.
    pause
    exit /b 1
)
echo Compilation successful.

mkdir out\META-INF 2>nul
(
echo Manifest-Version: 1.0
echo Main-Class: com.casetool.view.DiagramApp
echo Class-Path: lib/gson-2.10.1.jar
) > out\META-INF\MANIFEST.MF

jar cfm CASETool.jar out\META-INF\MANIFEST.MF -C out .
echo JAR created: CASETool.jar
echo.
echo === Build complete! Run with: run.bat ===
pause
