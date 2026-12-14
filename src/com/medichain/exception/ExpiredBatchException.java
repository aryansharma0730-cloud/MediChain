package com.medichain.exception;

import java.time.LocalDate;

public class ExpiredBatchException extends Exception {
    private final String batchCode;
    private final LocalDate expiryDate;

    public ExpiredBatchException(String batchCode, LocalDate expiryDate) {
        super(String.format("Batch [%s] expired on %s. Operation rejected for patient safety.",
                batchCode, expiryDate));
        this.batchCode = batchCode;
        this.expiryDate = expiryDate;
    }

    public ExpiredBatchException(String message) {
        super(message);
        this.batchCode = "UNKNOWN";
        this.expiryDate = LocalDate.now();
    }

    public String getBatchCode() {
        return batchCode;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
