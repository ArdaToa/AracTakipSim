@echo off
chcp 65001 >nul 2>&1
title Arac Konum Simulasyonu - Durdur
color 0E

echo ============================================================
echo    ARAC KONUM SIMULASYONU - DURDUR
echo ============================================================
echo.

:: Simulator durdur
echo [1/3] Simulator durduruluyor...
taskkill /fi "WINDOWTITLE eq Simulator - Python*" /f /t >nul 2>&1
if %ERRORLEVEL% neq 0 taskkill /f /im python.exe >nul 2>&1
echo       OK

:: Frontend durdur
echo [2/3] Frontend durduruluyor...
taskkill /fi "WINDOWTITLE eq Frontend - Vue.js*" /f /t >nul 2>&1
echo       OK

:: Backend durdur
echo [3/3] Backend durduruluyor...
taskkill /fi "WINDOWTITLE eq Backend - Spring Boot*" /f /t >nul 2>&1
echo       OK

:: Java processlerini oldur (Opsiyonel - eger yukaridaki yetmezse)
:: taskkill /f /im java.exe >nul 2>&1

echo.
echo ============================================================
echo    Tum servisler durduruldu.
echo ============================================================
pause
