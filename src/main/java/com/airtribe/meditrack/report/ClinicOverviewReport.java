package com.airtribe.meditrack.report;

import java.math.BigDecimal;
import java.util.Map;
import java.util.TreeMap;

/** Concrete report whose body is supplied to the ReportTemplate algorithm. */
public final class ClinicOverviewReport extends ReportTemplate {
    private final int doctorCount;
    private final int patientCount;
    private final int appointmentCount;
    private final double averagePatientAge;
    private final BigDecimal averageDoctorFee;
    private final Map<Integer, Long> appointmentsPerDoctor;

    public ClinicOverviewReport(int doctorCount, int patientCount, int appointmentCount,
                                double averagePatientAge, BigDecimal averageDoctorFee,
                                Map<Integer, Long> appointmentsPerDoctor) {
        this.doctorCount = doctorCount;
        this.patientCount = patientCount;
        this.appointmentCount = appointmentCount;
        this.averagePatientAge = averagePatientAge;
        this.averageDoctorFee = averageDoctorFee == null ? BigDecimal.ZERO : averageDoctorFee;
        this.appointmentsPerDoctor = appointmentsPerDoctor == null
                ? Map.of() : Map.copyOf(new TreeMap<>(appointmentsPerDoctor));
    }

    @Override
    protected String reportTitle() { return "MediTrack Clinic Overview"; }

    @Override
    protected void appendBody(StringBuilder output) {
        output.append("Doctors: ").append(doctorCount).append(System.lineSeparator());
        output.append("Patients: ").append(patientCount).append(System.lineSeparator());
        output.append("Appointments: ").append(appointmentCount).append(System.lineSeparator());
        output.append(String.format("Average patient age: %.1f%n", averagePatientAge));
        output.append("Average doctor fee: ₹").append(averageDoctorFee.toPlainString())
                .append(System.lineSeparator());
        output.append("Appointments per doctor: ").append(appointmentsPerDoctor)
                .append(System.lineSeparator());
    }
}
