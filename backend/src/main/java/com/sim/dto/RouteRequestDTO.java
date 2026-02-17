package com.sim.dto;

import java.util.List;

public class RouteRequestDTO {
    private String name;
    private List<StopDTO> stops;

    public RouteRequestDTO() {}

    public RouteRequestDTO(String name, List<StopDTO> stops) {
        this.name = name;
        this.stops = stops;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public List<StopDTO> getStops() { return stops; }
    public void setStops(List<StopDTO> stops) { this.stops = stops; }

    public static class StopDTO {
        private String name;
        private Double latitude;
        private Double longitude;
        private Integer sequenceOrder;

        public StopDTO() {}

        public StopDTO(String name, Double latitude, Double longitude, Integer sequenceOrder) {
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
            this.sequenceOrder = sequenceOrder;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }

        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }

        public Integer getSequenceOrder() { return sequenceOrder; }
        public void setSequenceOrder(Integer sequenceOrder) { this.sequenceOrder = sequenceOrder; }
    }
}
