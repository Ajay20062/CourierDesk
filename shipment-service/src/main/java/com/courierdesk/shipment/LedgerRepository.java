package com.courierdesk.shipment;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface LedgerRepository extends JpaRepository<LedgerEntry, UUID> {
    List<LedgerEntry> findTop200BySellerIdOrderByCreatedAtDesc(UUID sellerId);

    /** TH-4: one atomic statement. It updates nothing when money is short. */
    @Modifying
    @Query(value = "UPDATE wallets SET balance_paise = balance_paise - :amount, version = version + 1 "
            + "WHERE seller_id = :seller AND balance_paise >= :amount", nativeQuery = true)
    int debit(@Param("seller") UUID seller, @Param("amount") long amount);

    @Modifying
    @Query(value = "INSERT INTO wallets (seller_id, balance_paise) VALUES (:seller, :amount) "
            + "ON CONFLICT (seller_id) DO UPDATE SET balance_paise = wallets.balance_paise + :amount, "
            + "version = wallets.version + 1", nativeQuery = true)
    void credit(@Param("seller") UUID seller, @Param("amount") long amount);

    @Query(value = "SELECT COALESCE((SELECT balance_paise FROM wallets WHERE seller_id = :seller), 0)", nativeQuery = true)
    long balance(@Param("seller") UUID seller);
}
