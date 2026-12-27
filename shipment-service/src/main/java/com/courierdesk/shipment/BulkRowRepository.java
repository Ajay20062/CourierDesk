package com.courierdesk.shipment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface BulkRowRepository extends JpaRepository<BulkRow, UUID> {
    List<BulkRow> findByStatusAndNextTryAtBeforeOrderByRowNo(String status, Instant now, Limit limit);
    List<BulkRow> findByJobIdAndStatusOrderByRowNo(UUID jobId, String status);

    @Modifying(clearAutomatically = true) @Transactional
    @Query("update BulkRow r set r.status = 'PROCESSING' where r.id = :id and r.status = 'PENDING'")
    int claim(@Param("id") UUID id);

    @Modifying(clearAutomatically = true) @Transactional
    @Query("update BulkRow r set r.status = 'PENDING', r.nextTryAt = :at where r.id = :id")
    void postpone(@Param("id") UUID id, @Param("at") Instant at);

    @Modifying(clearAutomatically = true) @Transactional
    @Query("update BulkRow r set r.status = 'PENDING' where r.status = 'PROCESSING'")
    int resumeAll();

    @Modifying(clearAutomatically = true)
    @Query("update BulkRow r set r.status = :status, r.shipmentId = :shipment, r.error = :error "
            + "where r.id = :id and r.status = 'PROCESSING'")
    int finish(@Param("id") UUID id, @Param("status") String status, @Param("shipment") UUID shipment,
               @Param("error") String error);
}
