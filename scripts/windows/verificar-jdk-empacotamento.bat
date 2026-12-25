@echo off
setlocal
for %%I in ("%~dp0..\..") do set "RAIZ=%%~fI"
cd /d "%RAIZ%"
echo ================================================
echo   Diagnostico do JDK - Tormenta Livros
echo ================================================
call "%~dp0selecionar-jdk-empacotamento.bat"
if errorlevel 1 (
  echo.
  echo Nenhum JDK 21+ completo foi localizado automaticamente.
  pause
  exit /b 1
)
echo.
echo JDK selecionado: %TORMENTA_JDK_HOME%
echo.
"%TORMENTA_JDK_HOME%\bin\java.exe" -version
echo.
echo jpackage:
"%TORMENTA_JDK_HOME%\bin\jpackage.exe" --version
echo.
echo javac:
"%TORMENTA_JDK_HOME%\bin\javac.exe" -version
echo.
echo Diagnostico concluido.
pause
exit /b 0
