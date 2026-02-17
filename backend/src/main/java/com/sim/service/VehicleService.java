package com.sim.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sim.dto.LocationMessage;
import com.sim.dto.VehicleLocationDTO;
import com.sim.model.Route;
import com.sim.model.Stop;
import com.sim.model.Vehicle;
import com.sim.model.VehicleLocation;
import com.sim.repository.RouteRepository;
import com.sim.repository.VehicleLocationRepository;
import com.sim.repository.VehicleRepository;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class VehicleService {

    private static final Logger log = LoggerFactory.getLogger(VehicleService.class);

    private final VehicleRepository vehicleRepository;
    private final VehicleLocationRepository locationRepository;
    private final RouteRepository routeRepository;
    private final RouteService routeService;
    private final SimpMessagingTemplate messagingTemplate;
    private final MqttClient mqttClient;
    private final ObjectMapper objectMapper;

    public VehicleService(VehicleRepository vehicleRepository,
                          VehicleLocationRepository locationRepository,
                          RouteRepository routeRepository,
                          RouteService routeService,
                          SimpMessagingTemplate messagingTemplate,
                          @Lazy MqttClient mqttClient,
                          ObjectMapper objectMapper) {
        this.vehicleRepository = vehicleRepository;
        this.locationRepository = locationRepository;
        this.routeRepository = routeRepository;
        this.routeService = routeService;
        this.messagingTemplate = messagingTemplate;
        this.mqttClient = mqttClient;
        this.objectMapper = objectMapper;
    }

    /**
     * MQTT'den gelen konum verisini isler:
     * 1. Veritabanina kaydeder
     * 2. WebSocket uzerinden frontend'e iletir
     * 3. Hiz ve Rota kontrollerini yapar (RouteService)
     */
    @Transactional
    public void processLocationUpdate(LocationMessage message) {
        Optional<Vehicle> vehicleOpt = vehicleRepository.findById(message.getVehicleId());

        if (vehicleOpt.isEmpty()) {
            log.warn("Vehicle not found with id: {}", message.getVehicleId());
            return;
        }

        Vehicle vehicle = vehicleOpt.get();

        // Konum verisini veritabanina kaydet
        VehicleLocation location = new VehicleLocation(
                vehicle,
                message.getLatitude(),
                message.getLongitude(),
                message.getSpeed(),
                message.getHeading()
        );
        locationRepository.save(location);

        // Hiz ve Rota kontrolleri
        routeService.checkSpeedLimit(vehicle, message.getSpeed());
        routeService.checkRouteProgress(vehicle, location);

        // DTO olustur ve WebSocket ile frontend'e gonder
        VehicleLocationDTO dto = new VehicleLocationDTO(
                vehicle.getId(),
                vehicle.getPlateNumber(),
                vehicle.getVehicleType(),
                vehicle.getStatus().name(),
                message.getLatitude(),
                message.getLongitude(),
                message.getSpeed(),
                message.getHeading(),
                location.getTimestamp()
        );

        // WebSocket uzerinden tum istemcilere gonder
        messagingTemplate.convertAndSend("/topic/vehicle-location", dto);
        log.debug("Location update sent for vehicle: {} [{}, {}]",
                vehicle.getPlateNumber(), message.getLatitude(), message.getLongitude());
    }

    /**
     * Yeni arac ekler ve simulator'a MQTT ile bildirir
     */
    @Transactional
    public Vehicle createVehicle(String plateNumber, String vehicleType) {
        Vehicle vehicle = new Vehicle(plateNumber, vehicleType);
        
        // Mevcut rotalardan birini rastgele sec ve ata
        List<Route> routes = routeRepository.findAll();
        if (!routes.isEmpty()) {
            Route randomRoute = routes.get((int) (Math.random() * routes.size()));
            vehicle.setRoute(randomRoute);
            log.info("Route assigned to new vehicle: {} - {}", plateNumber, randomRoute.getName());
        }
        
        vehicle = vehicleRepository.save(vehicle);
        log.info("New vehicle created: {} ({})", plateNumber, vehicleType);

        // Simulator'a MQTT ile bildir
        notifySimulator("vehicle/control/add", vehicle);

        // Frontend'e WebSocket ile bildir
        messagingTemplate.convertAndSend("/topic/vehicle-added", vehicle);

        return vehicle;
    }

    /**
     * Arac siler ve simulator'a MQTT ile bildirir
     */
    @Transactional
    public boolean deleteVehicle(Long vehicleId) {
        Optional<Vehicle> vehicleOpt = vehicleRepository.findById(vehicleId);
        if (vehicleOpt.isEmpty()) {
            return false;
        }

        Vehicle vehicle = vehicleOpt.get();
        locationRepository.deleteByVehicleId(vehicleId);
        vehicleRepository.delete(vehicle);
        log.info("Vehicle deleted: {} (id={})", vehicle.getPlateNumber(), vehicleId);

        // Ziyaret edilen duraklari temizle
        routeService.resetVisitedStops(vehicleId);

        // Simulator'a MQTT ile bildir
        notifySimulator("vehicle/control/remove", vehicle);

        // Frontend'e WebSocket ile bildir
        messagingTemplate.convertAndSend("/topic/vehicle-removed", vehicle);

        return true;
    }

    private void notifySimulator(String topic, Vehicle vehicle) {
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
            mqttClient.publish(topic, msg);
            log.debug("MQTT control message sent to {}: {}", topic, json);
        } catch (Exception e) {
            log.error("Failed to send MQTT control message: {}", e.getMessage());
        }
    }

    /**
     * Tum araclari getirir
     */
    public List<Vehicle> getAllVehicles() {
        return vehicleRepository.findAll();
    }

    /**
     * Aktif araclari getirir
     */
    public List<Vehicle> getActiveVehicles() {
        return vehicleRepository.findByStatus(Vehicle.VehicleStatus.ACTIVE);
    }

    /**
     * Tum araclarin son konumlarini getirir
     */
    public List<VehicleLocationDTO> getLatestLocations() {
        List<VehicleLocation> locations = locationRepository.findLatestLocationForAllVehicles();
        return locations.stream().map(this::toDTO).collect(Collectors.toList());
    }

    /**
     * Belirli bir aracin son konumunu getirir
     */
    public Optional<VehicleLocationDTO> getLatestLocation(Long vehicleId) {
        return locationRepository.findTopByVehicleIdOrderByTimestampDesc(vehicleId)
                .map(this::toDTO);
    }

    /**
     * Belirli aracin son N konumunu getirir (rota gecmisi)
     */
    public List<VehicleLocationDTO> getRecentLocations(Long vehicleId, int limit) {
        return locationRepository.findRecentByVehicleId(vehicleId, PageRequest.of(0, limit))
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    private VehicleLocationDTO toDTO(VehicleLocation location) {
        Vehicle vehicle = location.getVehicle();
        return new VehicleLocationDTO(
                vehicle.getId(),
                vehicle.getPlateNumber(),
                vehicle.getVehicleType(),
                vehicle.getStatus().name(),
                location.getLatitude(),
                location.getLongitude(),
                location.getSpeed(),
                location.getHeading(),
                location.getTimestamp()
        );
    }
}
