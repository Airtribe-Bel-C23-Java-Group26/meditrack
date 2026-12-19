package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.BillSummary;

import java.math.BigDecimal;

/** Strategy contract for calculating bill totals. */
public interface BillingStrategy {
    BillSummary calculate(int billId, int appointmentId, BigDecimal baseAmount,
                          BigDecimal taxRate, BigDecimal discountAmount, boolean paid);
}
