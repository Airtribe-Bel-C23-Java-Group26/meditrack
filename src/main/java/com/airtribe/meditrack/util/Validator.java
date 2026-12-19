package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Central validation rules shared by entity services. */
public final class Validator {
    private Validator() { }

    public static void requireNotBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) throw new InvalidDataException(fieldName + " is required.");
    }

    public static void requireNonNegative(int value, String fieldName) {
        if (value < 0) throw new InvalidDataException(fieldName + " cannot be negative.");
    }

    public static void requireValidPhone(String phone) {
        if (phone == null || !phone.matches("[+0-9() .-]{7,20}"))
            throw new InvalidDataException("Phone number is invalid.");
    }

    public static void requireValidEmail(String email) {
        if (email != null && !email.isBlank()
                && !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new InvalidDataException("Email address is invalid.");
    }

    public static void requirePositiveOrZero(BigDecimal amount, String fieldName) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0)
            throw new InvalidDataException(fieldName + " must be zero or greater.");
    }

    public static void requirePositive(double amount, String fieldName) {
        if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount))
            throw new InvalidDataException(fieldName + " must be greater than zero.");
    }

    public static void requireValidTimeRange(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null || !end.isAfter(start))
            throw new InvalidDataException("Appointment end time must be after start time.");
    }
}
