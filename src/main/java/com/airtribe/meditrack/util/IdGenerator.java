package com.airtribe.meditrack.util;

import java.util.concurrent.atomic.AtomicInteger;

/** Eager Singleton ID generator with independent AtomicInteger sequences. */
public final class IdGenerator {
    private static final IdGenerator INSTANCE = new IdGenerator();
    private final AtomicInteger patient = new AtomicInteger(1);
    private final AtomicInteger doctor = new AtomicInteger(1);
    private final AtomicInteger appointment = new AtomicInteger(1);
    private final AtomicInteger bill = new AtomicInteger(1);

    private IdGenerator() { }
    public static IdGenerator getInstance() { return INSTANCE; }
    public int nextPatientId() { return patient.getAndIncrement(); }
    public int nextDoctorId() { return doctor.getAndIncrement(); }
    public int nextAppointmentId() { return appointment.getAndIncrement(); }
    public int nextBillId() { return bill.getAndIncrement(); }
    public void ensureNextPatientId(int next) { patient.accumulateAndGet(next, Math::max); }
    public void ensureNextDoctorId(int next) { doctor.accumulateAndGet(next, Math::max); }
    public void ensureNextAppointmentId(int next) { appointment.accumulateAndGet(next, Math::max); }
    public void ensureNextBillId(int next) { bill.accumulateAndGet(next, Math::max); }
}
