@echo off
setlocal
rem Starts the TopicWise backend. Run from anywhere; paths are resolved relative to this script.
where java >nul 2>&1 || (echo [ERROR] Java was not found on PATH. Install JDK 17 and reopen this window. & exit /b 1)
where mvn >nul 2>&1 || (echo [ERROR] Maven was not found on PATH. Install Maven 3.9+ and reopen this window. & exit /b 1)
if not exist "%~dp0backend\config\secrets.properties" (
  echo [WARN] backend\config\secrets.properties not found. Without GEMINI_API_KEY the app serves offline questions only.
  echo        Copy backend\config\secrets.example.properties to backend\config\secrets.properties and add your key.
)
cd /d "%~dp0backend" || exit /b 1
mvn spring-boot:run
