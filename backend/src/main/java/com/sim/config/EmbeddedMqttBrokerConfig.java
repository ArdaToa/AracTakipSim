package com.sim.config;

import io.moquette.broker.Server;
import io.moquette.broker.config.MemoryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Properties;

/**
 * Gomulu (embedded) MQTT broker.
 * Harici Mosquitto veya Docker gerektirmeden MQTT iletisimi saglar.
 */
@Configuration
public class EmbeddedMqttBrokerConfig {

    private static final Logger log = LoggerFactory.getLogger(EmbeddedMqttBrokerConfig.class);

    private Server mqttBroker;

    @Bean(name = "embeddedMqttBroker")
    public Server embeddedMqttBroker() throws IOException {
        mqttBroker = new Server();

        Properties props = new Properties();
        props.setProperty("port", "1883");
        props.setProperty("host", "0.0.0.0");
        props.setProperty("allow_anonymous", "true");
        // WebSocket portunu ayarlamiyoruz - sadece TCP (1883) yeterli
        // Bu sayede port cakismasi yasanmaz

        MemoryConfig config = new MemoryConfig(props);
        mqttBroker.startServer(config);

        log.info("Embedded MQTT Broker baslatildi (port: 1883, websocket: devre disi)");
        return mqttBroker;
    }

    @PreDestroy
    public void stopBroker() {
        if (mqttBroker != null) {
            mqttBroker.stopServer();
            log.info("Embedded MQTT Broker durduruldu");
        }
    }
}
