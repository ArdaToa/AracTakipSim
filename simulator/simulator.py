"""
Arac Konum Simulatoru
=====================
Istanbul bolgesinde hareket eden araclari simule eder.
MQTT uzerinden konum verisi publish eder.
Dinamik arac ekleme/silme destegi (MQTT control topic).
Rota takibi destegi - Backend API'den rota bilgilerini alir.

Kullanim:
    pip install paho-mqtt requests
    python simulator.py
"""

import json
import time
import random
import math
import threading
import paho.mqtt.client as mqtt
import paho.mqtt
import urllib.request
from datetime import datetime, timezone

# MQTT Ayarlari
MQTT_BROKER = "localhost"
MQTT_PORT = 1883
MQTT_TOPIC_PREFIX = "vehicle/location"
MQTT_CONTROL_TOPIC = "vehicle/control/#"

# Backend API
BACKEND_API = "http://localhost:8080/api"

# Simulasyon Ayarlari
UPDATE_INTERVAL = 2
SPEED_VARIATION = 0.3


class VehicleSimulator:
    def __init__(self, vehicle_id, route_config):
        self.vehicle_id = vehicle_id
        self.waypoints = route_config["waypoints"]
        self.speed_range = route_config.get("speed_range", (20, 50))
        self.name = route_config.get("name", f"Arac #{vehicle_id}")
        self.current_waypoint_index = 0
        self.progress = 0.0
        self.direction = 1
        self.current_speed = random.uniform(*self.speed_range)

    def update(self):
        # Get current segment
        idx = self.current_waypoint_index
        next_idx = idx + 1

        # Loop back to start if at end
        if next_idx >= len(self.waypoints):
            next_idx = 0

        p1 = self.waypoints[idx]
        p2 = self.waypoints[next_idx]

        # Calculate distance-based progress increment
        # Distance between waypoints in km (approximate)
        lat_diff = (p2[0] - p1[0]) * 111.0  # 1 deg lat ~ 111 km
        lon_diff = (p2[1] - p1[1]) * 85.0   # 1 deg lon ~ 85 km at Istanbul lat
        segment_distance = math.sqrt(lat_diff**2 + lon_diff**2)  # km
        
        # Speed in km/s (convert from km/h)
        speed_km_s = self.current_speed / 3600.0
        
        # Progress increment for this update (2 second interval)
        if segment_distance > 0:
            progress_increment = (speed_km_s * UPDATE_INTERVAL) / segment_distance
        else:
            progress_increment = 0.1

        self.progress += progress_increment

        if self.progress >= 1.0:
            # Reached next waypoint, move to next segment
            self.progress = 0.0
            self.current_waypoint_index = next_idx

        # Interpolate position
        t = min(self.progress, 1.0)
        lat = p1[0] + (p2[0] - p1[0]) * t
        lon = p1[1] + (p2[1] - p1[1]) * t

        # Vary speed slightly
        speed_change = random.uniform(-SPEED_VARIATION, SPEED_VARIATION) * self.current_speed
        self.current_speed = max(self.speed_range[0], min(self.speed_range[1], self.current_speed + speed_change))

        # Calculate heading based on segment direction
        dlat = p2[0] - p1[0]
        dlon = p2[1] - p1[1]
        heading = (math.degrees(math.atan2(dlon, dlat)) + 360) % 360

        # Add tiny random noise to position (GPS simulation)
        lat += random.uniform(-0.0001, 0.0001)
        lon += random.uniform(-0.0001, 0.0001)

        return {
            "vehicleId": self.vehicle_id,
            "latitude": round(lat, 6),
            "longitude": round(lon, 6),
            "speed": round(self.current_speed, 1),
            "heading": round(heading, 1),
            "timestamp": datetime.now(timezone.utc).isoformat()
        }


def create_route_config_from_backend(route_data):
    """Backend'den gelen rota verisini simulator formatina donusturur"""
    if not route_data or "stops" not in route_data:
        return None
    
    stops = route_data["stops"]
    # Duraklari siraya gore sirala
    sorted_stops = sorted(stops, key=lambda s: s.get("sequenceOrder", 0))
    
    # Waypoint'leri olustur
    waypoints = [(s["latitude"], s["longitude"]) for s in sorted_stops]
    
    if len(waypoints) < 2:
        return None
    
    return {
        "waypoints": waypoints,
        "speed_range": (20, 50),
        "name": route_data.get("name", "Bilinmeyen Rota")
    }


