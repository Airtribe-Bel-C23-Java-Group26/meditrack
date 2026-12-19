package com.airtribe.meditrack.event;

import com.airtribe.meditrack.entity.Appointment;

import java.util.TimerTask;

/** Small in-memory TimerTask demonstration; not a durable production scheduler. */
public class AppointmentReminderTask extends TimerTask {
    private final Appointment appointment;
    private final AppointmentListener listener;

    public AppointmentReminderTask(Appointment appointment, AppointmentListener listener) {
        this.appointment = appointment.clone();
        this.listener = listener;
    }

    @Override
    public void run() {
        listener.onAppointmentEvent("REMINDER", appointment);
    }
}
