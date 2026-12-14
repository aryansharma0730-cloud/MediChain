package com.medichain.model;

public class ColdChainVaccine extends MedicalItem {
    private double minTempCelsius;
    private double maxTempCelsius;

    public ColdChainVaccine(String itemCode, String itemName, String manufacturer, double basePrice,
                            double minTempCelsius, double maxTempCelsius) {
        super(itemCode, itemName, manufacturer, basePrice);
        this.minTempCelsius = minTempCelsius;
        this.maxTempCelsius = maxTempCelsius;
    }

    @Override
    public double calculateStorageRisk() {

        return 9.5;
    }

    @Override
    public String getStorageInstructions() {
        return String.format("STRICT COLD CHAIN: Maintain refrigerated between %.1f°C and %.1f°C. " +
                "Continuous thermal logging required. DO NOT FREEZE.", minTempCelsius, maxTempCelsius);
    }

    public double getMinTempCelsius() {
        return minTempCelsius;
    }

    public void setMinTempCelsius(double minTempCelsius) {
        this.minTempCelsius = minTempCelsius;
    }

    public double getMaxTempCelsius() {
        return maxTempCelsius;
    }

    public void setMaxTempCelsius(double maxTempCelsius) {
        this.maxTempCelsius = maxTempCelsius;
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" [ColdChain: %.1f°C to %.1f°C]",
                minTempCelsius, maxTempCelsius);
    }
}
