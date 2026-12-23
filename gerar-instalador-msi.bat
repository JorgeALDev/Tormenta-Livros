@echo off
setlocal
cd /d "%~dp0"

echo ================================================
echo   Tormenta Livros - instalador MSI
echo ================================================

call "%~dp0selecionar-jdk-empacotamento.bat"
if errorlevel 1 (
  echo.
  echo Instale um JDK 21 completo e tente novamente.
  pause
  exit /b 1
)

set "JAVA_HOME=%TORMENTA_JDK_HOME%"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo JDK selecionado: %JAVA_HOME%
echo Verificando jpackage...
"%JAVA_HOME%\bin\jpackage.exe" --version
if errorlevel 1 (
  echo [ERRO] Nao foi possivel executar jpackage.exe.
  pause
  exit /b 1
)

rem O -Dorg.gradle.java.home tem prioridade sobre gradle.properties do usuario.
rem Assim, uma configuracao antiga apontando para o JBR nao sobrescreve o JDK completo.
call gradlew.bat --stop "-Dorg.gradle.java.home=%TORMENTA_JDK_HOME%"
call gradlew.bat "-Dorg.gradle.java.home=%TORMENTA_JDK_HOME%" :desktop:packageMsi
set "EXIT_CODE=%ERRORLEVEL%"
if not "%EXIT_CODE%"=="0" (
  echo.
  echo Falha ao gerar o instalador MSI. Consulte a mensagem do Gradle.
  pause
) else (
  echo.
  echo Instalador MSI gerado em:
  echo desktop\build\compose\binaries\main\msi
)
exit /b %EXIT_CODE%
