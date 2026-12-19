package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillSummary;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.util.List;
import java.util.Optional;

public class BillingService {
    public static final double DEFAULT_TAX_RATE = 0.18;

    private final DataStore<Bill> billStore;
    private final com.airtribe.meditrack.service.AppointmentService appointmentService;
    private final DoctorService doctorService;

    public BillingService(DataStore<Bill> billStore,
                          AppointmentService appointmentService,
                          com.airtribe.meditrack.service.DoctorService doctorService) {
        if (billStore == null) {
            throw new IllegalArgumentException("Bill DataStore cannot be null.");
        }
        if (appointmentService == null) {
            throw new IllegalArgumentException("AppointmentService cannot be null.");
        }
        if (doctorService == null) {
            throw new IllegalArgumentException("DoctorService cannot be null.");
        }
        this.billStore = billStore;
        this.appointmentService = appointmentService;
        this.doctorService = doctorService;
    }

    public Bill generateBillForAppointment(String appointmentId, double discountAmount) {
        return generateBillForAppointment(appointmentId, DEFAULT_TAX_RATE, discountAmount);
    }

    public Bill generateBillForAppointment(String appointmentId, double taxRate, double discountAmount) {
        Validator.requireNonBlank(appointmentId, "Appointment ID");
        if (taxRate < 0) {
            throw new IllegalArgumentException("Tax rate cannot be negative.");
        }
        if (discountAmount < 0) {
            throw new IllegalArgumentException("Discount amount cannot be negative.");
        }

        Appointment appointment = appointmentService.findById(appointmentId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));

        Doctor doctor = doctorService.findById(appointment.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found for appointment: " + appointment.getDoctorId()));

        double baseAmount = doctor.getConsultationFee();
        Validator.requirePositive(baseAmount, "Consultation fee");

        String billId = IdGenerator.nextBillId();
        Bill bill = new Bill(billId, appointment.getId(), baseAmount, taxRate, discountAmount);
        billStore.add(bill);
        return bill;
    }

    public Bill createManualBill(String appointmentId, double baseAmount, double taxRate, double discountAmount) {
        Validator.requireNonBlank(appointmentId, "Appointment ID");
        Validator.requirePositive(baseAmount, "Base amount");
        if (taxRate < 0) {
            throw new IllegalArgumentException("Tax rate cannot be negative.");
        }
        if (discountAmount < 0) {
            throw new IllegalArgumentException("Discount amount cannot be negative.");
        }

        String billId = IdGenerator.nextBillId();
        Bill bill = new Bill(billId, appointmentId.trim(), baseAmount, taxRate, discountAmount);
        billStore.add(bill);
        return bill;
    }

    public Optional<Bill> findById(String billId) {
        if (billId == null || billId.isBlank()) {
            return Optional.empty();
        }
        return billStore.findFirst(b -> billId.trim().equalsIgnoreCase(b.getId()));
    }

    public Optional<Bill> findByAppointmentId(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return Optional.empty();
        }
        return billStore.findFirst(b -> appointmentId.trim().equalsIgnoreCase(b.getAppointmentId()));
    }

    public List<Bill> getAllBills() {
        return billStore.getAll();
    }

    public List<Bill> getUnpaidBills() {
        return billStore.filter(b -> !b.isPaid());
    }

    public boolean markBillPaid(String billId) {
        Optional<Bill> billOpt = findById(billId);
        if (billOpt.isEmpty()) {
            return false;
        }
        billOpt.get().markPaid();
        return true;
    }

    public Optional<BillSummary> getBillSummary(String billId) {
        return findById(billId).map(this::toSummary);
    }

    public List<BillSummary> getAllBillSummaries() {
        return billStore.getAll().stream()
                .map(this::toSummary)
                .toList();
    }

    public double getTotalRevenue() {
        return billStore.getAll().stream()
                .filter(Bill::isPaid)
                .mapToDouble(Bill::calculateBillAmount)
                .sum();
    }

    public double getTotalPendingAmount() {
        return billStore.getAll().stream()
                .filter(b -> !b.isPaid())
                .mapToDouble(Bill::calculateBillAmount)
                .sum();
    }

    private BillSummary toSummary(Bill bill) {
        double discountedBase = Math.max(0.0, bill.getBaseAmount() - bill.getDiscountAmount());
        double taxAmount = discountedBase * bill.getTaxRate();
        double totalAmount = discountedBase + taxAmount;
        return new BillSummary(
                bill.getId(),
                bill.getAppointmentId(),
                bill.getBaseAmount(),
                bill.getDiscountAmount(),
                taxAmount,
                totalAmount,
                bill.isPaid()
        );
    }
}