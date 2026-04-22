@echo off
REM ─── Run Script for CASE Tool (Windows) ─────────────────────────────────────
cd /d "%~dp0"

if not exist CASETool.jar (
    echo CASETool.jar not found. Building first...
    call build.bat
)

echo Starting CASE Tool...
java -jar CASETool.jar
