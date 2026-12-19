package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.service.ProcedureBillingStrategy;

import java.math.BigDecimal;

/** Procedure bill; delegates to a strategy with a demo facility surcharge. */
public class ProcedureBill extends Bill {
    public ProcedureBill(int id, int appointmentId, BigDecimal baseAmount,
                         BigDecimal taxRate, BigDecimal discountAmount) {
        super(id, appointmentId, baseAmount, taxRate, discountAmount, new ProcedureBillingStrategy());
    }

    @Override
    public BillSummary generateBill() { return calculateWithStrategy(); }
}
