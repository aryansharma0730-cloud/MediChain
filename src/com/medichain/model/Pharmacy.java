package com.medichain.model;

import java.util.Objects;

public class Pharmacy {
    private int id;
    private String name;
    private String licenseNumber;
    private String city;
    private String contactNumber;

    public Pharmacy(int id, String name, String licenseNumber, String city, String contactNumber) {
        this.id = id;
        this.name = name;
        this.licenseNumber = licenseNumber;
        this.city = city;
        this.contactNumber = contactNumber;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pharmacy)) return false;
        Pharmacy pharmacy = (Pharmacy) o;
        return id == pharmacy.id || Objects.equals(licenseNumber, pharmacy.licenseNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, licenseNumber);
    }

    @Override
    public String toString() {
        return String.format("[ID: %d] %s (%s, Lic: %s)", id, name, city, licenseNumber);
    }
}
