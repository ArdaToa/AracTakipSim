package com.sim.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sim.dto.LocationMessage;
import com.sim.service.VehicleService;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PreDestroy;

@Configuration
public class MqttConfig {

    private static final Logger log = LoggerFactory.getLogger(MqttConfig.class);

    @Value("${mqtt.broker.url}")
    private String brokerUrl;

    @Value("${mqtt.broker.client-id}")
    private String clientId;

    @Value("${mqtt.broker.topic}")
    private String topic;

    @Value("${mqtt.broker.qos}")
    private int qos;

    private MqttClient mqttClient;

    @Bean
    public MqttClient mqttClient(VehicleService vehicleService, ObjectMapper objectMapper,
                                 @org.springframework.beans.factory.annotation.Autowired(required = false)
                                 @org.springframework.beans.factory.annotation.Qualifier("embeddedMqttBroker")
                                 Object embeddedBroker) throws MqttException {
        // embeddedBroker parametresi: test profilinde gomulu broker'in bu bean'den once baslamasini saglar
        mqttClient = new MqttClient(brokerUrl, clientId + "-" + System.currentTimeMillis(), new MemoryPersistence());

        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);
        options.setAutomaticReconnect(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(20);

        mqttClient.setCallback(new MqttCallbackExtended() {
            @Override
            public void connectionLost(Throwable cause) {
                log.warn("MQTT connection lost: {}", cause.getMessage());
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                try {
                    String payload = new String(message.getPayload());
                    log.debug("MQTT message received on topic {}: {}", topic, payload);

                    LocationMessage locationMessage = objectMapper.readValue(payload, LocationMessage.class);
                    vehicleService.processLocationUpdate(locationMessage);
                } catch (Exception e) {
                    log.error("Error processing MQTT message: {}", e.getMessage(), e);
                }
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // Not used for subscriber
            }

            @Override
            public void connectComplete(boolean reconnect, String serverURI) {
                log.info("MQTT {} to {}", reconnect ? "reconnected" : "connected", serverURI);
                try {
                    mqttClient.subscribe(topic, qos);
                    log.info("Subscribed to topic: {}", topic);
                } catch (MqttException e) {
                    log.error("Error subscribing to topic: {}", e.getMessage());
                }
            }
        });

        try {
            mqttClient.connect(options);
            log.info("MQTT client connected to: {}", brokerUrl);
        } catch (MqttException e) {
            log.error("Failed to connect to MQTT broker: {}. Will retry automatically.", e.getMessage());
        }

        return mqttClient;
    }

    @PreDestroy
    public void cleanup() {
        if (mqttClient != null && mqttClient.isConnected()) {
            try {
                mqttClient.disconnect();
                mqttClient.close();
                log.info("MQTT client disconnected");
            } catch (MqttException e) {
                log.error("Error disconnecting MQTT client: {}", e.getMessage());
            }
        }
    }
}
