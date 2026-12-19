package com.airtribe.meditrack.event;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.util.DateUtil;

public class ConsoleAppointmentListener implements AppointmentListener {
    @Override
    public void onAppointmentEvent(String eventType, Appointment appointment) {
        // Use identifiers and schedule only; avoid printing patient notes or contact details.
        System.out.printf("[APPOINTMENT EVENT] %s | appointmentId=%d | patientId=%d | doctorId=%d | %s | status=%s%n",
                eventType, appointment.getId(), appointment.getPatientId(), appointment.getDoctorId(),
                DateUtil.formatDateTime(appointment.getAppointmentDateTime()), appointment.getStatus());
    }
}
