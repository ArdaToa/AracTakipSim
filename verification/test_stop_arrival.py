import paho.mqtt.client as mqtt
import json
import time
from datetime import datetime

BROKER = "localhost"
PORT = 1883
TOPIC_PREFIX = "vehicle/location"

def on_connect(client, userdata, flags, rc):
    print(f"Connected with result code {rc}")

client = mqtt.Client()
client.on_connect = on_connect
client.connect(BROKER, PORT, 60)

# Test: Arrival at Sultanahmet Meydani (41.0054, 28.9768)
# Vehicle 1 is assigned to Route 1 which has this stop.
vehicle_id = 1
plate = "34 ABC 001"
lat = 41.0054
lon = 28.9768
speed = 30.0

data = {
    "vehicleId": vehicle_id,
    "latitude": lat,
    "longitude": lon,
    "speed": speed,
    "heading": 0.0,
    "timestamp": datetime.now().isoformat()
}

topic = f"{TOPIC_PREFIX}/{vehicle_id}"
client.publish(topic, json.dumps(data))
print(f"Published arrival at Sultanahmet Meydani for {plate}")

client.disconnect()
print("Done.")
