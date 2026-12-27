package com.courierdesk.shipment;

import com.courierdesk.common.ApiException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** FR-16: every balance change writes a ledger row in the same transaction. */
@Service
public class WalletService {
    private final LedgerRepository ledger;

    public WalletService(LedgerRepository ledger) { this.ledger = ledger; }

    @Transactional(propagation = Propagation.MANDATORY)
    public void debit(UUID seller, UUID shipment, long amount) {
        if (ledger.debit(seller, amount) == 0) {
            throw ApiException.conflict("INSUFFICIENT_BALANCE", "Wallet balance is " + rupees(ledger.balance(seller))
                    + ". This shipment costs " + rupees(amount) + ".");
        }
        ledger.save(new LedgerEntry(seller, shipment, LedgerEntry.Type.DEBIT, -amount, "Shipment booking"));
    }

    @Transactional
    public void refund(UUID seller, UUID shipment, long amount, String note) {
        ledger.credit(seller, amount);
        ledger.save(new LedgerEntry(seller, shipment, LedgerEntry.Type.REFUND, amount, note));
    }

    @Transactional
    public void topup(UUID seller, long amount, String note) {
        ledger.credit(seller, amount);
        ledger.save(new LedgerEntry(seller, null, LedgerEntry.Type.TOPUP, amount, note));
    }

    static String rupees(long paise) {
        return "₹" + (paise % 100 == 0 ? Long.toString(paise / 100) : String.format("%d.%02d", paise / 100, paise % 100));
    }
}
