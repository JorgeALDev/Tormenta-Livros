@echo off
setlocal
for %%I in ("%~dp0..\..") do set "RAIZ=%%~fI"
cd /d "%RAIZ%"

echo ================================================
echo   Tormenta Livros - pacote completo
echo ================================================

echo.
echo Esta e a unica rotina de pacote: gera o EXE do Windows e o APK Android.
echo Os dois arquivos ficam juntos em dist\.
echo.

call "%~dp0selecionar-jdk-empacotamento.bat"
if errorlevel 1 (
  echo.
  echo Nao foi encontrado um JDK 21 completo com jpackage.exe.
  pause
  exit /b 1
)

set "JAVA_HOME=%TORMENTA_JDK_HOME%"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo JDK selecionado: %JAVA_HOME%
"%JAVA_HOME%\bin\jpackage.exe" --version
if errorlevel 1 (
  echo [ERRO] Nao foi possivel executar jpackage.exe.
  pause
  exit /b 1
)

call "%RAIZ%\gradlew.bat" --stop "-Dorg.gradle.java.home=%TORMENTA_JDK_HOME%"
call "%RAIZ%\gradlew.bat" "-Dorg.gradle.java.home=%TORMENTA_JDK_HOME%" :packageAll
set "EXIT_CODE=%ERRORLEVEL%"

if not "%EXIT_CODE%"=="0" (
  echo.
  echo [ERRO] Nao foi possivel gerar o pacote completo.
  echo Consulte as mensagens do Gradle acima.
  pause
  exit /b %EXIT_CODE%
)

echo.
echo ================================================
echo Arquivos gerados em: %RAIZ%\dist
echo ================================================
dir "%RAIZ%\dist"
start "" explorer.exe "%RAIZ%\dist"
exit /b 0
