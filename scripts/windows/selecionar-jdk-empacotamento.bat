@echo off
rem Localiza um JDK 21 completo com javac.exe e jpackage.exe.
rem Este arquivo e chamado pelos scripts de EXE/MSI e define TORMENTA_JDK_HOME.

set "JDK_PREFERIDO=%TORMENTA_JDK_HOME%"
set "TORMENTA_JDK_HOME="

if defined JDK_PREFERIDO (
  call :VALIDAR "%JDK_PREFERIDO%"
  if not errorlevel 1 exit /b 0
)

if defined JAVA_HOME (
  call :VALIDAR "%JAVA_HOME%"
  if not errorlevel 1 exit /b 0
)

if defined TORMENTA_JDK_HOME exit /b 0

for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%ProgramFiles%\Microsoft\jdk-21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%ProgramFiles%\Java\jdk-21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%ProgramFiles%\Amazon Corretto\jdk21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%ProgramFiles%\Zulu\zulu-21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%ProgramFiles%\BellSoft\LibericaJDK-21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%USERPROFILE%\.jdks\*21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%USERPROFILE%\.gradle\jdks\*21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"
for /d %%D in ("%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-21*") do if not defined TORMENTA_JDK_HOME call :VALIDAR "%%~fD"

if defined TORMENTA_JDK_HOME exit /b 0

echo.
echo [ERRO] Nao encontrei um JDK 21 completo com jpackage.exe.
echo O Android Studio esta usando um JBR que nao inclui essa ferramenta.
echo.
echo Instale o Eclipse Temurin JDK 21 para Windows x64:
echo https://adoptium.net/temurin/releases/?os=windows^&arch=x64^&package=jdk^&version=21
echo.
echo Depois execute novamente este arquivo ou configure o Gradle JVM no Android Studio.
exit /b 1

:VALIDAR
if not exist "%~1\bin\jpackage.exe" exit /b 1
if not exist "%~1\bin\javac.exe" exit /b 1
"%~1\bin\java.exe" -version 2>&1 | findstr /C:"21." >nul
if errorlevel 1 exit /b 1
set "TORMENTA_JDK_HOME=%~1"
exit /b 0