def generate_random_route():
    """Rota atanmamis araclar icin rastgele rota olusturur"""
    # Istanbul merkez
    center_lat = 41.015137
    center_lon = 28.979530
    
    num_points = random.randint(6, 10)
    waypoints = []
    angle = random.uniform(0, 2 * math.pi)
    radius = 0.02

    for i in range(num_points):
        angle += random.uniform(0.3, 1.2)
        dist = random.uniform(0.3, 1.0) * radius
        lat = center_lat + dist * math.cos(angle)
        lon = center_lon + dist * math.sin(angle)
        waypoints.append((round(lat, 6), round(lon, 6)))

    speed_min = random.randint(20, 40)
    speed_max = speed_min + random.randint(20, 40)

    return {
        "waypoints": waypoints,
        "speed_range": (speed_min, speed_max)
    }


def fetch_vehicles_from_backend():
    """Backend API'den tum araclari ve rotalarini ceker"""
    try:
        url = f"{BACKEND_API}/vehicles"
        with urllib.request.urlopen(url, timeout=5) as response:
            vehicles = json.loads(response.read().decode())
            return vehicles
    except Exception as e:
        print(f"[HATA] Backend'den araclar alinamadi: {e}", flush=True)
        return []


def fetch_routes_from_backend():
    """Backend API'den tum rotalari ceker"""
    try:
        url = f"{BACKEND_API}/routes"
        with urllib.request.urlopen(url, timeout=5) as response:
            routes = json.loads(response.read().decode())
            return {r["id"]: r for r in routes}
    except Exception as e:
        print(f"[HATA] Backend'den rotalar alinamadi: {e}", flush=True)
        return {}


# Global state
_connected = False
_simulators = {}
_sim_lock = threading.Lock()


def _on_connect(cli, userdata, flags, reason_code, properties):
    global _connected
    _connected = True
    print(f"[MQTT] Broker'a basariyla baglandi! (rc={reason_code})", flush=True)
    # Control topic'e subscribe ol
    cli.subscribe(MQTT_CONTROL_TOPIC, qos=1)
    print(f"[MQTT] Control topic'e subscribe olundu: {MQTT_CONTROL_TOPIC}", flush=True)


def _on_disconnect(cli, userdata, flags, reason_code, properties):
    global _connected
    _connected = False
    print(f"[MQTT] Baglanti kesildi (rc={reason_code})", flush=True)


def _on_message(cli, userdata, msg):
    """Control mesajlarini isle"""
    try:
        topic = msg.topic
        payload = json.loads(msg.payload.decode())

        if topic == "vehicle/control/add":
            vid = payload.get("vehicleId")
            name = payload.get("plateNumber", f"Arac #{vid}")
            vtype = payload.get("vehicleType", "TAXI")
            route_data = payload.get("route")

            if vid is None:
                return

            with _sim_lock:
                if vid not in _simulators:
                    if route_data:
                        route_config = create_route_config_from_backend(route_data)
                        if route_config:
                            route_config["name"] = name
                            print(f"[SIM] Rota atandi: {route_data.get('name', 'Bilinmeyen')}", flush=True)
                        else:
                            route_config = generate_random_route()
                            route_config["name"] = name
                            print(f"[SIM] Rota verisi gecersiz, rastgele rota", flush=True)
                    else:
                        route_config = generate_random_route()
                        route_config["name"] = name
                        print(f"[SIM] Rota yok, rastgele rota olusturuldu", flush=True)
                    
                    _simulators[vid] = VehicleSimulator(vid, route_config)
                    print(f"[SIM] Yeni arac eklendi: #{vid} ({name}) - {vtype}", flush=True)

        elif topic == "vehicle/control/remove":
            vid = payload.get("vehicleId")
            if vid is None:
                return

            with _sim_lock:
                if vid in _simulators:
                    name = _simulators[vid].name
                    del _simulators[vid]
                    print(f"[SIM] Arac silindi: #{vid} ({name})", flush=True)

        elif topic == "vehicle/control/route-update":
            vid = payload.get("vehicleId")
            route_data = payload.get("route")
            name = payload.get("plateNumber", f"Arac #{vid}")
            
            if vid is None:
                return
            
            with _sim_lock:
                if vid in _simulators:
                    if route_data:
                        route_config = create_route_config_from_backend(route_data)
                        if route_config:
                            route_config["name"] = name
                            _simulators[vid].waypoints = route_config["waypoints"]
                            _simulators[vid].speed_range = route_config.get("speed_range", (20, 50))
                            _simulators[vid].name = name
                            _simulators[vid].current_waypoint_index = 0
                            _simulators[vid].progress = 0.0
                            print(f"[SIM] Rota guncellendi: {route_data.get('name', 'Bilinmeyen')} -> Arac #{vid}", flush=True)
                        else:
                            route_config = generate_random_route()
                            route_config["name"] = name
                            _simulators[vid].waypoints = route_config["waypoints"]
                            _simulators[vid].speed_range = route_config["speed_range"]
                            _simulators[vid].current_waypoint_index = 0
                            _simulators[vid].progress = 0.0
                            print(f"[SIM] Gecersiz rota, rastgele rota olusturuldu", flush=True)
                    else:
                        route_config = generate_random_route()
                        route_config["name"] = name
                        _simulators[vid].waypoints = route_config["waypoints"]
                        _simulators[vid].speed_range = route_config["speed_range"]
                        _simulators[vid].current_waypoint_index = 0
                        _simulators[vid].progress = 0.0
                        print(f"[SIM] Rota kaldirildi, rastgele rota olusturuldu", flush=True)

    except Exception as e:
        print(f"[HATA] Control mesaji islenemedi: {e}", flush=True)


