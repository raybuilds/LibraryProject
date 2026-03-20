@echo off
setlocal
if "%~1"=="" (
  echo Usage: scripts\tool-password.cmd ^<password^>
  exit /b 1
)
call "%~dp0..\mvnw.cmd" -q -DskipTests compile
if errorlevel 1 exit /b %errorlevel%
java -cp "%~dp0..\target\classes" com.library.tools.UserPasswordTool %*
