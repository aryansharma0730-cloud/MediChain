package com.medichain.thread;

import com.medichain.model.MedicineBatch;
import com.medichain.service.InventoryService;
import com.medichain.util.AuditLogger;

import java.util.List;

public class ExpiryMonitorDaemon implements Runnable {

    private final InventoryService inventoryService;
    private final long checkIntervalMs;
    private volatile boolean running = true;
    private Thread workerThread;

    public ExpiryMonitorDaemon(InventoryService inventoryService, long checkIntervalMs) {
        this.inventoryService = inventoryService;
        this.checkIntervalMs = checkIntervalMs;
    }

    public ExpiryMonitorDaemon(InventoryService inventoryService) {
        this(inventoryService, 4000L);
    }

    public synchronized void startDaemon() {
        if (workerThread == null || !workerThread.isAlive()) {
            running = true;
            workerThread = new Thread(this, "ExpiryDaemon-Scanner");
            workerThread.setDaemon(true);
            workerThread.start();
            AuditLogger.log("DAEMON", "STARTED", "ExpiryMonitorDaemon started with interval " + checkIntervalMs + "ms");
        }
    }

    public synchronized void stopDaemon() {
        running = false;
        if (workerThread != null) {
            workerThread.interrupt();
            AuditLogger.log("DAEMON", "INTERRUPTED", "ExpiryMonitorDaemon interrupted for shutdown");
        }
    }

    @Override
    public void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            try {

                Thread.sleep(checkIntervalMs);

                List<MedicineBatch> batches = inventoryService.getAllBatches();
                int alertCount = 0;
                for (MedicineBatch batch : batches) {
                    if (!batch.isExpired() && batch.getDaysUntilExpiry() <= 30) {
                        alertCount++;
                    }
                }

                if (alertCount > 0) {
                    AuditLogger.log("DAEMON_ALERT", "EXPIRY_WARNING",
                            String.format("Found %d batch(es) expiring within 30 days! Eligible for redistribution rebalancing.", alertCount));
                }

            } catch (InterruptedException e) {

                AuditLogger.log("DAEMON", "EXITED", "ExpiryMonitorDaemon caught InterruptedException; terminating cleanly.");
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public boolean isRunning() {
        return running && workerThread != null && workerThread.isAlive();
    }
}