def load_initial_vehicles():
    """Backend'den mevcut aracları yukle"""
    print("[SIM] Backend'den araclar yukleniyor...", flush=True)
    
    vehicles = fetch_vehicles_from_backend()
    routes = fetch_routes_from_backend()
    
    if not vehicles:
        print("[SIM] Backend'de arac bulunamadi!", flush=True)
        return
    
    with _sim_lock:
        for vehicle in vehicles:
            vid = vehicle.get("id")
            name = vehicle.get("plateNumber", f"Arac #{vid}")
            vtype = vehicle.get("vehicleType", "TAXI")
            
            if vid in _simulators:
                continue
            
            # Aracin rotasini kontrol et
            route_config = None
            if vehicle.get("route"):
                route_id = vehicle["route"].get("id")
                if route_id and route_id in routes:
                    route_data = routes[route_id]
                    route_config = create_route_config_from_backend(route_data)
                    if route_config:
                        print(f"[SIM] {name}: Rota bulundu - {route_data.get('name')}", flush=True)
            
            if not route_config:
                route_config = generate_random_route()
                print(f"[SIM] {name}: Rastgele rota olusturuldu", flush=True)
            
            route_config["name"] = name
            _simulators[vid] = VehicleSimulator(vid, route_config)
    
    print(f"[SIM] {len(_simulators)} arac yuklendi", flush=True)


def main():
    global _connected, _simulators

    print("=" * 60, flush=True)
    print("   ARAC KONUM SIMULATORU", flush=True)
    print("   Istanbul - Rota Takipli Simulasyon", flush=True)
    print("=" * 60, flush=True)
    print(flush=True)

    unique_id = f"vehicle-sim-{int(time.time())}"

    mqttc = mqtt.Client(
        callback_api_version=mqtt.CallbackAPIVersion.VERSION2,
        client_id=unique_id,
        protocol=mqtt.MQTTv31
    )
    mqttc.on_connect = _on_connect
    mqttc.on_disconnect = _on_disconnect
    mqttc.on_message = _on_message

    print(f"[MQTT] Broker'a baglaniliyor: {MQTT_BROKER}:{MQTT_PORT}", flush=True)
    try:
        mqttc.connect(MQTT_BROKER, MQTT_PORT, 60)
        mqttc.loop_start()
    except Exception as e:
        print(f"[HATA] MQTT broker'a baglanamadi: {e}", flush=True)
        return

    print("[MQTT] Baglanti bekleniyor...", flush=True)
    for _ in range(20):
        if _connected:
            break
        time.sleep(0.5)

    if not _connected:
        print("[HATA] Baglanti kurulamadi! Backend calisiyormu kontrol edin.", flush=True)
        mqttc.loop_stop()
        return

    # Backend'den mevcut araclari yukle
    load_initial_vehicles()

    print(flush=True)
    print(f"[SIM] Simulasyon baslatildi! (Her {UPDATE_INTERVAL} saniyede guncelleme)", flush=True)
    print(f"[SIM] Araclar rotalari uzerinde hareket edecek", flush=True)
    print(f"[SIM] Durdurmak icin Ctrl+C'ye basin", flush=True)
    print("-" * 60, flush=True)

    try:
        count = 0
        while True:
            with _sim_lock:
                current_sims = dict(_simulators)

            for vid, sim in current_sims.items():
                data = sim.update()
                topic = f"{MQTT_TOPIC_PREFIX}/{vid}"
                mqttc.publish(topic, json.dumps(data), qos=1)

            count += 1
            num = len(current_sims)
            print(f"[SIM] Guncelleme #{count} - {num} arac aktif", flush=True)
            time.sleep(UPDATE_INTERVAL)

    except KeyboardInterrupt:
        print("\n[SIM] Durduruluyor...", flush=True)
    finally:
        mqttc.loop_stop()
        mqttc.disconnect()
        print("[SIM] Bitti.", flush=True)


if __name__ == "__main__":
    main()
