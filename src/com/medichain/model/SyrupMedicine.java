package com.medichain.model;

public class SyrupMedicine extends MedicalItem implements Redistributable {
    private double volumeMl;
    private boolean requiresShaking;

    public SyrupMedicine(String itemCode, String itemName, String manufacturer, double basePrice,
                         double volumeMl, boolean requiresShaking) {
        super(itemCode, itemName, manufacturer, basePrice);
        this.volumeMl = volumeMl;
        this.requiresShaking = requiresShaking;
    }

    @Override
    public double calculateStorageRisk() {

        return 5.0;
    }

    @Override
    public String getStorageInstructions() {
        return requiresShaking
                ? "Suspension: Store below 25°C. Do not freeze. Shake vigorously prior to dispensing."
                : "Solution: Store in dark bottle away from direct sunlight at 20°C - 25°C.";
    }

    @Override
    public boolean isEligibleForTransfer() {

        return true;
    }

    @Override
    public double calculateTransferDiscount() {

        return 0.20;
    }

    public double getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(double volumeMl) {
        this.volumeMl = volumeMl;
    }

    public boolean isRequiresShaking() {
        return requiresShaking;
    }

    public void setRequiresShaking(boolean requiresShaking) {
        this.requiresShaking = requiresShaking;
    }

    @Override
    public String toString() {
        return super.toString() + String.format(" [Syrup: %.0f mL, ShakeRequired: %b]",
                volumeMl, requiresShaking);
    }
}
