@echo off
setlocal
set APP_HOME=%~dp0
for %%i in ("%APP_HOME%") do set APP_HOME=%%~fi
cd /d "%APP_HOME%"
if not defined JAVA_HOME (
  set JAVA_EXE=java.exe
) else (
  set JAVA_EXE=%JAVA_HOME%\bin\java.exe
)
"%JAVA_EXE%" -classpath "%APP_HOME%\gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
set EXIT_CODE=%ERRORLEVEL%
endlocal & exit /b %EXIT_CODE%
