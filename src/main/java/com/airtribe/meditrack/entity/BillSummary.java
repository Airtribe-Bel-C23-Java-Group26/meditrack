package com.airtribe.meditrack.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Immutable value object for a point-in-time bill calculation. */
public final class BillSummary {
    private final int billId;
    private final int appointmentId;
    private final BigDecimal baseAmount;
    private final BigDecimal discountAmount;
    private final BigDecimal taxAmount;
    private final BigDecimal totalAmount;
    private final boolean paid;

    public BillSummary(int billId, int appointmentId, BigDecimal baseAmount,
                       BigDecimal discountAmount, BigDecimal taxAmount,
                       BigDecimal totalAmount, boolean paid) {
        this.billId = billId;
        this.appointmentId = appointmentId;
        this.baseAmount = Objects.requireNonNull(baseAmount);
        this.discountAmount = Objects.requireNonNull(discountAmount);
        this.taxAmount = Objects.requireNonNull(taxAmount);
        this.totalAmount = Objects.requireNonNull(totalAmount);
        this.paid = paid;
    }

    public int getBillId() { return billId; }
    public int getAppointmentId() { return appointmentId; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public boolean isPaid() { return paid; }

    public String formatLine() {
        return String.format("Bill [%d] | Appt: %d | Base: ₹%s | Discount: ₹%s | Tax: ₹%s | Total: ₹%s | %s",
                billId, appointmentId, money(baseAmount), money(discountAmount), money(taxAmount),
                money(totalAmount), paid ? "PAID" : "UNPAID");
    }

    private static String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BillSummary that)) return false;
        return billId == that.billId && appointmentId == that.appointmentId
                && baseAmount.compareTo(that.baseAmount) == 0
                && discountAmount.compareTo(that.discountAmount) == 0
                && taxAmount.compareTo(that.taxAmount) == 0
                && totalAmount.compareTo(that.totalAmount) == 0 && paid == that.paid;
    }

    @Override
    public int hashCode() {
        return Objects.hash(billId, appointmentId, baseAmount.stripTrailingZeros(),
                discountAmount.stripTrailingZeros(), taxAmount.stripTrailingZeros(),
                totalAmount.stripTrailingZeros(), paid);
    }
}
