package com.airtribe.meditrack.interfaces;

import java.math.BigDecimal;
import java.math.RoundingMode;

public interface Payable {
    BigDecimal calculateBillAmount();

    default String formatCurrency(BigDecimal amount) {
        return "₹" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
