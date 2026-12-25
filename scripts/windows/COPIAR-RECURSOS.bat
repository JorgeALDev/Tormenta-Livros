@echo off
setlocal
for %%I in ("%~dp0..\..") do set "RAIZ=%%~fI"
set "ORIGEM=%RAIZ%\src\desktop\src\desktopMain\composeResources\files\assets"
set "DESTINO=%RAIZ%\src\desktop\src\desktopMain\resources\assets"

echo ================================================
echo   Tormenta Livros - copiar capas e artes
echo ================================================

if not exist "%ORIGEM%\" (
  echo.
  echo A pasta de origem nao foi encontrada:
  echo %ORIGEM%
  echo.
  echo Confira se o ZIP foi extraido na raiz do projeto.
  pause
  exit /b 1
)

if not exist "%DESTINO%\" mkdir "%DESTINO%"
xcopy "%ORIGEM%\*" "%DESTINO%\" /E /I /Y >nul
if errorlevel 1 (
  echo.
  echo O Windows nao conseguiu copiar os recursos.
  pause
  exit /b 1
)

echo.
echo Recursos copiados para:
echo %DESTINO%
echo.
echo Conferencia das tres capas novas:
for %%F in (guia-de-npcs.png libertacao-de-valkaria.png coracao-de-rubi.png) do (
  if exist "%DESTINO%\covers\%%F" (echo [OK] %%F) else (echo [FALTA] %%F)
)
for %%F in (NotoSans-Regular.ttf NotoSans-Medium.ttf NotoSans-Bold.ttf NotoSerifDisplay-Regular.ttf NotoSerifDisplay-SemiBold.ttf NotoSerifDisplay-Bold.ttf OFL-NOTO.txt) do (
  if exist "%DESTINO%\fonts\%%F" (echo [FONTE OK] %%F) else (echo [FONTE FALTA] %%F)
)
echo.
echo O Gradle tambem sincroniza esses recursos automaticamente durante a compilacao.
pause
