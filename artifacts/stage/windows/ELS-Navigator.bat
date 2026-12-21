@echo off
REM Do not change or delete this script.
REM It is used by processes in ELS.
REM It is replaced during updates.

set base=%~dp0

"%base%\rt\bin\java" -jar "%base%\bin\ELS.jar" %*

