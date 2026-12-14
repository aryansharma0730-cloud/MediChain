package com.medichain.service;

import com.medichain.dao.BatchDAO;
import com.medichain.dao.TransferDAO;
import com.medichain.model.MedicineBatch;
import com.medichain.model.Pharmacy;
import com.medichain.model.Redistributable;
import com.medichain.model.TransferRequest;
import com.medichain.model.TransferStatus;
import com.medichain.util.AuditLogger;
import com.medichain.util.ConsoleReceiptBuilder;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class RedistributionService {
    private final InventoryService inventoryService;
    private final TransferDAO transferDAO = new TransferDAO();
    private final BatchDAO batchDAO = new BatchDAO();

    private final PriorityQueue<TransferRequest> priorityTransferQueue;

    public RedistributionService(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
        this.priorityTransferQueue = new PriorityQueue<>(10, Comparator.comparingInt(r -> r.getUrgency().getPriorityWeight()));
    }

    public List<TransferRecommendation> computeRedistributionRecommendations(int shortageThreshold) {
        List<TransferRecommendation> recommendations = new ArrayList<>();
        List<MedicineBatch> allBatches = inventoryService.getAllBatches();

        for (MedicineBatch donorBatch : allBatches) {
            if (donorBatch.getItem() instanceof Redistributable) {
                Redistributable red = (Redistributable) donorBatch.getItem();
                if (!red.isEligibleForTransfer() || donorBatch.isExpired() || donorBatch.getQuantity() <= shortageThreshold) {
                    continue;
                }

                int surplusQty = donorBatch.getQuantity() - shortageThreshold;

                for (Pharmacy recipient : inventoryService.getPharmacyRegistry().values()) {
                    if (recipient.getId() == donorBatch.getPharmacyId()) continue;

                    int recipientStock = 0;
                    for (MedicineBatch b : allBatches) {
                        if (b.getPharmacyId() == recipient.getId() &&
                            b.getItem() != null && donorBatch.getItem() != null &&
                            b.getItem().getItemCode().equalsIgnoreCase(donorBatch.getItem().getItemCode())) {
                            recipientStock += b.getQuantity();
                        }
                    }

                    if (recipientStock < shortageThreshold) {
                        int deficit = shortageThreshold - recipientStock;
                        int transferUnits = Math.min(surplusQty, deficit);
                        if (transferUnits > 0) {
                            recommendations.add(new TransferRecommendation(
                                    donorBatch,
                                    donorBatch.getPharmacyId(),
                                    recipient.getId(),
                                    transferUnits,
                                    deficit,
                                    red.calculateTransferDiscount()
                            ));
                        }
                    }
                }
            }
        }

        return recommendations;
    }

    public synchronized void enqueueTransferRequest(TransferRequest request) {
        if (request != null) {
            priorityTransferQueue.offer(request);
            inventoryService.recordTransferRequest(request);
            AuditLogger.log("DISPATCH_QUEUE", "ENQUEUED",
                    String.format("Enqueued Order #%d (Urgency: %s)", request.getRequestId(), request.getUrgency()));
        }
    }

    public synchronized TransferRequest pollNextTransfer() {
        return priorityTransferQueue.poll();
    }

    public synchronized boolean executeTransfer(TransferRequest request) {
        if (request == null) return false;

        MedicineBatch batch = inventoryService.findBatch(request.getBatchCode(), request.getFromPharmacyId())
                .orElseGet(() -> inventoryService.findBatchByCode(request.getBatchCode()).orElse(null));

        if (batch == null || batch.isExpired() || batch.getQuantity() < request.getQuantity()) {
            request.setStatus(TransferStatus.REJECTED);
            request.setRemarks("Insufficient available quantity or batch expired.");
            return false;
        }

        Pharmacy source = inventoryService.getPharmacyRegistry().get(request.getFromPharmacyId());
        Pharmacy dest = inventoryService.getPharmacyRegistry().get(request.getToPharmacyId());

        String deliveryRemarks = "Delivered and accepted at facility #" + request.getToPharmacyId();
        MedicineBatch destBatch = new MedicineBatch(
                batch.getBatchCode(),
                batch.getItem(),
                request.getToPharmacyId(),
                request.getQuantity(),
                batch.getManufacturingDate(),
                batch.getExpiryDate(),
                batch.getPurchaseCost()
        );

        if (inventoryService.isDatabasePersistenceActive()) {
            try {
                boolean txOk = transferDAO.executeAtomicTransferTransaction(
                        request.getFromPharmacyId(),
                        request.getToPharmacyId(),
                        batch.getBatchCode(),
                        request.getQuantity(),
                        request.getUrgency(),
                        deliveryRemarks
                );
                if (!txOk) {
                    request.setStatus(TransferStatus.REJECTED);
                    request.setRemarks("Database rejected transfer (insufficient stock or missing batch).");
                    return false;
                }
                batchDAO.upsertBatchQuantity(destBatch);
            } catch (SQLException e) {
                request.setStatus(TransferStatus.REJECTED);
                request.setRemarks("Database error: " + e.getMessage());
                AuditLogger.log("DATABASE", "TRANSFER_FAILED", e.getMessage());
                return false;
            }
        }

        batch.reduceStock(request.getQuantity());
        inventoryService.addBatchToMemory(destBatch, 2, 2);

        request.setStatus(TransferStatus.COMPLETED);
        request.setRemarks(deliveryRemarks);

        if (source != null && dest != null) {
            ConsoleReceiptBuilder.buildTransferManifest(request, batch, source, dest);
            AuditLogger.log("DISPATCH", "COMPLETED", "Generated manifest for Order #" + request.getRequestId());
        }

        return true;
    }

    public synchronized int getPendingQueueSize() {
        return priorityTransferQueue.size();
    }

    public List<TransferRequest> getSnapshotOfQueue() {
        synchronized (this) {
            return new ArrayList<>(priorityTransferQueue);
        }
    }

    public static class TransferRecommendation {
        private final MedicineBatch sourceBatch;
        private final int sourcePharmacyId;
        private final int destPharmacyId;
        private final int transferUnits;
        private final int deficitUnits;
        private final double discountRate;

        public TransferRecommendation(MedicineBatch sourceBatch, int sourcePharmacyId, int destPharmacyId,
                                      int transferUnits, int deficitUnits, double discountRate) {
            this.sourceBatch = sourceBatch;
            this.sourcePharmacyId = sourcePharmacyId;
            this.destPharmacyId = destPharmacyId;
            this.transferUnits = transferUnits;
            this.deficitUnits = deficitUnits;
            this.discountRate = discountRate;
        }

        public MedicineBatch getSourceBatch() { return sourceBatch; }
        public int getSourcePharmacyId() { return sourcePharmacyId; }
        public int getDestPharmacyId() { return destPharmacyId; }
        public int getTransferUnits() { return transferUnits; }
        public int getDeficitUnits() { return deficitUnits; }
        public double getDiscountRate() { return discountRate; }
    }
}
