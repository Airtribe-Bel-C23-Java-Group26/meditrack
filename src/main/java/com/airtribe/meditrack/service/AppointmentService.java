package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.AppointmentStatus;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.event.AppointmentListener;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.CSVUtil;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Timer;
import java.util.stream.Collectors;

/** Appointment lifecycle, availability checks, observer notifications and CSV persistence. */
public class AppointmentService {
    private static final String CSV_HEADER = "id,patientId,doctorId,appointmentDateTime,endTime,status,reason";

    private final DataStore<Appointment> appointmentStore;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final List<AppointmentListener> listeners = new CopyOnWriteArrayList<>();
    private final List<Timer> reminderTimers = new CopyOnWriteArrayList<>();

    public AppointmentService(DataStore<Appointment> appointmentStore,
                              PatientService patientService, DoctorService doctorService) {
        if (appointmentStore == null || patientService == null || doctorService == null)
            throw new IllegalArgumentException("Appointment store, PatientService and DoctorService are required.");
        this.appointmentStore = appointmentStore;
        this.patientService = patientService;
        this.doctorService = doctorService;
    }

    public synchronized Appointment createAppointment(int patientId, int doctorId,
                                                       LocalDateTime slot, String reason) {
        return createAppointment(patientId, doctorId, slot,
                slot == null ? null : slot.plusMinutes(Constants.DEFAULT_APPOINTMENT_MINUTES), reason);
    }

    public synchronized Appointment createAppointment(int patientId, int doctorId,
                                                       LocalDateTime slot, LocalDateTime endTime, String reason) {
        if (slot == null || !DateUtil.isFutureDateTime(slot))
            throw new InvalidDataException("Appointment must be scheduled for a future date and time.");
        Validator.requireValidTimeRange(slot, endTime);
        Patient patient = patientService.getPatientById(patientId)
                .orElseThrow(() -> new InvalidDataException("Patient not found: " + patientId));
        Doctor doctor = doctorService.getDoctorById(doctorId)
                .orElseThrow(() -> new InvalidDataException("Doctor not found: " + doctorId));
        if (!doctor.isAvailable()) throw new InvalidDataException("Doctor is currently unavailable.");
        List<LocalDateTime> offeredSlots = doctor.getAvailableSlots();
        if (!offeredSlots.isEmpty() && !offeredSlots.contains(slot))
            throw new InvalidDataException("Doctor has not offered the requested appointment slot.");

        LocalDateTime end = endTime;
        if (hasConflictForDoctor(doctorId, slot, end))
            throw new InvalidDataException("Doctor already has an active appointment in this time window.");
        if (hasConflictForPatient(patientId, slot, end))
            throw new InvalidDataException("Patient already has an active appointment in this time window.");

        Appointment appointment = new Appointment(IdGenerator.getInstance().nextAppointmentId(),
                patient, doctor, slot, end, reason);
        appointmentStore.save(appointment.getId(), appointment);
        notifyListeners("CREATED", appointment);
        return appointment;
    }

    /** Compatibility alias matching the original module implementation. */
    public Appointment bookAppointment(String patientId, String doctorId,
                                       LocalDateTime startTime, LocalDateTime endTime, String reason) {
        int pId = parseId(patientId, "Patient ID");
        int dId = parseId(doctorId, "Doctor ID");
        return createAppointment(pId, dId, startTime, endTime, reason);
    }

    public Optional<Appointment> getAppointmentById(int id) { return appointmentStore.findById(id); }
    public Optional<Appointment> findById(int id) { return getAppointmentById(id); }
    public List<Appointment> getAllAppointments() {
        return appointmentStore.findAll().stream()
                .sorted(Comparator.comparing(Appointment::getAppointmentDateTime)).toList();
    }
    public List<Appointment> findByPatientId(int patientId) {
        return appointmentStore.filter(a -> a.getPatientId() == patientId);
    }
    public List<Appointment> findByDoctorId(int doctorId) {
        return appointmentStore.filter(a -> a.getDoctorId() == doctorId);
    }
    public List<Appointment> findByDate(LocalDate date) {
        if (date == null) return List.of();
        return appointmentStore.filter(a -> a.getAppointmentDateTime().toLocalDate().equals(date));
    }
    public List<Appointment> findByStatus(AppointmentStatus status) {
        return status == null ? List.of() : appointmentStore.filter(a -> a.getStatus() == status);
    }

