package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.BillSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Procedure demo strategy adds a 10% facility component before calculating tax. */
public class ProcedureBillingStrategy implements BillingStrategy {
    private static final BigDecimal FACILITY_RATE = new BigDecimal("0.10");

    @Override
    public BillSummary calculate(int billId, int appointmentId, BigDecimal baseAmount,
                                 BigDecimal taxRate, BigDecimal discountAmount, boolean paid) {
        BigDecimal discounted = baseAmount.subtract(discountAmount).max(BigDecimal.ZERO);
        BigDecimal taxable = discounted.add(discounted.multiply(FACILITY_RATE));
        BigDecimal tax = taxable.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);
        return new BillSummary(billId, appointmentId, baseAmount, discountAmount, tax, total, paid);
    }
}
