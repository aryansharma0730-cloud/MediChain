package com.medichain.model;

public enum TransferStatus {
    PENDING("Queued for review and dispatch"),
    DISPATCHED("Approved and stock transit in progress"),
    COMPLETED("Stock successfully delivered and acknowledged"),
    REJECTED("Transfer rejected due to validation or stock deficit");

    private final String description;

    TransferStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
