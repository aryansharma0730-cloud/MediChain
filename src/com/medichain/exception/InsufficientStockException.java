package com.medichain.exception;

public class InsufficientStockException extends RuntimeException {
    private final String batchCode;
    private final int requested;
    private final int available;

    public InsufficientStockException(String batchCode, int requested, int available) {
        super(String.format("Insufficient stock for batch [%s]: Requested %d units, but only %d available.",
                batchCode, requested, available));
        this.batchCode = batchCode;
        this.requested = requested;
        this.available = available;
    }

    public InsufficientStockException(String message) {
        super(message);
        this.batchCode = "UNKNOWN";
        this.requested = 0;
        this.available = 0;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public int getRequested() {
        return requested;
    }

    public int getAvailable() {
        return available;
    }
}
