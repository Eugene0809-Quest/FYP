@echo off
setlocal
rem ==== SmartShift launcher (no password and no fixed path inside this file) ====
rem First start (or after the code changed): builds the program once, which needs internet.
rem Every later start skips Maven and opens the program directly, which is much faster.
cd /d "%~dp0"
title SmartShift launcher
echo.
echo ===== SmartShift launcher =====

if not exist pom.xml (
  echo [ERROR] pom.xml not found, so this start.bat is not inside the SmartShift folder.
  echo         Do NOT copy start.bat to another place. Open it from inside the SmartShift folder.
  echo         For a desktop icon: right-click start.bat, choose Send to, then Desktop ^(create shortcut^).
  pause
  exit /b 1
)

set "NEEDBUILD=0"
if not exist "target\classes\com\questiu\scheduler\ui\MainApp.class" set "NEEDBUILD=1"
if not exist "target\lib" set "NEEDBUILD=1"
if not exist "target\build.stamp" set "NEEDBUILD=1"
if "%NEEDBUILD%"=="0" (
  powershell -NoProfile -NonInteractive -Command "$s=(Get-Item 'target\build.stamp').LastWriteTime; $n=(Get-ChildItem 'src\main','pom.xml' -Recurse -File | Measure-Object LastWriteTime -Maximum).Maximum; if ($n -gt $s) { exit 1 } else { exit 0 }"
  if errorlevel 1 set "NEEDBUILD=1"
)

if "%NEEDBUILD%"=="1" (
  echo.
  echo Preparing SmartShift. This happens on the first start, or when the code changed.
  echo It needs internet and can take a few minutes. Please wait...
  echo.
  where java >nul 2>nul
  if errorlevel 1 (
    echo [ERROR] Java was not found. Install JDK 21 or newer, then open a NEW window and run this again.
    pause
    exit /b 1
  )
  where mvn >nul 2>nul
  if errorlevel 1 (
    echo [ERROR] Maven was not found. Install Apache Maven 3.9 or newer, then open a NEW window.
    pause
    exit /b 1
  )
  set "JMAJOR="
  for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    if not defined JMAJOR for /f "delims=." %%m in ("%%~v") do set "JMAJOR=%%m"
  )
  if defined JMAJOR (
    if %JMAJOR% LSS 21 (
      echo [WARNING] Java %JMAJOR% was found. SmartShift needs Java 21 or newer.
      echo.
    )
  )
  call mvn -q compile dependency:copy-dependencies "-DoutputDirectory=target\lib"
  if errorlevel 1 (
    echo.
    echo [ERROR] The build failed. Read the messages above. It needs internet on the first start.
    pause
    exit /b 1
  )
  echo built> "target\build.stamp"
)

if "%SMARTSHIFT_DB_PASSWORD%"=="" (
  echo [NOTE] SMARTSHIFT_DB_PASSWORD is not set, so the app will try an EMPTY MySQL root password.
  echo        If your MySQL root has a password, see docs\INSTALL.md step 3.
)
if defined SMARTSHIFT_DB_NAME (
  echo [NOTE] Using database: %SMARTSHIFT_DB_NAME%
) else (
  echo Using database: smartshift ^(default^)
)
echo Starting SmartShift...
java -cp "target\classes;target\lib\*" com.questiu.scheduler.ui.Launcher
if errorlevel 1 (
  echo.
  echo [ERROR] SmartShift stopped with an error. Read the messages above.
  pause
  exit /b 1
)
endlocal
