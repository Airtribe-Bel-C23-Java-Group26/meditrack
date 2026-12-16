package com.airtribe.meditrack.entity;

import java.util.Objects;

public final class BillSummary {
    private final String billId;
    private final String appointmentId;
    private final double baseAmount;
    private final double discountAmount;
    private final double taxAmount;
    private final double totalAmount;
    private final boolean paid;

    public BillSummary(String billId, String appointmentId, double baseAmount,
                       double discountAmount, double taxAmount, double totalAmount,
                       boolean paid) {
        this.billId = billId;
        this.appointmentId = appointmentId;
        this.baseAmount = baseAmount;
        this.discountAmount = discountAmount;
        this.taxAmount = taxAmount;
        this.totalAmount = totalAmount;
        this.paid = paid;
    }

    public String getBillId() {
        return billId;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public double getBaseAmount() {
        return baseAmount;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getTaxAmount() {
        return taxAmount;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public boolean isPaid() {
        return paid;
    }

    public String formatLine() {
        return String.format("Bill [%s] | Appt: %s | Base: ₹%.2f | Discount: ₹%.2f | Tax: ₹%.2f | Total: ₹%.2f | %s",
                billId, appointmentId, baseAmount, discountAmount, taxAmount, totalAmount,
                paid ? "PAID" : "UNPAID");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BillSummary that = (BillSummary) o;
        return Double.compare(that.baseAmount, baseAmount) == 0
                && Double.compare(that.discountAmount, discountAmount) == 0
                && Double.compare(that.taxAmount, taxAmount) == 0
                && Double.compare(that.totalAmount, totalAmount) == 0
                && paid == that.paid
                && Objects.equals(billId, that.billId)
                && Objects.equals(appointmentId, that.appointmentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(billId, appointmentId, baseAmount, discountAmount, taxAmount, totalAmount, paid);
    }
}