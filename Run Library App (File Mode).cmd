@echo off
setlocal

set ROOT=%~dp0

pushd "%ROOT%"
call "%ROOT%scripts\run-app-file-mode.cmd"
set RESULT=%errorlevel%
popd

exit /b %RESULT%
