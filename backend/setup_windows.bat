@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul

echo ============================================================================
echo   Helal Ahmar First-Aid Backend - Windows Setup (mt-dev.ir)
echo ============================================================================
echo.

cd /d "%~dp0"

where node >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Node.js is not installed on Windows.
    echo Please download and install Node.js 22 LTS from https://nodejs.org/
    pause
    exit /b 1
)

for /f "tokens=1 delims=v." %%a in ('node -v') do set NODE_MAJOR=%%a
echo [INFO] Detected Node.js version:
node -v

if %NODE_MAJOR% LSS 22 (
    echo [WARNING] Node.js 22+ is recommended because server.js uses built-in node:sqlite.
)

if not exist "data" mkdir "data"
if not exist "storage\resources" mkdir "storage\resources"

if not exist ".env" (
    echo [INFO] Creating .env for Windows with secure random JWT secrets...
    for /f "delims=" %%s in ('node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"') do set JWT_KEY=%%s
    for /f "delims=" %%f in ('node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"') do set FILE_KEY=%%f

    (
        echo NODE_ENV=production
        echo PORT=3000
        echo HOST=0.0.0.0
        echo JWT_SECRET=!JWT_KEY!
        echo FILE_SIGN_SECRET=!FILE_KEY!
        echo DB_PATH=./data/Helal_Ahmar.sqlite
        echo STORAGE_DIR=./storage/resources
        echo WEB_APP_DIR=../web-app
    ) > .env
    echo [OK] .env generated successfully.
) else (
    echo [INFO] Existing .env found; keeping current settings.
)

echo.
echo [INFO] Installing npm dependencies...
call npm install --omit=dev
if errorlevel 1 (
    echo [ERROR] npm install failed. Check internet connection or npm registry.
    pause
    exit /b 1
)

echo.
echo [INFO] Running quick syntax and API self-test...
call npm test
if errorlevel 1 (
    echo [WARNING] Some tests failed. Review the output above.
) else (
    echo [OK] All API tests passed!
)

echo.
echo ============================================================================
echo   Setup Complete! Run start_windows.bat to start the API server.
echo   Note: A cPanel host without "Setup Node.js App" cannot run server.js;
echo         for cPanel shared hosting without Node.js, upload php-api/ instead.
echo ============================================================================
pause
