package com.airtribe.meditrack.interfaces;

public interface Payable {

    double calculateBillAmount();
    default String formatCurrency(double amount){
        return String.format("₹%.2f",amount);
    }
}
