package com.sim.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class LocationMessage {

    @JsonProperty("vehicleId")
    private Long vehicleId;

    @JsonProperty("latitude")
    private Double latitude;

    @JsonProperty("longitude")
    private Double longitude;

    @JsonProperty("speed")
    private Double speed;

    @JsonProperty("heading")
    private Double heading;

    @JsonProperty("timestamp")
    private String timestamp;

    // Constructors
    public LocationMessage() {}

    public LocationMessage(Long vehicleId, Double latitude, Double longitude, Double speed, Double heading) {
        this.vehicleId = vehicleId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.speed = speed;
        this.heading = heading;
    }

    // Getters and Setters
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getSpeed() { return speed; }
    public void setSpeed(Double speed) { this.speed = speed; }

    public Double getHeading() { return heading; }
    public void setHeading(Double heading) { this.heading = heading; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "LocationMessage{vehicleId=" + vehicleId +
               ", lat=" + latitude + ", lon=" + longitude +
               ", speed=" + speed + ", heading=" + heading + "}";
    }
}
