package com.courierdesk.shipment;

import com.courierdesk.common.ShipmentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID>, JpaSpecificationExecutor<Shipment> {
    Optional<Shipment> findByIdAndSellerId(UUID id, UUID sellerId);
    Optional<Shipment> findBySellerIdAndIdempotencyKey(UUID sellerId, String idempotencyKey);
    List<Shipment> findTop50ByStatusAndCreatedAtBefore(ShipmentStatus status, Instant before);

    @Query("select s from Shipment s where s.trackingRegistered = false and s.trackingNo is not null")
    List<Shipment> findUnregistered();

    @Query("select s.status, count(s) from Shipment s where s.sellerId = :seller group by s.status")
    List<Object[]> countByStatus(@Param("seller") UUID seller);

    /** Conditional update: returns 0 if someone else changed the status first. */
    @Modifying(flushAutomatically = true, clearAutomatically = true) @Transactional
    @Query("update Shipment s set s.status = :to where s.id = :id and s.status = :from")
    int move(@Param("id") UUID id, @Param("from") ShipmentStatus from, @Param("to") ShipmentStatus to);

    @Modifying(flushAutomatically = true, clearAutomatically = true) @Transactional
    @Query("update Shipment s set s.status = com.courierdesk.common.ShipmentStatus.BOOKED, s.trackingNo = :no "
            + "where s.id = :id and s.status = com.courierdesk.common.ShipmentStatus.CREATED")
    int markBooked(@Param("id") UUID id, @Param("no") String trackingNo);

    @Modifying(clearAutomatically = true) @Transactional
    @Query("update Shipment s set s.bookingAttempts = s.bookingAttempts + 1 where s.id = :id")
    void countAttempt(@Param("id") UUID id);

    @Modifying(clearAutomatically = true) @Transactional
    @Query("update Shipment s set s.trackingRegistered = true where s.id = :id")
    void markRegistered(@Param("id") UUID id);
}
