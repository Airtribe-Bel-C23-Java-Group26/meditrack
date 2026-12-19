package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.service.BillingStrategy;

import java.math.BigDecimal;

/** Base bill type. Concrete bill types override generateBill() for polymorphic billing. */
public abstract class Bill extends MedicalEntity implements Payable {
    private final int appointmentId;
    private final BigDecimal baseAmount;
    private final BigDecimal taxRate;
    private final BigDecimal discountAmount;
    private boolean paid;
    private final BillingStrategy billingStrategy;

    protected Bill(int id, int appointmentId, BigDecimal baseAmount,
                   BigDecimal taxRate, BigDecimal discountAmount, BillingStrategy billingStrategy) {
        super(id);
        if (appointmentId <= 0) throw new IllegalArgumentException("Appointment ID must be positive.");
        if (baseAmount == null || taxRate == null || discountAmount == null
                || baseAmount.signum() < 0 || taxRate.signum() < 0 || discountAmount.signum() < 0)
            throw new IllegalArgumentException("Bill amounts and tax rate must be zero or greater.");
        this.appointmentId = appointmentId;
        this.baseAmount = baseAmount;
        this.taxRate = taxRate;
        this.discountAmount = discountAmount;
        if (billingStrategy == null) throw new IllegalArgumentException("Billing strategy is required.");
        this.billingStrategy = billingStrategy;
    }

    public int getAppointmentId() { return appointmentId; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getTaxRate() { return taxRate; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public boolean isPaid() { return paid; }
    public void markPaid() { paid = true; }
    public abstract BillSummary generateBill();

    protected BillSummary calculateWithStrategy() {
        return billingStrategy.calculate(getId(), appointmentId, baseAmount, taxRate, discountAmount, paid);
    }

    @Override
    public BigDecimal calculateBillAmount() { return generateBill().getTotalAmount(); }
    @Override
    public String getDisplayName() { return "Bill #" + getId(); }
    @Override
    public String getSummary() { return generateBill().formatLine(); }
}
