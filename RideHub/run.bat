@echo off
setlocal
cd /d "%~dp0"

if not exist "src\main\java\com\ridehub\RideHubApp.java" (
    echo ERROR: Please place this file inside the inner RideHub project folder.
    pause
    exit /b 1
)

if not exist "lib\mysql-connector-j-26.10.0.jar" (
    echo ERROR: MySQL Connector JAR not found inside lib folder.
    pause
    exit /b 1
)

if not exist out mkdir out

echo.
echo ========================================
echo          RIDEHUB - BUILDING
echo ========================================
echo.

javac -encoding UTF-8 -cp "lib\mysql-connector-j-26.10.0.jar" -d out src\main\java\com\ridehub\*.java

if errorlevel 1 (
    echo.
    echo BUILD FAILED. Check the errors above.
    pause
    exit /b 1
)

echo.
echo BUILD SUCCESSFUL. STARTING RIDEHUB...
echo.

java -cp "out;lib\mysql-connector-j-26.10.0.jar" com.ridehub.RideHubApp

echo.
echo RideHub has closed.
pause