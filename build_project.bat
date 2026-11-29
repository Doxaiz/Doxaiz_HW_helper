@echo off
set "JAVA_HOME=C:\Users\Doxaiz\AppData\Roaming\.tlauncher\legacy\Minecraft\jre\java-runtime-delta\windows-x64\java-runtime-delta"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "MODS_DIR=C:\Users\Doxaiz\AppData\Roaming\.tlauncher\legacy\Minecraft\game\mods"
cd /d "%~dp0"
call "C:\gradle\gradle-9.8.0\bin\gradle.bat" clean build --console=plain
if %ERRORLEVEL% equ 0 (
    echo [BUILD SUCCESS] Deploying jar to mods folder...
    copy /y "build\libs\doxaiz_hw_helper-1.21.11-1.0.0.jar" "%MODS_DIR%\doxaiz_hw_helper-1.21.11-1.0.0.jar"
    echo [DEPLOYED] Copied to %MODS_DIR%\doxaiz_hw_helper-1.21.11-1.0.0.jar
) else (
    echo [BUILD FAILED] Compilation errors occurred.
)
