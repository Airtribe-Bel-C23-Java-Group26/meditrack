package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.BillSummary;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Standard consultation: subtract discount, then calculate tax. */
public class StandardBillingStrategy implements BillingStrategy {
    @Override
    public BillSummary calculate(int billId, int appointmentId, BigDecimal baseAmount,
                                 BigDecimal taxRate, BigDecimal discountAmount, boolean paid) {
        BigDecimal taxable = baseAmount.subtract(discountAmount).max(BigDecimal.ZERO);
        BigDecimal tax = taxable.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxable.add(tax).setScale(2, RoundingMode.HALF_UP);
        return new BillSummary(billId, appointmentId, baseAmount, discountAmount, tax, total, paid);
    }
}
