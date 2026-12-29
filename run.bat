@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\main\java\com\graphium\*.java || (pause & exit /b 1)
java -cp out com.graphium.App
