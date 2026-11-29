@echo off
set "JAVA_HOME=C:\Users\Doxaiz\AppData\Roaming\.tlauncher\legacy\Minecraft\jre\java-runtime-delta\windows-x64\java-runtime-delta"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0"
call "C:\gradle\gradle-9.8.0\bin\gradle.bat" runClient --console=plain
