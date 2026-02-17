package com.sim.controller;

import com.sim.dto.VehicleLocationDTO;
import com.sim.model.Vehicle;
import com.sim.service.VehicleService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    /**
     * Tum araclarin listesini getirir
     */
    @GetMapping
    public ResponseEntity<List<Vehicle>> getAllVehicles() {
        return ResponseEntity.ok(vehicleService.getAllVehicles());
    }

    /**
     * Yeni arac ekler
     */
    @PostMapping
    public ResponseEntity<?> createVehicle(@RequestBody Map<String, String> body) {
        String plateNumber = body.get("plateNumber");
        String vehicleType = body.get("vehicleType");

        if (plateNumber == null || plateNumber.isBlank() || vehicleType == null || vehicleType.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Plaka ve araç tipi zorunludur"));
        }

        try {
            Vehicle vehicle = vehicleService.createVehicle(plateNumber.trim(), vehicleType.trim().toUpperCase());
            return ResponseEntity.ok(vehicle);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Bu plaka zaten kayıtlı"));
        }
    }

    /**
     * Arac siler
     */
    @DeleteMapping("/{vehicleId}")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long vehicleId) {
        boolean deleted = vehicleService.deleteVehicle(vehicleId);
        return deleted ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    /**
     * Aktif araclarin listesini getirir
     */
    @GetMapping("/active")
    public ResponseEntity<List<Vehicle>> getActiveVehicles() {
        return ResponseEntity.ok(vehicleService.getActiveVehicles());
    }

    /**
     * Tum araclarin son konumlarini getirir
     */
    @GetMapping("/locations/latest")
    public ResponseEntity<List<VehicleLocationDTO>> getLatestLocations() {
        return ResponseEntity.ok(vehicleService.getLatestLocations());
    }

    /**
     * Belirli bir aracin son konumunu getirir
     */
    @GetMapping("/{vehicleId}/location/latest")
    public ResponseEntity<VehicleLocationDTO> getLatestLocation(@PathVariable Long vehicleId) {
        return vehicleService.getLatestLocation(vehicleId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Belirli bir aracin son N konumunu getirir (rota gecmisi)
     */
    @GetMapping("/{vehicleId}/locations/history")
    public ResponseEntity<List<VehicleLocationDTO>> getLocationHistory(
            @PathVariable Long vehicleId,
            @RequestParam(defaultValue = "100") int limit) {
        return ResponseEntity.ok(vehicleService.getRecentLocations(vehicleId, limit));
    }
}
