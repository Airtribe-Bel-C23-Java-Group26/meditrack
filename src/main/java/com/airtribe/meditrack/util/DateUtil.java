package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class DateUtil {
    public static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private DateUtil() { }

    public static LocalDate parseDate(String value) {
        try { return LocalDate.parse(value.trim()); }
        catch (RuntimeException ex) { throw new InvalidDataException("Date must use yyyy-MM-dd format.", ex); }
    }

    public static LocalDateTime parseDateTime(String value) {
        try {
            String input = value.trim();
            try { return LocalDateTime.parse(input); }
            catch (DateTimeParseException ignored) { return LocalDateTime.parse(input, DATE_TIME_FORMAT); }
        } catch (RuntimeException ex) {
            throw new InvalidDataException("Date/time must use yyyy-MM-dd HH:mm format.", ex);
        }
    }

    public static int calculateAge(LocalDate dateOfBirth, LocalDate onDate) {
        if (dateOfBirth == null || onDate == null || dateOfBirth.isAfter(onDate))
            throw new InvalidDataException("Date of birth must not be in the future.");
        return Period.between(dateOfBirth, onDate).getYears();
    }

    public static boolean isFutureDateTime(LocalDateTime value) {
        return value != null && value.isAfter(LocalDateTime.now());
    }

    public static String formatDateTime(LocalDateTime value) {
        return value == null ? "N/A" : value.format(DATE_TIME_FORMAT);
    }

    public static String formatTime(java.time.LocalTime value) {
        return value == null ? "N/A" : value.toString();
    }
}
