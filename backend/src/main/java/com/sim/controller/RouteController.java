package com.sim.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sim.dto.RouteRequestDTO;
import com.sim.model.Route;
import com.sim.model.Vehicle;
import com.sim.repository.RouteRepository;
import com.sim.service.RouteService;
import com.sim.service.VehicleService;
import com.sim.repository.VehicleRepository;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/routes")
@CrossOrigin(origins = "*")
public class RouteController {

    private final RouteService routeService;
    private final VehicleRepository vehicleRepository;
    private final MqttClient mqttClient;
    private final ObjectMapper objectMapper;

    public RouteController(RouteService routeService, VehicleRepository vehicleRepository, 
                          MqttClient mqttClient, ObjectMapper objectMapper) {
        this.routeService = routeService;
        this.vehicleRepository = vehicleRepository;
        this.mqttClient = mqttClient;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public List<Route> getAllRoutes() {
        return routeService.getAllRoutes();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Route> getRouteById(@PathVariable Long id) {
        return routeService.getRouteById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Route createRoute(@RequestBody RouteRequestDTO dto) {
        return routeService.createRouteFromDTO(dto);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Route> updateRoute(@PathVariable Long id, @RequestBody RouteRequestDTO dto) {
        Route updated = routeService.updateRoute(id, dto);
        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoute(@PathVariable Long id) {
        if (routeService.deleteRoute(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
    
    @PostMapping("/{routeId}/assign/{vehicleId}")
    public ResponseEntity<?> assignRouteToVehicle(@PathVariable Long routeId, @PathVariable Long vehicleId) {
        return vehicleRepository.findById(vehicleId).map(vehicle -> {
            Route route = null;
            if (routeId != null && routeId > 0) {
                route = routeService.getRouteById(routeId).orElse(null);
                if (route == null) {
                    return ResponseEntity.notFound().build();
                }
            }
            
            vehicle.setRoute(route);
            vehicleRepository.save(vehicle);
            
            // MQTT ile simülatöre rota güncelleme bildirimi gönder
            try {
                Map<String, Object> payload = new HashMap<>();
                payload.put("vehicleId", vehicleId);
                payload.put("plateNumber", vehicle.getPlateNumber());
                payload.put("vehicleType", vehicle.getVehicleType());
                
                if (route != null) {
                    Map<String, Object> routeData = new HashMap<>();
                    routeData.put("id", route.getId());
                    routeData.put("name", route.getName());
                    routeData.put("stops", route.getStops());
                    payload.put("route", routeData);
                } else {
                    payload.put("route", null);
                }
                
                String jsonPayload = objectMapper.writeValueAsString(payload);
                MqttMessage message = new MqttMessage(jsonPayload.getBytes());
                message.setQos(1);
                mqttClient.publish("vehicle/control/route-update", message);
            } catch (Exception e) {
                // MQTT hatası olsa bile işlem başarılı sayılır
            }
            
            // Visited stops'u sıfırla
            routeService.resetVisitedStops(vehicleId);
            
            return ResponseEntity.ok(vehicle);
        }).orElse(ResponseEntity.notFound().build());
    }
}
