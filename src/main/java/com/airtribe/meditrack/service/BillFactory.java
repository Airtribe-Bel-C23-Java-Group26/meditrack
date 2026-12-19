package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.ConsultationBill;
import com.airtribe.meditrack.entity.ProcedureBill;

import java.math.BigDecimal;

/** Factory centralizes creation of the concrete bill subtype. */
public final class BillFactory {
    public enum BillType { CONSULTATION, PROCEDURE }
    private BillFactory() { }

    public static Bill create(BillType type, int billId, int appointmentId,
                              BigDecimal baseAmount, BigDecimal taxRate, BigDecimal discountAmount) {
        if (type == null) throw new IllegalArgumentException("Bill type is required.");
        return switch (type) {
            case CONSULTATION -> new ConsultationBill(billId, appointmentId, baseAmount, taxRate, discountAmount);
            case PROCEDURE -> new ProcedureBill(billId, appointmentId, baseAmount, taxRate, discountAmount);
        };
    }
}
