package com.sim.repository;

import com.sim.model.VehicleLocation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleLocationRepository extends JpaRepository<VehicleLocation, Long> {

    Optional<VehicleLocation> findTopByVehicleIdOrderByTimestampDesc(Long vehicleId);

    // Tum araclarin son konumlari
    @Query("SELECT vl FROM VehicleLocation vl WHERE vl.timestamp = " +
           "(SELECT MAX(vl2.timestamp) FROM VehicleLocation vl2 WHERE vl2.vehicle = vl.vehicle)")
    List<VehicleLocation> findLatestLocationForAllVehicles();

    // Belirli aracin son konumlari (Pageable ile limit destegi - H2 ve MySQL uyumlu)
    @Query("SELECT vl FROM VehicleLocation vl WHERE vl.vehicle.id = :vehicleId ORDER BY vl.timestamp DESC")
    List<VehicleLocation> findRecentByVehicleId(@Param("vehicleId") Long vehicleId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM VehicleLocation vl WHERE vl.vehicle.id = :vehicleId")
    void deleteByVehicleId(@Param("vehicleId") Long vehicleId);
}
