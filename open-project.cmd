@echo off
setlocal

set ROOT=%~dp0
set MODE=%~1
set OPENED=0

set CODE_EXE=
for %%I in (code.cmd) do set CODE_EXE=%%~$PATH:I
if not defined CODE_EXE if exist "%LocalAppData%\Programs\Microsoft VS Code\Code.exe" set CODE_EXE=%LocalAppData%\Programs\Microsoft VS Code\Code.exe
if not defined CODE_EXE if exist "%ProgramFiles%\Microsoft VS Code\Code.exe" set CODE_EXE=%ProgramFiles%\Microsoft VS Code\Code.exe
if not defined CODE_EXE if exist "%ProgramFiles(x86)%\Microsoft VS Code\Code.exe" set CODE_EXE=%ProgramFiles(x86)%\Microsoft VS Code\Code.exe

if defined CODE_EXE (
  start "" "%CODE_EXE%" "%ROOT%"
  set OPENED=1
) else (
  echo VS Code executable was not found.
  echo Open this folder manually: %ROOT%
)

if /I "%MODE%"=="run" (
  pushd "%ROOT%"
  call "%ROOT%scripts\run-app.cmd"
  set RESULT=%errorlevel%
  popd
  exit /b %RESULT%
)

if /I "%OPENED%"=="1" (
  echo Opened project in VS Code.
)
