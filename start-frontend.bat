@echo off
setlocal
rem Serves the static frontend on http://localhost:5500
where python >nul 2>&1 || (echo [ERROR] Python was not found on PATH. Install Python 3 or serve the frontend folder with any static server. & exit /b 1)
cd /d "%~dp0frontend" || exit /b 1
echo Frontend: http://localhost:5500
python -m http.server 5500
