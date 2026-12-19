package com.airtribe.meditrack.event;

import com.airtribe.meditrack.entity.Appointment;

public interface AppointmentListener {
    void onAppointmentEvent(String eventType, Appointment appointment);
}
