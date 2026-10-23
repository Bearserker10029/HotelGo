package com.example.hotelgo.model;

/** Datos personales editables de quien tiene la sesión abierta en un rol. */
public class UserProfile {

    private final String firstName;
    private final String lastName;
    private final String email;
    private final String phone;
    private final String address;

    public UserProfile(String firstName, String lastName, String email, String phone, String address) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.address = address;
    }

    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }

    public String getFullName() {
        return (firstName + " " + lastName).trim();
    }
}
