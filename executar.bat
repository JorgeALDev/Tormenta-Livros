@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat :desktop:run
set EXIT_CODE=%ERRORLEVEL%
if not "%EXIT_CODE%"=="0" (
  echo.
  echo O aplicativo nao iniciou. Leia a mensagem de erro acima e o README.md.
  pause
)
exit /b %EXIT_CODE%
