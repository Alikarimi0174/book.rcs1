@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist ".env" (
    echo [INFO] .env not found. Running setup_windows.bat first...
    call setup_windows.bat
    if errorlevel 1 exit /b 1
)

if not exist "node_modules" (
    echo [INFO] node_modules not found. Installing dependencies...
    call npm install --omit=dev
    if errorlevel 1 (
        pause
        exit /b 1
    )
)

echo ============================================================================
echo   Starting Helal Ahmar API Server on Windows...
echo   Health Check: http://127.0.0.1:3000/api/health
echo   API Docs:     http://127.0.0.1:3000/api/docs
echo   Press Ctrl+C to stop the server.
echo ============================================================================
echo.

node server.js
if errorlevel 1 (
    echo.
    echo [ERROR] Server exited with an error.
    pause
)
