@echo off
setlocal EnableExtensions DisableDelayedExpansion
REM Maven package / test wrapper (library — no process). Linux / macOS / Git Bash: use build.sh
REM
REM   build.bat init | test | all

set "MODULE_DIR=%~dp0"
if "%MODULE_DIR:~-1%"=="\" set "MODULE_DIR=%MODULE_DIR:~0,-1%"
set "MODULE=biosdk-client"

set "CMD=%~1"
if "%CMD%"=="" goto :usage
if /I "%CMD%"=="-h" goto :help
if /I "%CMD%"=="--help" goto :help
if /I "%CMD%"=="help" goto :help
if /I "%CMD%"=="init" goto :init
if /I "%CMD%"=="test" goto :test
if /I "%CMD%"=="all" goto :all

echo error: unknown command '%CMD%'
goto :usage

:help
call :usage
exit /b 0

:usage
echo biosdk-client Maven wrapper ^(library — unit tests on MockWebServer :9098^)
echo.
echo   build.bat init     package this module ^(skip tests^)
echo   build.bat test     Maven unit tests
echo   build.bat all      init + test
exit /b 1

:check_prereqs
where java >nul 2>&1
if errorlevel 1 (
  echo error: java is required on PATH
  exit /b 1
)
where mvn >nul 2>&1
if errorlevel 1 (
  echo error: mvn is required on PATH
  exit /b 1
)
exit /b 0

:init
call :check_prereqs
if errorlevel 1 exit /b 1
echo ==^> packaging %MODULE% ^(skip tests^)
pushd "%MODULE_DIR%"
call mvn clean package -DskipTests "-Dgpg.skip=true" "-Dmaven.javadoc.skip=true"
set "RC=%ERRORLEVEL%"
popd
if not "%RC%"=="0" exit /b %RC%
echo init complete
exit /b 0

:test
call :check_prereqs
if errorlevel 1 exit /b 1
echo ==^> maven unit tests ^(MockWebServer :9098^)
pushd "%MODULE_DIR%"
cmd /S /C "set mosip_biosdk_service=& set MOSIP_BIOSDK_SERVICE=& mvn test -Dgpg.skip=true -Dmaven.javadoc.skip=true"
set "RC=%ERRORLEVEL%"
popd
exit /b %RC%

:all
echo ==^> all: init + test
call :init
if errorlevel 1 exit /b 1
call :test
exit /b %ERRORLEVEL%
