@echo off
chcp 65001 >nul 2>&1
title Araç Konum Simülasyonu - TEST MODU
color 0B

echo ============================================================
echo    ARAÇ KONUM SİMÜLASYONU - TEST MODU
echo    (MySQL GEREKMEZ - Hızlı test için)
echo ============================================================
echo.
echo    H2 bellek içi veritabanı kullanılacak (veri geçici)
echo    Gömülü MQTT broker kullanılacak
echo.

:: 1. Backend Başlat (test profili ile, yeni pencerede)
echo [1/3] Spring Boot backend başlatılıyor (test profili)...
start "Backend - Spring Boot (TEST)" cmd /k "cd /d "%~dp0backend" && echo Backend başlatılıyor... && echo. && mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=test"
echo       Backend başlatıldı (ayrı pencere)
echo.

:: 2. Backend'in ayağa kalkması için bekle
echo       Backend'in hazır olması bekleniyor...
:wait_backend
timeout /t 3 /nobreak >nul
curl.exe -s http://localhost:8080/api/vehicles >nul 2>&1
if %ERRORLEVEL% neq 0 (
    echo       Bekleniyor...
    goto wait_backend
)
echo       Backend OK
echo.

:: 3. Frontend Başlat (yeni pencerede)
echo [2/3] Vue.js frontend başlatılıyor...
start "Frontend - Vue.js" cmd /k "cd /d "%~dp0frontend" && echo Frontend hazırlanıyor... && npm run dev"
echo       Frontend başlatıldı (ayrı pencere)
echo.

:: 4. Simülatör Başlat (yeni pencerede)
echo [3/3] Simülatör başlatılıyor...
timeout /t 3 /nobreak >nul
start "Simülatör - Python" cmd /k "cd /d "%~dp0simulator" && echo Simülatör başlatılıyor... && pip install -r requirements.txt && python simulator.py"
echo       Simülatör başlatıldı (ayrı pencere)
echo.

echo ============================================================
echo    TAMAMLANDI! Tüm servisler başlatıldı (TEST MODU)
echo.
echo    Frontend:     http://localhost:5173
echo    Backend:      http://localhost:8080
echo    H2 Console:   http://localhost:8080/h2-console
echo    MQTT Broker:  Gömülü (port 1883)
echo.
echo    Tarayıcınızda http://localhost:5173 adresini açın.
echo ============================================================
echo.
echo Bu pencereyi kapatabilirsiniz.
echo Servisleri durdurmak için: stop.bat
pause
