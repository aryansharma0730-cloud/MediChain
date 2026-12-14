package com.medichain.thread;

import com.medichain.model.TransferRequest;
import com.medichain.model.TransferStatus;
import com.medichain.service.RedistributionService;

import java.util.concurrent.atomic.AtomicInteger;

public class DispatchCoordinatorConsumer implements Runnable {

    private final String coordinatorName;
    private final TransferBuffer buffer;
    private final RedistributionService redistributionService;
    private final AtomicInteger processedCount = new AtomicInteger(0);

    public DispatchCoordinatorConsumer(String coordinatorName, TransferBuffer buffer,
                                       RedistributionService redistributionService) {
        this.coordinatorName = coordinatorName;
        this.buffer = buffer;
        this.redistributionService = redistributionService;
    }

    @Override
    public void run() {
        try {
            while (true) {
                TransferRequest request = buffer.consume();
                if (request == null) {

                    break;
                }

                Thread.sleep(200 + (long) (Math.random() * 250));

                request.setStatus(TransferStatus.DISPATCHED);
                request.setRemarks("Dispatched via " + coordinatorName);
                if (redistributionService != null) {
                    redistributionService.enqueueTransferRequest(request);
                }
                processedCount.incrementAndGet();

                System.out.printf("   [Coordinator] %s processed Order #%d [%s] -> Status: DISPATCHED%n",
                        coordinatorName, request.getRequestId(), request.getUrgency());
            }
            System.out.printf("   [Coordinator] %s finished processing %d orders.%n",
                    coordinatorName, processedCount.get());
        } catch (InterruptedException e) {
            System.out.printf("   [Coordinator] %s interrupted.%n", coordinatorName);
            Thread.currentThread().interrupt();
        }
    }

    public int getProcessedCount() {
        return processedCount.get();
    }
}
