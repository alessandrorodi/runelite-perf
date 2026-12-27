@echo off
rem Usage: run.cmd [smoke^|region^|full]
setlocal
cd /d "%~dp0"
if not exist tmp mkdir tmp
if not exist results mkdir results
set MODE=%1
if "%MODE%"=="" set MODE=smoke
jre\bin\java.exe -Xms1g -Xmx1g -XX:MaxDirectMemorySize=1g -XX:-UsePerfData -XX:ErrorFile=results\crash.log -Djava.io.tmpdir=tmp -Dorg.lwjgl.librarypath=natives -Dorg.lwjgl.system.SharedLibraryExtractPath=tmp -cp "app/*" net.runelite.client.plugins.gpu.GpuBench %MODE% results
exit /b %ERRORLEVEL%
