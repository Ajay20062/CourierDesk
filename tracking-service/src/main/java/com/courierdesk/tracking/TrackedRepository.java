package com.courierdesk.tracking;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackedRepository extends JpaRepository<Tracked, UUID> {
    Optional<Tracked> findByTrackingNo(String trackingNo);
    List<Tracked> findTop500ByNextCheckAtBeforeOrderByNextCheckAt(Instant now);
}
