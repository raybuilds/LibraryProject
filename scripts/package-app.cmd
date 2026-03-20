@echo off
setlocal

set ROOT=%~dp0..
set INPUT_DIR=%ROOT%\dist\package-input
set DEST_DIR=%ROOT%\dist

call "%ROOT%\mvnw.cmd" -q -DskipTests clean package
if errorlevel 1 exit /b %errorlevel%

if exist "%INPUT_DIR%" rmdir /s /q "%INPUT_DIR%"
mkdir "%INPUT_DIR%"

set APP_JAR=
for %%F in ("%ROOT%\target\library-project-*.jar") do (
  set APP_JAR=%%~fF
)

if not defined APP_JAR (
  echo Could not find application JAR in target folder.
  exit /b 1
)

copy /Y "%APP_JAR%" "%INPUT_DIR%\" >nul
if errorlevel 1 exit /b %errorlevel%
for %%I in ("%APP_JAR%") do set APP_JAR_NAME=%%~nxI

call "%ROOT%\mvnw.cmd" -q -DskipTests dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory="%INPUT_DIR%"
if errorlevel 1 exit /b %errorlevel%

set JPACKAGE_EXE=jpackage
where jpackage >nul 2>nul
if errorlevel 1 (
  set JPACKAGE_EXE=
  for /d %%D in ("%ProgramFiles%\Java\jdk*") do (
    if exist "%%D\bin\jpackage.exe" set JPACKAGE_EXE=%%D\bin\jpackage.exe
  )
  if not defined JPACKAGE_EXE (
    for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk*") do (
      if exist "%%D\bin\jpackage.exe" set JPACKAGE_EXE=%%D\bin\jpackage.exe
    )
  )
  if not defined JPACKAGE_EXE (
    echo jpackage was not found. Install a full JDK that includes jpackage.
    exit /b 1
  )
  echo Using jpackage at "%JPACKAGE_EXE%"
)

if not exist "%DEST_DIR%" mkdir "%DEST_DIR%"
if exist "%DEST_DIR%\LibraryApp" rmdir /s /q "%DEST_DIR%\LibraryApp"

"%JPACKAGE_EXE%" ^
  --type app-image ^
  --dest "%DEST_DIR%" ^
  --input "%INPUT_DIR%" ^
  --name "LibraryApp" ^
  --main-jar "%APP_JAR_NAME%" ^
  --main-class com.library.ui.LibraryUI ^
  --app-version 1.0.0 ^
  --vendor "Library Project"

if errorlevel 1 exit /b %errorlevel%

echo Packaged app image:
echo   %DEST_DIR%\LibraryApp\LibraryApp.exe
