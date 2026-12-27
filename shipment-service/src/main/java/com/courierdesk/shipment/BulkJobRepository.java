package com.courierdesk.shipment;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface BulkJobRepository extends JpaRepository<BulkJob, UUID> {
    Optional<BulkJob> findByIdAndSellerId(UUID id, UUID sellerId);

    /** Counted in the database, so workers that finish together cannot lose an update. */
    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE bulk_jobs SET booked = booked + :booked, failed = failed + :failed, "
            + "status = CASE WHEN booked + failed + 1 >= total THEN 'DONE' ELSE status END WHERE id = :id",
            nativeQuery = true)
    void count(@Param("id") UUID id, @Param("booked") int booked, @Param("failed") int failed);
}
