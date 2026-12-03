@echo off
setlocal enabledelayedexpansion

if not exist bin mkdir bin

echo Compiling UniBudget...
dir /s /B src\*.java > sources.txt
javac -cp "lib\*" -d bin @sources.txt
del sources.txt

if errorlevel 1 (
    echo Compilation failed.
    pause
    exit /b 1
)

echo Launching UniBudget...
java -cp "bin;lib\*" com.unibudget.Main
