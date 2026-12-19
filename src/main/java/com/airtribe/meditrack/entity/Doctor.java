package com.airtribe.meditrack.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Doctor extends Person {
    private int age;
    private String phone;
    private String email;
    private String address;
    private Specialization specialization;
    private String qualification;
    private int yearsOfExperience;
    private BigDecimal consultationFee;
    private List<LocalDateTime> availableSlots =  new ArrayList<>();

    public Doctor(int id, String firstName, String lastName) {
        super(id, firstName, lastName);
    }

    public Doctor(int id, String firstName, String lastName, int age, String phone, String email,
                  String address, Specialization specialization,
                  String qualification, int yearsOfExperience,
                  BigDecimal consultationFee) {
        super(id, firstName, lastName);
        this.age = age;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.specialization = specialization;
        this.qualification = qualification;
        this.yearsOfExperience = yearsOfExperience;
        this.consultationFee = consultationFee;
    }

    //#region Getters and Setters
    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Specialization getSpecialization() {
        return specialization;
    }

    public void setSpecialization(Specialization specialization) {
        this.specialization = specialization;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public int getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(int yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.consultationFee = consultationFee;
    }

    public List<LocalDateTime> getAvailableSlots() {
        return availableSlots;
    }

    public void setAvailableSlots(List<LocalDateTime> availableSlots) {
        this.availableSlots = availableSlots;
    }

    //#endregion

    @Override
    public String getDisplayName() {
        return "Dr. " + getFirstName() + " " + getLastName();
    }
}
