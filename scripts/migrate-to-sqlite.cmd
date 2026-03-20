@echo off
setlocal
set DB_FILE=library.db
if not "%~1"=="" set DB_FILE=%~1
call "%~dp0..\mvnw.cmd" -q -DskipTests org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.library.tools.BookMigrationTool -Dexec.args="books.txt sqlite:%DB_FILE%"
