# Araç Takip ve Konum Simülasyon Sistemi

Bu proje, harita üzerinde hareket eden araçları gerçek zamanlı olarak takip etmeyi sağlayan, mikroservis mimarisine benzer bir yapıda geliştirilmiş kapsamlı bir yazılım çözümüdür. Sistem; Java Spring Boot backend, Vue.js frontend ve Python tabanlı bir simülatör servisinden oluşmaktadır.

## Proje Hakkında

Bu sistem, şehir içi taşımacılık, lojistik veya filo yönetim sistemlerinin bir prototipi olarak tasarlanmıştır. Kullanıcılar araçları harita üzerinde canlı olarak izleyebilir, yeni araçlar ekleyip silebilir ve araçlara rota atayabilirler. Sistem, MQTT protokolü üzerinden haberleşerek yüksek performanslı veri akışı sağlar.

### Temel Özellikler

- **Gerçek Zamanlı Takip:** Araçların konumu, hızı ve yönü harita üzerinde anlık olarak güncellenir.
- **Canlı Harita:** Leaflet kütüphanesi kullanılarak araçların hareketi interaktif bir harita üzerinde görselleştirilir.
- **Araç Yönetimi:** Kullanıcılar sisteme yeni araç (Otobüs, Taksi, Minibüs vb.) ekleyebilir veya mevcut araçları silebilir.
- **Rota Simülasyonu:** Araçlara belirli rotalar atanabilir ve araçlar bu rotaları fiziksel kurallara (hız, mesafe) uygun şekilde takip eder.
- **Otomatik Rota Oluşturma:** Eğer bir araca özel rota atanmazsa, sistem otomatik olarak rastgele bir rota oluşturur.
- **Rota Düzenleyici:** Kullanıcılar harita üzerine tıklayarak yeni rotalar çizebilir ve kaydedebilir.

## Teknolojiler

Proje üç ana bileşenden oluşmaktadır:

### 1. Backend (Java & Spring Boot)
- **Dil:** Java 17
- **Framework:** Spring Boot 3.2.2
- **Veritabanı:** MySQL (Prod), H2 (Test)
- **API:** RESTful API
- **Haberleşme:** WebSocket (Frontend ile), MQTT (Simülatör ile)
- **Kütüphaneler:** Spring Data JPA, Lombok, Spring Integration MQTT

### 2. Frontend (Vue.js)
- **Framework:** Vue.js 3
- **Build Tool:** Vite
- **Harita:** Leaflet & OpenStreetMap
- **Durum Yönetimi:** Pinia
- **HTTP İstemcisi:** Axios
- **WebSocket:** SockJS & STOMP

### 3. Simülatör (Python)
- **Dil:** Python 3
- **Görevi:** Araçların GPS verilerini simüle eder ve backend'e gönderir.
- **Kütüphaneler:** paho-mqtt

## Kurulum ve Çalıştırma

Projeyi çalıştırmak için sisteminizde Java (JDK 17+), Node.js, Python ve Docker'ın yüklü olması gerekmektedir.

### Hızlı Başlangıç (Windows)

Proje içerisinde tüm servisleri sırasıyla başlatan hazır bir başlatıcı script bulunmaktadır.

1. `start.bat` dosyasını çift tıklayarak çalıştırın.
2. Script sırasıyla şu işlemleri yapacaktır:
   - Yerel MySQL servisinin çalışıp çalışmadığını kontrol eder.
   - Backend servisini başlatır (Port 8080).
   - Frontend servisini başlatır (Port 5173).
   - Python simülatörünü başlatır ve gerekli kütüphaneleri yükler.
3. Tarayıcınız otomatik olarak `http://localhost:5173` adresine açılacaktır.

Durdurmak için `stop.bat` dosyasını çalıştırmanız yeterlidir.

### Manuel Kurulum

Eğer servisleri tek tek başlatmak isterseniz:

**1. Veritabanı (Docker)**
```bash
docker-compose up -d
```

**2. Backend**
```bash
cd backend
./mvnw spring-boot:run
```

**3. Frontend**
```bash
cd frontend
npm install
npm run dev
```

**4. Simülatör**
```bash
cd simulator
pip install -r requirements.txt
python simulator.py
```

## Mimari Yapı

Sistem olay tabanlı (event-driven) bir yapıya sahiptir:

1. **Simülatör:** Her araç için bir sanal sürücü oluşturur ve fiziksel hareket hesaplamaları yapar. Oluşan konum verilerini MQTT broker'ına (Port 1883) gönderir.
2. **Backend:** MQTT broker'ını dinler, gelen verileri işler, veritabanına kaydeder ve WebSocket üzerinden Frontend'e iletir.
3. **Frontend:** WebSocket üzerinden gelen canlı verileri alır ve harita üzerindeki araç ikonlarını hareket ettirir.

## Lisans

Bu proje MIT lisansı altında açık kaynak olarak sunulmuştur.
