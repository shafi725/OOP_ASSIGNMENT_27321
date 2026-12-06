@echo off
rem Compile and run the Tax Administration Management System (needs a JDK: javac + java).
cd /d "%~dp0"
if not exist bin mkdir bin
dir /s /b src\*.java > sources.txt
javac -d bin @sources.txt
del sources.txt
java -cp bin com.auca.main.Main
