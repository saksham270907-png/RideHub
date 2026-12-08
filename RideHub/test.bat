@echo off
setlocal
cd /d "%~dp0"

if not exist "src\main\java\com\ridehub\RideHubApp.java" (
    echo ERROR: Please place this file inside the inner RideHub project folder.
    pause
    exit /b 1
)

if not exist out mkdir out

echo.
echo ========================================
echo          RIDEHUB - TESTS
echo ========================================
echo.

javac -encoding UTF-8 -d out src\main\java\com\ridehub\*.java src\test\java\com\ridehub\RideHubServiceTest.java

if errorlevel 1 (
    echo.
    echo TEST COMPILATION FAILED.
    pause
    exit /b 1
)

java -cp out com.ridehub.RideHubServiceTest
echo.
pause
