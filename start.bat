@echo off
chcp 65001 >nul 2>&1
title Araç Konum Simülasyonu - PRODÜKSİYON MODU
color 0A

echo ============================================================
echo    ARAÇ KONUM SİMÜLASYONU - PRODÜKSİYON MODU
echo    (Yerel MySQL Gereklidir)
echo ============================================================
echo.

:: 1. MySQL Kontrolü (3306 portu)
echo [1/4] Yerel MySQL kontrol ediliyor...
echo       3306 portu bekleniyor (MySQL)...
:wait_mysql
timeout /t 2 /nobreak >nul
netstat -an | find "3306" | find "LISTENING" >nul
if %ERRORLEVEL% neq 0 (
    echo       MySQL 3306 portunda bulunamadı!
    echo       Lütfen MySQL'in yerel olarak çalıştığından emin olun.
    echo       2 saniye sonra tekrar deneniyor...
    goto wait_mysql
)
echo       MySQL çalışıyor!
echo.

:: 2. Backend Başlat (Prodüksiyon Modu)
echo [2/4] Spring Boot backend başlatılıyor...
echo       Mod: PRODÜKSİYON (Yerel MySQL'e bağlanıyor)
start "Backend - Spring Boot" cmd /k "cd /d "%~dp0backend" && echo Backend başlatılıyor... && echo. && mvnw.cmd spring-boot:run"
echo       Backend penceresi açıldı.
echo.

:: 3. Backend Sağlık Kontrolü
echo       Backend API bekleniyor...
set count=0
:wait_backend
timeout /t 3 /nobreak >nul
curl.exe -s --connect-timeout 2 http://localhost:8080/api/vehicles >nul 2>&1
if %ERRORLEVEL% neq 0 (
    set /a count+=1
    if %count% geq 15 (
        echo       Backend henüz yanıt vermiyor, devam ediliyor...
        goto start_frontend
    )
    echo       Bekleniyor (%count%/15)...
    goto wait_backend
)
echo       Backend yanıt verdi!

:start_frontend
echo.

:: 4. Frontend ve Simülatör Başlat
echo [3/4] Vue.js frontend başlatılıyor...
start "Frontend - Vue.js" cmd /k "cd /d "%~dp0frontend" && echo Frontend hazırlanıyor... && npm run dev"
echo       Frontend penceresi açıldı.
echo.

echo [4/4] Simülatör başlatılıyor...
timeout /t 2 /nobreak >nul
start "Simülatör - Python" cmd /k "cd /d "%~dp0simulator" && echo Simülatör başlatılıyor... && pip install -r requirements.txt && python simulator.py"
echo       Simülatör penceresi açıldı.

echo.
echo ============================================================
echo    TAMAMLANDI!
echo.
echo    MySQL Modunda çalışıyor. Veriler kalıcıdır.
echo.
echo    Frontend:  http://localhost:5173
echo    Backend:   http://localhost:8080
echo.
echo    Tarayicinizda http://localhost:5173 adresini acin.
echo ============================================================
echo.
echo Tarayici aciliyor...
echo.

:: Tarayiciyi ac (biraz bekleyerek)
timeout /t 4 /nobreak >nul
start http://localhost:5173

echo Tarayici acildi: http://localhost:5173
echo.
echo Bu pencereyi kapatabilirsiniz.
echo Servisleri durdurmak icin: stop.bat
pause
