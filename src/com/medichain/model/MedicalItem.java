package com.medichain.model;

public abstract class MedicalItem {
    protected String itemCode;
    protected String itemName;
    protected String manufacturer;
    protected double basePrice;

    public MedicalItem(String itemCode, String itemName, String manufacturer, double basePrice) {
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.manufacturer = manufacturer;
        this.basePrice = basePrice;
    }

    public abstract double calculateStorageRisk();

    public abstract String getStorageInstructions();

    public String getItemCode() {
        return itemCode;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) - $%.2f", itemCode, itemName, manufacturer, basePrice);
    }
}
