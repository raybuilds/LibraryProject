@echo off
setlocal

set ROOT=%~dp0..

echo Cleaning generated artifacts...

if exist "%ROOT%\target" rmdir /s /q "%ROOT%\target"
if exist "%ROOT%\dist" rmdir /s /q "%ROOT%\dist"
if exist "%ROOT%\.tools" rmdir /s /q "%ROOT%\.tools"

if exist "%ROOT%\audit.log" del /q "%ROOT%\audit.log"
if exist "%ROOT%\books.sqlite-export.txt" del /q "%ROOT%\books.sqlite-export.txt"

for %%F in ("%ROOT%\books.txt.bak-*") do (
  if exist "%%~fF" del /q "%%~fF"
)

echo Done.
echo Kept: source files, users.txt, books.txt, library.db, scripts, docs.
