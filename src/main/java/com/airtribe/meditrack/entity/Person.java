package com.airtribe.meditrack.entity;

/** Shared, encapsulated details for patients and doctors. */
public abstract class Person extends MedicalEntity {
    private String firstName;
    private String lastName;
    private int age;
    private String phone;
    private String email;
    private String address;

    protected Person(int id, String firstName, String lastName) {
        this(id, firstName, lastName, 0, null, null, null);
    }

    protected Person(int id, String firstName, String lastName, int age,
                     String phone, String email, String address) {
        super(id);
        this.firstName = firstName;
        this.lastName = lastName;
        this.age = age;
        this.phone = phone;
        this.email = email;
        this.address = address;
    }

    protected Person(Person source) {
        this(source.getId(), source.firstName, source.lastName, source.age,
                source.phone, source.email, source.address);
    }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getName() {
        return ((firstName == null ? "" : firstName) + " "
                + (lastName == null ? "" : lastName)).trim();
    }
}