    public Appointment confirmAppointment(int appointmentId) {
        Appointment appointment = requireAppointment(appointmentId);
        appointment.confirm();
        notifyListeners("CONFIRMED", appointment);
        return appointment;
    }

    public Appointment cancelAppointment(int appointmentId) {
        Appointment appointment = requireAppointment(appointmentId);
        appointment.cancel();
        notifyListeners("CANCELLED", appointment);
        return appointment;
    }

    public boolean completeAppointment(int appointmentId) {
        Appointment appointment = requireAppointment(appointmentId);
        appointment.complete();
        notifyListeners("COMPLETED", appointment);
        return true;
    }

    public boolean hasActiveAppointmentsForPatient(int patientId) {
        return appointmentStore.filter(a -> a.getPatientId() == patientId
                && a.getStatus() != AppointmentStatus.CANCELLED
                && a.getStatus() != AppointmentStatus.COMPLETED).size() > 0;
    }

    public boolean hasActiveAppointmentsForDoctor(int doctorId) {
        return appointmentStore.filter(a -> a.getDoctorId() == doctorId
                && a.getStatus() != AppointmentStatus.CANCELLED
                && a.getStatus() != AppointmentStatus.COMPLETED).size() > 0;
    }

    public void addListener(AppointmentListener listener) {
        if (listener != null) listeners.add(listener);
    }
    public void removeListener(AppointmentListener listener) { listeners.remove(listener); }

    /** Schedules a one-shot in-memory reminder; returned Timer can be cancelled by the caller. */
    public Timer scheduleReminder(int appointmentId, long delayMillis) {
        if (delayMillis < 0) throw new IllegalArgumentException("Reminder delay cannot be negative.");
        Appointment appointment = requireAppointment(appointmentId);
        Timer timer = new Timer("MediTrack-reminder-" + appointmentId, true);
        timer.schedule(new com.airtribe.meditrack.event.AppointmentReminderTask(
                appointment, (event, snapshot) -> notifyListeners(event, snapshot)), delayMillis);
        reminderTimers.add(timer);
        return timer;
    }

    public void cancelReminders() {
        reminderTimers.forEach(Timer::cancel);
        reminderTimers.clear();
    }

    public List<LocalDateTime> suggestAvailableSlots(int doctorId, LocalDate date) {
        Doctor doctor = doctorService.getDoctorById(doctorId)
                .orElseThrow(() -> new InvalidDataException("Doctor not found: " + doctorId));
        return doctor.getAvailableSlots().stream()
                .filter(slot -> date == null || slot.toLocalDate().equals(date))
                .filter(slot -> DateUtil.isFutureDateTime(slot))
                .filter(slot -> !hasConflictForDoctor(doctorId, slot,
                        slot.plusMinutes(Constants.DEFAULT_APPOINTMENT_MINUTES)))
                .toList();
    }

    public synchronized void saveToCsv(Path path) {
        List<String> lines = new ArrayList<>();
        lines.add(CSV_HEADER);
        for (Appointment a : appointmentStore.findAll()) {
            lines.add(String.join(",", String.valueOf(a.getId()), String.valueOf(a.getPatientId()),
                    String.valueOf(a.getDoctorId()), a.getAppointmentDateTime().toString(),
                    a.getEndTime().toString(), a.getStatus().name(), CSVUtil.safeField(a.getReason())));
        }
        try { CSVUtil.writeLines(path, lines); }
        catch (IOException ex) { throw new InvalidDataException("Unable to save appointments to " + path, ex); }
    }

