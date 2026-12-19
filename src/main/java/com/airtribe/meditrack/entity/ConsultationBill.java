package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.service.StandardBillingStrategy;

import java.math.BigDecimal;

/** Standard consultation bill; delegates calculation to the standard Strategy. */
public class ConsultationBill extends Bill {
    public ConsultationBill(int id, int appointmentId, BigDecimal baseAmount,
                            BigDecimal taxRate, BigDecimal discountAmount) {
        super(id, appointmentId, baseAmount, taxRate, discountAmount, new StandardBillingStrategy());
    }

    @Override
    public BillSummary generateBill() { return calculateWithStrategy(); }
}
