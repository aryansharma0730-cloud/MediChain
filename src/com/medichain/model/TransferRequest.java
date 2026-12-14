package com.medichain.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TransferRequest {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private int requestId;
    private int fromPharmacyId;
    private int toPharmacyId;
    private String batchCode;
    private int quantity;
    private TransferUrgency urgency;
    private TransferStatus status;
    private LocalDateTime requestedAt;
    private String remarks;

    public TransferRequest(int requestId, int fromPharmacyId, int toPharmacyId, String batchCode,
                           int quantity, TransferUrgency urgency, TransferStatus status,
                           LocalDateTime requestedAt, String remarks) {
        this.requestId = requestId;
        this.fromPharmacyId = fromPharmacyId;
        this.toPharmacyId = toPharmacyId;
        this.batchCode = batchCode;
        this.quantity = quantity;
        this.urgency = urgency;
        this.status = status;
        this.requestedAt = requestedAt != null ? requestedAt : LocalDateTime.now();
        this.remarks = remarks;
    }

    public TransferRequest(int requestId, int fromPharmacyId, int toPharmacyId, String batchCode,
                           int quantity, TransferUrgency urgency) {
        this(requestId, fromPharmacyId, toPharmacyId, batchCode, quantity, urgency,
             TransferStatus.PENDING, LocalDateTime.now(), "Awaiting dispatch coordinator");
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public int getFromPharmacyId() {
        return fromPharmacyId;
    }

    public void setFromPharmacyId(int fromPharmacyId) {
        this.fromPharmacyId = fromPharmacyId;
    }

    public int getToPharmacyId() {
        return toPharmacyId;
    }

    public void setToPharmacyId(int toPharmacyId) {
        this.toPharmacyId = toPharmacyId;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public TransferUrgency getUrgency() {
        return urgency;
    }

    public void setUrgency(TransferUrgency urgency) {
        this.urgency = urgency;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public void setStatus(TransferStatus status) {
        this.status = status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    @Override
    public String toString() {
        return String.format("TransferReq[#%d | %s -> %s | Batch: %s | Qty: %d | Urgency: %s | Status: %s]",
                requestId, fromPharmacyId, toPharmacyId, batchCode, quantity, urgency, status);
    }
}
