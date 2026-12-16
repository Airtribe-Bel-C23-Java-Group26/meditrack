package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Payable;

public class Bill extends MedicalEntity implements Payable {
    private final String appointmentId;
    private final double baseAmount;
    private final double taxRate; // e.g., 0.18 for 18%
    private final double discountAmount;
    private boolean paid;

    public Bill(String id, String appointmentId, double baseAmount,
                double taxRate, double discountAmount) {
        super(id);
        if (appointmentId == null || appointmentId.isBlank()) {
            throw new IllegalArgumentException("Appointment ID cannot be null or blank.");
        }
        if (baseAmount < 0) {
            throw new IllegalArgumentException("Base amount cannot be negative.");
        }
        if (taxRate < 0) {
            throw new IllegalArgumentException("Tax rate cannot be negative.");
        }
        if (discountAmount < 0) {
            throw new IllegalArgumentException("Discount amount cannot be negative.");
        }
        this.appointmentId = appointmentId.trim();
        this.baseAmount = baseAmount;
        this.taxRate = taxRate;
        this.discountAmount = discountAmount;
        this.paid = false;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public double getBaseAmount() {
        return baseAmount;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public boolean isPaid() {
        return paid;
    }

    public void markPaid() {
        this.paid = true;
    }

    @Override
    public double calculateBillAmount() {
        double discountedBase = Math.max(0.0, baseAmount - discountAmount);
        return discountedBase + (discountedBase * taxRate);
    }

    public BillSummary toSummary() {
        double discountedBase = Math.max(0.0, baseAmount - discountAmount);
        double taxAmount = discountedBase * taxRate;
        double totalAmount = discountedBase + taxAmount;
        return new BillSummary(
                getId(),
                appointmentId,
                baseAmount,
                discountAmount,
                taxAmount,
                totalAmount,
                paid
        );
    }

    @Override
    public String getSummary() {
        return String.format("Bill [%s] | Appt: %s | Total: %s | %s",
                getId(),
                appointmentId,
                formatCurrency(calculateBillAmount()),
                paid ? "PAID" : "UNPAID");
    }
}