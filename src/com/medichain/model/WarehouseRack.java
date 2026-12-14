package com.medichain.model;

public class WarehouseRack {
    public static final int ROWS = 4;
    public static final int COLS = 6;

    private final MedicineBatch[][] warehouseRack;

    public WarehouseRack() {
        this.warehouseRack = new MedicineBatch[ROWS][COLS];
    }

    public boolean assignBatch(MedicineBatch batch, int aisle, int shelf) {
        if (!isValidCoordinate(aisle, shelf)) {
            return false;
        }
        if (warehouseRack[aisle][shelf] != null) {
            return false;
        }
        warehouseRack[aisle][shelf] = batch;
        return true;
    }

    public int[] locateBatch(String batchCode) {
        if (batchCode == null) return null;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                MedicineBatch b = warehouseRack[r][c];
                if (b != null && batchCode.equalsIgnoreCase(b.getBatchCode())) {
                    return new int[] { r, c };
                }
            }
        }
        return null;
    }

    public MedicineBatch getBatchAt(int aisle, int shelf) {
        if (isValidCoordinate(aisle, shelf)) {
            return warehouseRack[aisle][shelf];
        }
        return null;
    }

    public MedicineBatch removeBatch(int aisle, int shelf) {
        if (isValidCoordinate(aisle, shelf)) {
            MedicineBatch existing = warehouseRack[aisle][shelf];
            warehouseRack[aisle][shelf] = null;
            return existing;
        }
        return null;
    }

    public boolean isValidCoordinate(int aisle, int shelf) {
        return aisle >= 0 && aisle < ROWS && shelf >= 0 && shelf < COLS;
    }

    public void displayRackOccupancy() {
        System.out.println("\n+---------------------------------------------------------------------------------------------------------+");
        System.out.println("|                                   PHARMACY WAREHOUSE STORAGE RACK                                       |");
        System.out.println("+---------------------------------------------------------------------------------------------------------+");

        System.out.printf("| %-10s |", "Aisle");
        for (int c = 0; c < COLS; c++) {
            System.out.printf(" %-13s |", "Shelf " + (c + 1));
        }
        System.out.println();
        System.out.println("+------------+---------------+---------------+---------------+---------------+---------------+---------------+");

        for (int r = 0; r < ROWS; r++) {
            System.out.printf("| Aisle %-4d |", (r + 1));
            for (int c = 0; c < COLS; c++) {
                MedicineBatch b = warehouseRack[r][c];
                if (b != null) {

                    String label = b.getBatchCode() + " (" + b.getQuantity() + ")";
                    if (label.length() > 13) label = label.substring(0, 13);
                    System.out.printf(" %-13s |", label);
                } else {
                    System.out.printf(" %-13s |", "[VACANT]");
                }
            }
            System.out.println();
        }
        System.out.println("+------------+---------------+---------------+---------------+---------------+---------------+---------------+\n");
    }
}
