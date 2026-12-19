package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.BillSummary;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Billing orchestration; uses BigDecimal and a factory-selected bill implementation. */
public class BillingService {
    public static final BigDecimal DEFAULT_TAX_RATE = Constants.DEFAULT_TAX_RATE;

    private final DataStore<Bill> billStore;
    private final AppointmentService appointmentService;
    private final DoctorService doctorService;

    public BillingService(DataStore<Bill> billStore, AppointmentService appointmentService,
                          DoctorService doctorService) {
        if (billStore == null || appointmentService == null || doctorService == null)
            throw new IllegalArgumentException("Bill store, AppointmentService and DoctorService are required.");
        this.billStore = billStore;
        this.appointmentService = appointmentService;
        this.doctorService = doctorService;
    }

    public Bill generateBillForAppointment(int appointmentId, BigDecimal discountAmount) {
        return generateBillForAppointment(appointmentId, DEFAULT_TAX_RATE, discountAmount,
                BillFactory.BillType.CONSULTATION);
    }

    public Bill generateBillForAppointment(int appointmentId, double discountAmount) {
        return generateBillForAppointment(appointmentId, BigDecimal.valueOf(discountAmount));
    }

    public Bill generateBillForAppointment(int appointmentId, BigDecimal taxRate,
                                           BigDecimal discountAmount, BillFactory.BillType type) {
        Validator.requirePositiveOrZero(taxRate, "Tax rate");
        Validator.requirePositiveOrZero(discountAmount, "Discount amount");
        Appointment appointment = appointmentService.getAppointmentById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED
                && appointment.getStatus() != AppointmentStatus.COMPLETED)
            throw new IllegalStateException("Confirm the appointment before generating a bill.");
        if (findByAppointmentId(appointmentId).isPresent())
            throw new IllegalStateException("A bill already exists for appointment " + appointmentId);
        Doctor doctor = doctorService.getDoctorById(appointment.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found for appointment."));
        if (doctor.getConsultationFee() == null)
            throw new IllegalArgumentException("Doctor consultation fee is not configured.");
        Validator.requirePositiveOrZero(doctor.getConsultationFee(), "Consultation fee");
        Bill bill = BillFactory.create(type, IdGenerator.getInstance().nextBillId(), appointmentId,
                doctor.getConsultationFee(), taxRate, discountAmount);
        billStore.save(bill.getId(), bill);
        return bill;
    }

    public Bill generateBillForAppointment(int appointmentId, BigDecimal taxRate,
                                           BigDecimal discountAmount) {
        return generateBillForAppointment(appointmentId, taxRate, discountAmount,
                BillFactory.BillType.CONSULTATION);
    }

    public Bill createManualBill(int appointmentId, BigDecimal baseAmount,
                                 BigDecimal taxRate, BigDecimal discountAmount) {
        Validator.requirePositiveOrZero(baseAmount, "Base amount");
        Bill bill = BillFactory.create(BillFactory.BillType.CONSULTATION,
                IdGenerator.getInstance().nextBillId(), appointmentId,
                baseAmount, taxRate, discountAmount);
        billStore.save(bill.getId(), bill);
        return bill;
    }

    public Optional<Bill> findById(int billId) { return billStore.findById(billId); }
    public Optional<Bill> findByAppointmentId(int appointmentId) {
        return billStore.findFirst(b -> b.getAppointmentId() == appointmentId);
    }
    public List<Bill> getAllBills() { return billStore.findAll(); }
    public List<Bill> getUnpaidBills() { return billStore.filter(b -> !b.isPaid()); }

    public boolean markBillPaid(int billId) {
        Optional<Bill> bill = findById(billId);
        if (bill.isEmpty()) return false;
        bill.get().markPaid();
        return true;
    }

    public Optional<BillSummary> getBillSummary(int billId) { return findById(billId).map(Bill::generateBill); }
    public List<BillSummary> getAllBillSummaries() { return billStore.findAll().stream().map(Bill::generateBill).toList(); }
    public BigDecimal getTotalRevenue() {
        return billStore.findAll().stream().filter(Bill::isPaid)
                .map(Bill::calculateBillAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public BigDecimal getTotalPendingAmount() {
        return billStore.findAll().stream().filter(b -> !b.isPaid())
                .map(Bill::calculateBillAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
