@echo off
setlocal EnableExtensions DisableDelayedExpansion
title Immersive UI
set "PROJECT=%~dp0"
if not exist "%PROJECT%src\main\java\com\immersiveui\ImmersiveUIPlugin.java" set "PROJECT=%USERPROFILE%\Documents\MinimalOS\"
if not exist "%PROJECT%src\main\java\com\immersiveui\ImmersiveUIPlugin.java" goto missing
if not exist "%PROJECT%gradlew.bat" goto missing
cd /d "%PROJECT%" || goto missing
if exist "%CD%\.work\jdk-17.0.21.1+2\bin\javac.exe" set "JAVA_HOME=%CD%\.work\jdk-17.0.21.1+2"
if exist "%CD%\.work\gradle\wrapper" set "GRADLE_USER_HOME=%CD%\.work\gradle"
rem Launch under the current Windows account, even if an offline build worker is running.
if /i "%~1"=="--check" goto check
echo Starting RuneLite with Immersive UI. Enable Immersive UI in the plugin list.
call ".\gradlew.bat" --no-daemon --console plain run
if errorlevel 1 goto failed
exit /b 0

:check
call ".\gradlew.bat" --no-daemon --console plain --offline run --args="--help"
exit /b %errorlevel%

:missing
echo Could not find the Immersive UI project. Extract the source ZIP and run the batch file inside it.
if /i not "%~1"=="--check" pause
exit /b 1

:failed
echo.
echo RuneLite could not start. Check the error above and the setup notes in README.md.
pause
exit /b 1