    public synchronized void loadFromCsv(Path path) {
        List<String> lines;
        try { lines = CSVUtil.readLines(path); }
        catch (IOException ex) { throw new InvalidDataException("Unable to read appointments from " + path, ex); }
        List<Appointment> parsedAppointments = new ArrayList<>();
        for (int row = 0; row < lines.size(); row++) {
            String line = lines.get(row);
            if (row == 0 && line.toLowerCase().startsWith("id,")) continue;
            if (line.isBlank()) continue;
            String[] c = CSVUtil.splitRow(line);
            if (c.length != 7) throw new InvalidDataException("Malformed appointment CSV row " + (row + 1));
            try {
                int id = Integer.parseInt(c[0]);
                Patient patient = patientService.getPatientById(Integer.parseInt(c[1]))
                        .orElseThrow(() -> new InvalidDataException("Patient reference missing in appointment CSV."));
                Doctor doctor = doctorService.getDoctorById(Integer.parseInt(c[2]))
                        .orElseThrow(() -> new InvalidDataException("Doctor reference missing in appointment CSV."));
                Appointment a = new Appointment(id, patient, doctor, LocalDateTime.parse(c[3]),
                        LocalDateTime.parse(c[4]), c[6]);
                AppointmentStatus status = AppointmentStatus.valueOf(c[5]);
                if (status == AppointmentStatus.CONFIRMED) a.confirm();
                if (status == AppointmentStatus.CANCELLED) a.cancel();
                if (status == AppointmentStatus.COMPLETED) { a.confirm(); a.complete(); }
                parsedAppointments.add(a);
            } catch (RuntimeException ex) {
                throw new InvalidDataException("Invalid appointment CSV row " + (row + 1) + ": " + ex.getMessage(), ex);
            }
        }
        for (Appointment appointment : parsedAppointments) {
            if (!appointmentStore.containsId(appointment.getId()))
                appointmentStore.save(appointment.getId(), appointment);
            IdGenerator.getInstance().ensureNextAppointmentId(appointment.getId() + 1);
        }
    }

    public MapAnalytics appointmentsPerDoctor() {
        var counts = appointmentStore.findAll().stream()
                .collect(Collectors.groupingBy(Appointment::getDoctorId, Collectors.counting()));
        return new MapAnalytics(counts);
    }

    private Appointment requireAppointment(int id) {
        return getAppointmentById(id).orElseThrow(() -> new AppointmentNotFoundException("Appointment not found: " + id));
    }

    private boolean hasConflictForDoctor(int doctorId, LocalDateTime start, LocalDateTime end) {
        return appointmentStore.findAll().stream()
                .filter(a -> a.getDoctorId() == doctorId && a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.COMPLETED)
                .anyMatch(a -> start.isBefore(a.getEndTime()) && end.isAfter(a.getAppointmentDateTime()));
    }

    private boolean hasConflictForPatient(int patientId, LocalDateTime start, LocalDateTime end) {
        return appointmentStore.findAll().stream()
                .filter(a -> a.getPatientId() == patientId && a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.COMPLETED)
                .anyMatch(a -> start.isBefore(a.getEndTime()) && end.isAfter(a.getAppointmentDateTime()));
    }

    private void notifyListeners(String event, Appointment appointment) {
        for (AppointmentListener listener : listeners) {
            try {
                listener.onAppointmentEvent(event, appointment.clone());
            } catch (RuntimeException listenerFailure) {
                // A notification failure must not undo a successfully saved appointment change.
                System.err.println("Appointment listener failed: " + listenerFailure.getMessage());
            }
        }
    }

    private static int parseId(String value, String label) {
        try { return Integer.parseInt(value); }
        catch (RuntimeException ex) { throw new InvalidDataException(label + " must be a number.", ex); }
    }

    public record MapAnalytics(java.util.Map<Integer, Long> appointmentCounts) { }
}
