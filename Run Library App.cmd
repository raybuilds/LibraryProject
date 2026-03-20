@echo off
setlocal

set ROOT=%~dp0

pushd "%ROOT%"
call "%ROOT%scripts\run-app.cmd"
set RESULT=%errorlevel%
popd

exit /b %RESULT%
