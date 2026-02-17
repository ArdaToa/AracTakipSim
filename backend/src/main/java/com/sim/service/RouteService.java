package com.sim.service;

import com.sim.dto.NotificationDTO;
import com.sim.dto.RouteRequestDTO;
import com.sim.model.Route;
import com.sim.model.Stop;
import com.sim.model.Vehicle;
import com.sim.model.VehicleLocation;
import com.sim.repository.RouteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RouteService {

    private static final Logger log = LoggerFactory.getLogger(RouteService.class);
    private static final double STOP_ARRIVAL_RADIUS_KM = 0.05; // 50 meters

    private final RouteRepository routeRepository;
    private final SimpMessagingTemplate messagingTemplate;
    
    // Track visited stops for each vehicle to prevent duplicate notifications
    // Map<vehicleId, Set<stopId>>
    private final Map<Long, Set<Long>> visitedStops = new ConcurrentHashMap<>();

    public RouteService(RouteRepository routeRepository, SimpMessagingTemplate messagingTemplate) {
        this.routeRepository = routeRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public List<Route> getAllRoutes() {
        return routeRepository.findAll();
    }

    public Route createRoute(Route route) {
        return routeRepository.save(route);
    }

    public Optional<Route> getRouteById(Long id) {
        return routeRepository.findById(id);
    }

    public Route createRouteFromDTO(RouteRequestDTO dto) {
        Route route = new Route(dto.getName());
        
        if (dto.getStops() != null) {
            for (RouteRequestDTO.StopDTO stopDTO : dto.getStops()) {
                Stop stop = new Stop(
                    stopDTO.getName(),
                    stopDTO.getLatitude(),
                    stopDTO.getLongitude(),
                    stopDTO.getSequenceOrder(),
                    route
                );
                route.getStops().add(stop);
            }
        }
        
        return routeRepository.save(route);
    }

    public Route updateRoute(Long id, RouteRequestDTO dto) {
        Optional<Route> optionalRoute = routeRepository.findById(id);
        if (optionalRoute.isEmpty()) {
            return null;
        }
        
        Route route = optionalRoute.get();
        route.setName(dto.getName());
        
        route.getStops().clear();
        
        if (dto.getStops() != null) {
            for (RouteRequestDTO.StopDTO stopDTO : dto.getStops()) {
                Stop stop = new Stop(
                    stopDTO.getName(),
                    stopDTO.getLatitude(),
                    stopDTO.getLongitude(),
                    stopDTO.getSequenceOrder(),
                    route
                );
                route.getStops().add(stop);
            }
        }
        
        return routeRepository.save(route);
    }

    public boolean deleteRoute(Long id) {
        if (!routeRepository.existsById(id)) {
            return false;
        }
        routeRepository.deleteById(id);
        return true;
    }

    public void checkSpeedLimit(Vehicle vehicle, double currentSpeed) {
        double limit = getSpeedLimit(vehicle.getVehicleType());
        if (currentSpeed > limit) {
             sendNotification("SPEED", "Hız Sınırı Aşıldı! (" + currentSpeed + " km/s > " + limit + " km/s)", vehicle);
        }
    }

    public void checkRouteProgress(Vehicle vehicle, VehicleLocation location) {
        Route route = vehicle.getRoute();
        if (route == null) return;

        // Get or create visited stops set for this vehicle
        Set<Long> vehicleVisitedStops = visitedStops.computeIfAbsent(vehicle.getId(), k -> ConcurrentHashMap.newKeySet());

        for (Stop stop : route.getStops()) {
            double distance = calculateDistance(location.getLatitude(), location.getLongitude(),
                    stop.getLatitude(), stop.getLongitude());

            if (distance < STOP_ARRIVAL_RADIUS_KM) {
                // Check if this stop was already visited
                if (!vehicleVisitedStops.contains(stop.getId())) {
                    // Mark stop as visited
                    vehicleVisitedStops.add(stop.getId());
                    
                    // Determine if this is the last stop
                    boolean isLastStop = stop.getSequenceOrder() == route.getStops().size();
                    
                    sendNotification("STOP", stop.getName() + " durağına varıldı.", vehicle);

                    if (isLastStop) {
                        sendNotification("FINISH", "Rota tamamlandı: " + route.getName(), vehicle);
                    }
                }
                break; // Assume one stop at a time
            }
        }
    }

    private double getSpeedLimit(String vehicleType) {
        if ("Bus".equalsIgnoreCase(vehicleType)) return 80.0;
        if ("Taxi".equalsIgnoreCase(vehicleType)) return 100.0;
        return 120.0; // Default
    }

    private void sendNotification(String type, String message, Vehicle vehicle) {
        NotificationDTO notification = new NotificationDTO(type, message, vehicle.getId(), vehicle.getPlateNumber());
        messagingTemplate.convertAndSend("/topic/notifications", notification);
        log.info("Notification sent: {} - {}", type, message);
    }

    /**
     * Reset visited stops for a vehicle (e.g., when vehicle is removed or route changes)
     */
    public void resetVisitedStops(Long vehicleId) {
        visitedStops.remove(vehicleId);
        log.debug("Visited stops reset for vehicle: {}", vehicleId);
    }

    // Haversine formula
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Radius of the earth in km
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
