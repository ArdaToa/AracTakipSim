@echo off
call start.bat
if %ERRORLEVEL% neq 0 (
    echo.
    echo HATA OLDU! Kod: %ERRORLEVEL%
)
