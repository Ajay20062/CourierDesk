package com.courierdesk.tracking;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<TrackingEvent, UUID> {
    List<TrackingEvent> findByShipmentIdOrderByEventTime(UUID shipmentId);
    List<TrackingEvent> findTop200BySyncedFalseOrderByEventTime();
}
