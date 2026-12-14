package com.medichain.model;

public class TabletMedicine extends MedicalItem implements Redistributable {
    private int tabletsPerStrip;
    private boolean moistureSensitive;

    public TabletMedicine(String itemCode, String itemName, String manufacturer, double basePrice,
                          int tabletsPerStrip, boolean moistureSensitive) {
        super(itemCode, itemName, manufacturer, basePrice);
        this.tabletsPerStrip = tabletsPerStrip;
        this.moistureSensitive = moistureSensitive;
    }

    @Override
    public double calculateStorageRisk() {

        return moistureSensitive ? 4.5 : 1.5;
    }

    @Override
    public String getStorageInstructions() {
        return moistureSensitive
                ? "Store below 25°C in original blister pack with desiccant. Protect from humidity."
                : "Store at controlled room temperature 15°C - 30°C in dry location.";
    }

    @Override
    public boolean isEligibleForTransfer() {

        return true;
    }

    @Override
    public double calculateTransferDiscount() {

        return 0.15;
    }

    public int getTabletsPerStrip() {
        return tabletsPerStrip;
    }

    public void setTabletsPerStrip(int tabletsPerStrip) {
        this.tabletsPerStrip = tabletsPerStrip;
    }

    public boolean isMoistureSensitive() {
        return moistureSensitive;
    }

    public void setMoistureSensitive(boolean moistureSensitive) {
        this.moistureSensitive = moistureSensitive;
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" [Tablets: %d/strip, MoistureSensitive: %b]",
                tabletsPerStrip, moistureSensitive);
    }
}
