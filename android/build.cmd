@echo off
setlocal
cd /d "%~dp0"
if exist ".tools\jdk\bin\java.exe" set "JAVA_HOME=%CD%\.tools\jdk"
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
if not defined JAVA_HOME (
    echo Set JAVA_HOME to JDK 21 or open the project in Android Studio.
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
if exist ".tools\sdk\platforms" set "ANDROID_HOME=%CD%\.tools\sdk"
set "GRADLE_USER_HOME=%CD%\.gradle-home"
set "BUILD_TASKS=%*"
if "%BUILD_TASKS%"=="" set "BUILD_TASKS=testDebugUnitTest lintDebug assembleDebug"
if exist ".tools\gradle-8.13\bin\gradle.bat" (
    call ".tools\gradle-8.13\bin\gradle.bat" %BUILD_TASKS% --console=plain
) else (
    call gradlew.bat %BUILD_TASKS% --console=plain
)
exit /b %ERRORLEVEL%
