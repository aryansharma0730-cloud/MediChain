package com.medichain.thread;

import com.medichain.model.TransferRequest;
import com.medichain.model.TransferUrgency;

import java.util.List;

public class PharmacyStaffProducer implements Runnable {

    private final String staffName;
    private final TransferBuffer buffer;
    private final List<TransferRequest> requestsToProduce;

    public PharmacyStaffProducer(String staffName, TransferBuffer buffer, List<TransferRequest> requestsToProduce) {
        this.staffName = staffName;
        this.buffer = buffer;
        this.requestsToProduce = requestsToProduce;
    }

    @Override
    public void run() {
        try {
            for (TransferRequest request : requestsToProduce) {

                Thread.sleep(150 + (long) (Math.random() * 200));
                buffer.produce(request);
            }
            System.out.printf("   [Producer] %s finished submitting %d requests.%n",
                    staffName, requestsToProduce.size());
        } catch (InterruptedException e) {
            System.out.printf("   [Producer] %s interrupted: %s%n", staffName, e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
}
