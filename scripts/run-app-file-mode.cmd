@echo off
setlocal
set ROOT=%~dp0..
call "%ROOT%\mvnw.cmd" -q -DskipTests org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.library.ui.LibraryUI -Dexec.jvmArgs="-Dlibrary.repo.type=file -Dlibrary.books.file=%ROOT%\books.txt"
