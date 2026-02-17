package com.sim.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sim.model.Route;
import com.sim.model.Stop;
import com.sim.model.Vehicle;
import com.sim.repository.RouteRepository;
import com.sim.repository.StopRepository;
import com.sim.repository.VehicleRepository;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Lazy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Test profili icin ornek arac ve rota verilerini veritabanina yukler.
 * H2 in-memory DB her baslatmada sifirlandigi icin gerekli.
 */
@Configuration
@Profile("test")
public class DataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner loadTestData(VehicleRepository vehicleRepository, 
                                          RouteRepository routeRepository,
                                          StopRepository stopRepository,
                                          @Lazy MqttClient mqttClient,
                                          ObjectMapper objectMapper) {
        return args -> {
            if (vehicleRepository.count() == 0) {
                log.info("Test verileri yukleniyor...");
                
                // Rota 1: Sultanahmet - Eminonu hatti
                Route route1 = new Route("Sultanahmet - Eminonu Hatti");
                route1 = routeRepository.save(route1);
                
                Stop stop1_1 = stopRepository.save(new Stop("Sultanahmet Meydani", 41.0054, 28.9768, 1, route1));
                Stop stop1_2 = stopRepository.save(new Stop("Gulhane Parki", 41.0120, 28.9700, 2, route1));
                Stop stop1_3 = stopRepository.save(new Stop("Eminonu Iskele", 41.0177, 28.9684, 3, route1));
                Stop stop1_4 = stopRepository.save(new Stop("Yeni Cami", 41.0180, 28.9660, 4, route1));
                route1.getStops().add(stop1_1);
                route1.getStops().add(stop1_2);
                route1.getStops().add(stop1_3);
                route1.getStops().add(stop1_4);
                route1 = routeRepository.save(route1);
                log.info("Rota 1 olusturuldu: {} ({} durak)", route1.getName(), route1.getStops().size());

                // Rota 2: Besiktas - Taksim hatti
                Route route2 = new Route("Besiktas - Taksim Hatti");
                route2 = routeRepository.save(route2);
                
                Stop stop2_1 = stopRepository.save(new Stop("Besiktas Meydan", 41.0430, 29.0050, 1, route2));
                Stop stop2_2 = stopRepository.save(new Stop("Dolmabahce Sarayi", 41.0390, 29.0000, 2, route2));
                Stop stop2_3 = stopRepository.save(new Stop("Kabatas", 41.0370, 28.9870, 3, route2));
                Stop stop2_4 = stopRepository.save(new Stop("Taksim Meydani", 41.0370, 28.9770, 4, route2));
                route2.getStops().add(stop2_1);
                route2.getStops().add(stop2_2);
                route2.getStops().add(stop2_3);
                route2.getStops().add(stop2_4);
                route2 = routeRepository.save(route2);
                log.info("Rota 2 olusturuldu: {} ({} durak)", route2.getName(), route2.getStops().size());

                // Rota 3: Kadikoy - Uskudar hatti
                Route route3 = new Route("Kadikoy - Uskudar Hatti");
                route3 = routeRepository.save(route3);
                
                Stop stop3_1 = stopRepository.save(new Stop("Kadikoy Meydan", 40.9903, 29.0230, 1, route3));
                Stop stop3_2 = stopRepository.save(new Stop("Moda", 40.9820, 29.0250, 2, route3));
                Stop stop3_3 = stopRepository.save(new Stop("Karacaahmet", 40.9950, 29.0150, 3, route3));
                Stop stop3_4 = stopRepository.save(new Stop("Uskudar Iskele", 41.0250, 29.0150, 4, route3));
                route3.getStops().add(stop3_1);
                route3.getStops().add(stop3_2);
                route3.getStops().add(stop3_3);
                route3.getStops().add(stop3_4);
                route3 = routeRepository.save(route3);
                log.info("Rota 3 olusturuldu: {} ({} durak)", route3.getName(), route3.getStops().size());

                // Araclari olustur ve rotalara ata
                Vehicle v1 = new Vehicle("34 ABC 001", "BUS");
                v1.setRoute(route1);
                v1 = vehicleRepository.save(v1);

                Vehicle v2 = new Vehicle("34 DEF 002", "MINIBUS");
                v2.setRoute(route2);
                v2 = vehicleRepository.save(v2);

                Vehicle v3 = new Vehicle("34 GHI 003", "TAXI");
                v3.setRoute(route3);
                v3 = vehicleRepository.save(v3);

                Vehicle v4 = new Vehicle("34 JKL 004", "BUS");
                v4.setRoute(route1);
                v4 = vehicleRepository.save(v4);

                Vehicle v5 = new Vehicle("34 MNO 005", "TAXI");
                v5.setRoute(route2);  // Assign route to 5th vehicle
                vehicleRepository.save(v5);

                log.info("Test verileri yuklendi: {} arac, {} rota, {} durak", 
                    vehicleRepository.count(), routeRepository.count(), stopRepository.count());

                // Simulator'e aracları bildir (MQTT ready olmasini bekle)
                try {
                    Thread.sleep(3000); // MQTT broker'in hazir olmasini bekle
                    
                    if (mqttClient.isConnected()) {
                        notifyVehicleToSimulator(mqttClient, objectMapper, v1);
                        notifyVehicleToSimulator(mqttClient, objectMapper, v2);
                        notifyVehicleToSimulator(mqttClient, objectMapper, v3);
                        notifyVehicleToSimulator(mqttClient, objectMapper, v4);
                        notifyVehicleToSimulator(mqttClient, objectMapper, v5);
                        log.info("Simulator'e {} arac bildirildi", 5);
                    } else {
                        log.warn("MQTT client bagli degil, simulator bildirimleri atlandi");
                    }
                } catch (Exception e) {
                    log.warn("Simulator bildirimi hatasi: {}", e.getMessage());
                }
            }
        };
    }

    private void notifyVehicleToSimulator(MqttClient mqttClient, ObjectMapper objectMapper, Vehicle vehicle) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("vehicleId", vehicle.getId());
            payload.put("plateNumber", vehicle.getPlateNumber());
            payload.put("vehicleType", vehicle.getVehicleType());
            
            // Rota bilgisini ekle
            if (vehicle.getRoute() != null) {
                Route route = vehicle.getRoute();
                Map<String, Object> routeInfo = new HashMap<>();
                routeInfo.put("id", route.getId());
                routeInfo.put("name", route.getName());
                
                // Durakları ekle
                List<Map<String, Object>> stops = new ArrayList<>();
                for (Stop stop : route.getStops()) {
                    Map<String, Object> stopInfo = new HashMap<>();
                    stopInfo.put("id", stop.getId());
                    stopInfo.put("name", stop.getName());
                    stopInfo.put("latitude", stop.getLatitude());
                    stopInfo.put("longitude", stop.getLongitude());
                    stopInfo.put("sequenceOrder", stop.getSequenceOrder());
                    stops.add(stopInfo);
                }
                routeInfo.put("stops", stops);
                payload.put("route", routeInfo);
            }

            String json = objectMapper.writeValueAsString(payload);
            MqttMessage msg = new MqttMessage(json.getBytes());
            msg.setQos(1);
            mqttClient.publish("vehicle/control/add", msg);
            log.debug("Vehicle {} notified to simulator", vehicle.getPlateNumber());
        } catch (Exception e) {
            log.error("Failed to notify vehicle to simulator: {}", e.getMessage());
        }
    }
}
