@echo off
rem Build + run without Maven.  Set JAVAFX_LIB first, e.g.  set JAVAFX_LIB=C:\javafx-sdk-21\lib
if "%JAVAFX_LIB%"=="" (echo Set JAVAFX_LIB to the lib folder of your JavaFX SDK & exit /b 1)
cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build
dir /s /b src\main\java\*.java > build\sources.txt
javac -encoding UTF-8 -cp "%JAVAFX_LIB%\*" -d build @build\sources.txt || exit /b 1
xcopy /s /y /q src\main\resources\* build\ >nul
java -cp "build;%JAVAFX_LIB%\*" pk.edu.cui.wah.studyhub.app.Launcher
