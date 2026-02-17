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

# Test 1: Bus Speed Violation (Limit 80)
vehicle_id = 1
plate = "34 ABC 001"
speed = 95.0
data = {
    "vehicleId": vehicle_id,
    "latitude": 41.0082,
    "longitude": 28.9784,
    "speed": speed,
    "heading": 0.0,
    "timestamp": datetime.now().isoformat()
}

topic = f"{TOPIC_PREFIX}/{vehicle_id}"
client.publish(topic, json.dumps(data))
print(f"Published speed violation for {plate}: Speed {speed} km/h (Limit 80)")

time.sleep(1)

# Test 2: Taxi Speed Violation (Limit 100)
vehicle_id = 3
plate = "34 GHI 003"
speed = 120.0
data["vehicleId"] = vehicle_id
data["speed"] = speed
topic = f"{TOPIC_PREFIX}/{vehicle_id}"
client.publish(topic, json.dumps(data))
print(f"Published speed violation for {plate}: Speed {speed} km/h (Limit 100)")

client.disconnect()
print("Done.")
