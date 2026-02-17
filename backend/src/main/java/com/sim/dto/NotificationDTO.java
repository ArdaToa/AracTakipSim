package com.sim.dto;

import java.time.LocalDateTime;

public class NotificationDTO {

    private String type; // SPEED, STOP, FINISH
    private String message;
    private Long vehicleId;
    private String plateNumber;
    private LocalDateTime timestamp;

    public NotificationDTO() {}

    public NotificationDTO(String type, String message, Long vehicleId, String plateNumber) {
        this.type = type;
        this.message = message;
        this.vehicleId = vehicleId;
        this.plateNumber = plateNumber;
        this.timestamp = LocalDateTime.now();
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public String getPlateNumber() { return plateNumber; }
    public void setPlateNumber(String plateNumber) { this.plateNumber = plateNumber; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
