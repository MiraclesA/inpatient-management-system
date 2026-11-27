@echo off
cd /d "%~dp0"
where node >nul 2>&1
if errorlevel 1 (
  echo Node.js 20 or later is required.
  pause
  exit /b 1
)
echo Starting the backend and frontend. Keep this window open.
start "" powershell -NoProfile -WindowStyle Hidden -Command "Start-Sleep -Seconds 12; Start-Process 'http://127.0.0.1:5173'"
node scripts/dev.mjs
pause
