package com.airtribe.meditrack.constants;

import java.math.BigDecimal;
import java.nio.file.Path;
import com.airtribe.meditrack.util.AppConfig;

/** Application-wide configuration initialized once by the class loader. */
public final class Constants {
    public static final String APP_NAME = "MediTrack";
    public static final int DEFAULT_APPOINTMENT_MINUTES = 30;
    public static final BigDecimal DEFAULT_TAX_RATE = new BigDecimal("0.18");
    public static final Path DATA_DIRECTORY;
    public static final Path DOCTORS_FILE;
    public static final Path PATIENTS_FILE;
    public static final Path APPOINTMENTS_FILE;

    static {
        DATA_DIRECTORY = AppConfig.getInstance().getDataDirectory();
        DOCTORS_FILE = AppConfig.getInstance().resolveDataFile("doctors.csv");
        PATIENTS_FILE = AppConfig.getInstance().resolveDataFile("patients.csv");
        APPOINTMENTS_FILE = AppConfig.getInstance().resolveDataFile("appointments.csv");
    }

    private Constants() { }
}
