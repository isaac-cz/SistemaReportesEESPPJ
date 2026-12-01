@echo off
setlocal
cd /d "%~dp0"
set "JAVA_EJECUTABLE=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EJECUTABLE=%JAVA_HOME%\bin\java.exe"
if exist "%ProgramFiles%\Java\jdk-20\bin\java.exe" set "JAVA_EJECUTABLE=%ProgramFiles%\Java\jdk-20\bin\java.exe"
if exist "%ProgramFiles%\Java\jdk-21\bin\java.exe" set "JAVA_EJECUTABLE=%ProgramFiles%\Java\jdk-21\bin\java.exe"
"%JAVA_EJECUTABLE%" -jar "%~dp0SistemaReportesApp-Integrado.jar"
if errorlevel 1 (
    echo.
    echo No se pudo iniciar el sistema. Se requiere Java 20 o superior.
    echo Revise el mensaje anterior y conserve la base sistema_reportes.db.
    pause
)
endlocal
