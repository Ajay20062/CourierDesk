package com.courierdesk.shipment;

import com.courierdesk.common.ApiException;
import com.courierdesk.common.ShipmentStatus;
import com.courierdesk.courier.CourierClient.Parcel;
import com.courierdesk.courier.CourierException;
import com.courierdesk.courier.CourierRegistry;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class BookingService {
    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final int MAX_ATTEMPTS = 5;

    private final ShipmentRepository shipments;
    private final WalletService wallet;
    private final CourierRegistry couriers;
    private final TransactionTemplate tx;

    public BookingService(ShipmentRepository shipments, WalletService wallet, CourierRegistry couriers,
                          TransactionTemplate tx) {
        this.shipments = shipments;
        this.wallet = wallet;
        this.couriers = couriers;
        this.tx = tx;
    }

    /** FR-12 and FR-15: save and debit in one transaction, then call the courier outside it. */
    public Shipment book(UUID seller, RateGateway.Quote quote, Receiver receiver, String key) {
        var existing = shipments.findBySellerIdAndIdempotencyKey(seller, key);
        if (existing.isPresent()) return existing.get();
        UUID id;
        try {
            id = tx.execute(status -> {
                var saved = shipments.saveAndFlush(new Shipment(seller, quote, receiver, key));
                wallet.debit(seller, saved.getId(), saved.getPricePaise());
                return saved.getId();
            });
        } catch (DataIntegrityViolationException e) {
            // the same key arrived twice at once: the other request owns the booking
            return shipments.findBySellerIdAndIdempotencyKey(seller, key).orElseThrow(() -> e);
        }
        callCourier(id);
        return shipments.findById(id).orElseThrow();
    }

    /** FR-13 and FR-14. Safe to repeat: the courier is idempotent on the shipment ID. */
    void callCourier(UUID id) {
        for (int i = 0; i < 2; i++) {
            var s = shipments.findById(id).orElseThrow();
            if (s.getStatus() != ShipmentStatus.CREATED) return;
            shipments.countAttempt(id);
            try {
                String trackingNo = couriers.get(s.getCourierCode())
                        .book(id.toString(), new Parcel(s.getFromPin(), s.getToPin(), s.getChargeableGrams()));
                shipments.markBooked(id, trackingNo);
                return;
            } catch (CourierException e) {
                log.warn("Booking {} failed: {}", id, e.getMessage());
                if (e.rejected()) {
                    fail(s);
                    return;
                }
            }
        }
    }

    private void fail(Shipment s) {
        tx.executeWithoutResult(status -> {
            if (shipments.move(s.getId(), ShipmentStatus.CREATED, ShipmentStatus.BOOKING_FAILED) == 1) {
                wallet.refund(s.getSellerId(), s.getId(), s.getPricePaise(), "Booking failed");
            }
        });
    }

    /** Finishes bookings that timed out or were cut off by a restart. */
    @Scheduled(fixedDelay = 5000)
    void recover() {
        for (var s : shipments.findTop50ByStatusAndCreatedAtBefore(ShipmentStatus.CREATED, Instant.now().minusSeconds(15))) {
            if (s.getBookingAttempts() >= MAX_ATTEMPTS * 2) fail(s);
            else callCourier(s.getId());
        }
    }

    /** FR-17 */
    public Shipment cancel(UUID seller, UUID id) {
        var s = shipments.findByIdAndSellerId(id, seller).orElseThrow(() -> ApiException.notFound("Shipment"));
        var notAllowed = ApiException.conflict("CANNOT_CANCEL", "Only a BOOKED shipment can be cancelled.");
        if (s.getStatus() != ShipmentStatus.BOOKED) throw notAllowed;
        try {
            couriers.get(s.getCourierCode()).cancel(s.getTrackingNo());
        } catch (CourierException e) {
            if (e.rejected()) throw notAllowed;
            throw ApiException.unavailable("The courier did not answer. The shipment is still booked.");
        }
        applyStatus(id, ShipmentStatus.CANCELLED);
        return shipments.findById(id).orElseThrow();
    }

    /** Used by cancel and by the tracking service. Disallowed changes are logged and ignored. */
    public void applyStatus(UUID id, ShipmentStatus to) {
        tx.executeWithoutResult(status -> {
            var s = shipments.findById(id).orElseThrow(() -> ApiException.notFound("Shipment"));
            var from = s.getStatus();
            if (!from.canMoveTo(to) || shipments.move(id, from, to) == 0) {
                log.info("Ignored status change {} -> {} for {}", from, to, id);
                return;
            }
            if (to == ShipmentStatus.CANCELLED) {
                wallet.refund(s.getSellerId(), id, s.getPricePaise(), "Cancelled before pickup");
            }
        });
    }
}
