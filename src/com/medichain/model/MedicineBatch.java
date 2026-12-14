package com.medichain.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class MedicineBatch implements Comparable<MedicineBatch> {

    public static int totalBatchesCreated = 0;

    private String batchCode;
    private MedicalItem item;
    private int pharmacyId;
    private int quantity;
    private LocalDate manufacturingDate;
    private LocalDate expiryDate;
    private double purchaseCost;
    private Integer aisle;
    private Integer shelf;

    public MedicineBatch(String batchCode, MedicalItem item, int pharmacyId, int quantity,
                         LocalDate manufacturingDate, LocalDate expiryDate, double purchaseCost) {
        this.batchCode = batchCode;
        this.item = item;
        this.pharmacyId = pharmacyId;
        this.quantity = quantity;
        this.manufacturingDate = manufacturingDate;
        this.expiryDate = expiryDate;
        this.purchaseCost = purchaseCost;
        incrementBatchCounter();
    }

    public MedicineBatch(String batchCode, MedicalItem item, int pharmacyId, int quantity,
                         LocalDate manufacturingDate, LocalDate expiryDate) {
        this(batchCode, item, pharmacyId, quantity, manufacturingDate, expiryDate,
             item != null ? item.getBasePrice() : 0.0);
    }

    public MedicineBatch(String batchCode, MedicalItem item, int pharmacyId, int quantity, LocalDate expiryDate) {
        this(batchCode, item, pharmacyId, quantity,
             expiryDate != null ? expiryDate.minusYears(1) : LocalDate.now(),
             expiryDate,
             item != null ? item.getBasePrice() : 0.0);
    }

    private static synchronized void incrementBatchCounter() {
        totalBatchesCreated++;
    }

    public static int getTotalBatchesCreated() {
        return totalBatchesCreated;
    }

    public static boolean isCodePatternSyntactic(String code) {
        return code != null && code.startsWith("MED-") && code.contains("-B");
    }

    @Override
    public int compareTo(MedicineBatch other) {
        if (other == null) return 1;
        int dateCmp = this.expiryDate.compareTo(other.expiryDate);
        if (dateCmp != 0) {
            return dateCmp;
        }
        int codeCmp = this.batchCode.compareTo(other.batchCode);
        if (codeCmp != 0) {
            return codeCmp;
        }
        return Integer.compare(this.pharmacyId, other.pharmacyId);
    }

    public boolean isExpired() {
        return LocalDate.now().isAfter(this.expiryDate);
    }

    public long getDaysUntilExpiry() {
        return ChronoUnit.DAYS.between(LocalDate.now(), this.expiryDate);
    }

    public synchronized void reduceStock(int amount) {
        this.quantity -= amount;
    }

    public synchronized void addStock(int amount) {
        this.quantity += amount;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public MedicalItem getItem() {
        return item;
    }

    public void setItem(MedicalItem item) {
        this.item = item;
    }

    public int getPharmacyId() {
        return pharmacyId;
    }

    public void setPharmacyId(int pharmacyId) {
        this.pharmacyId = pharmacyId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public LocalDate getManufacturingDate() {
        return manufacturingDate;
    }

    public void setManufacturingDate(LocalDate manufacturingDate) {
        this.manufacturingDate = manufacturingDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public double getPurchaseCost() {
        return purchaseCost;
    }

    public void setPurchaseCost(double purchaseCost) {
        this.purchaseCost = purchaseCost;
    }

    public Integer getAisle() {
        return aisle;
    }

    public void setAisle(Integer aisle) {
        this.aisle = aisle;
    }

    public Integer getShelf() {
        return shelf;
    }

    public void setShelf(Integer shelf) {
        this.shelf = shelf;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MedicineBatch)) return false;
        MedicineBatch that = (MedicineBatch) o;
        return pharmacyId == that.pharmacyId && Objects.equals(batchCode, that.batchCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(batchCode, pharmacyId);
    }

    @Override
    public String toString() {
        return String.format("Batch[%s | Item: %s | Qty: %d | Exp: %s | Pharm: %d]",
                batchCode, item != null ? item.getItemName() : "N/A", quantity, expiryDate, pharmacyId);
    }
}
