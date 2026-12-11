@echo off
setlocal
rem ==== SmartShift database setup: builds the database and loads the demo company ====
cd /d "%~dp0"
title SmartShift database setup
echo.
echo ===== SmartShift database setup =====
echo.

if not exist "sql\smartshift_schema.sql" (
  echo [ERROR] sql\smartshift_schema.sql was not found. Run this file from inside the SmartShift folder.
  pause
  exit /b 1
)
if not exist "sql\demo_data.sql" (
  echo [ERROR] sql\demo_data.sql was not found. Run this file from inside the SmartShift folder.
  pause
  exit /b 1
)

where mysql >nul 2>nul
if errorlevel 1 (
  echo [ERROR] The MySQL command-line program was not found.
  echo         Add the MySQL bin folder to PATH, for example
  echo         C:\Program Files\MySQL\MySQL Server 8.0\bin
  echo         then open a NEW window and run this file again.
  pause
  exit /b 1
)

echo This builds the database named smartshift and loads the demo company EugeneFood.
echo It is meant for a FRESH MySQL server. It never deletes anything: if the database
echo already exists, MySQL stops with an error and your data stays as it is.
echo.
echo You will be asked for your MySQL root password. Press Enter if it is blank.
echo.

copy /b "sql\smartshift_schema.sql" + "sql\demo_data.sql" "%TEMP%\smartshift_setup.sql" >nul
mysql -u root -p < "%TEMP%\smartshift_setup.sql"
set "RESULT=%ERRORLEVEL%"
del "%TEMP%\smartshift_setup.sql" >nul 2>nul

echo.
if not "%RESULT%"=="0" (
  echo [ERROR] Setup stopped with an error. Read the message above.
  echo         If it says a table already exists, the database was set up before and nothing was deleted.
  pause
  exit /b 1
)
echo Done. The smartshift database is ready. Now double-click start.bat.
echo Demo login: admin / admin123
pause
endlocal
