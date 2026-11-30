@REM ----------------------------------------------------------------------------
@REM Maven Wrapper Batch File for SyncWave Chat
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "DIR=%~dp0"

if exist "C:\Users\ELCOT\Tools\apache-maven-3.9.11\bin\mvn.cmd" (
    "C:\Users\ELCOT\Tools\apache-maven-3.9.11\bin\mvn.cmd" %*
    goto :end
)

where mvn >nul 2>&1
if %ERRORLEVEL% equ 0 (
    mvn %*
    goto :end
)

echo [ERROR] Maven not found. Please install Maven or run within VS Code.
exit /b 1

:end
exit /b %ERRORLEVEL%
