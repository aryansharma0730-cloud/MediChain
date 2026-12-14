package com.medichain.thread;

import com.medichain.model.TransferRequest;

import java.util.LinkedList;
import java.util.Queue;

public class TransferBuffer {

    private final Queue<TransferRequest> buffer = new LinkedList<>();
    private final int capacity;
    private volatile boolean isShutdown = false;

    public TransferBuffer(int capacity) {
        this.capacity = Math.max(1, capacity);
    }

    public TransferBuffer() {
        this(5);
    }

    public synchronized void produce(TransferRequest request) throws InterruptedException {

        while (buffer.size() == capacity && !isShutdown) {
            wait();
        }

        if (isShutdown) {
            return;
        }

        buffer.offer(request);
        System.out.printf("   [Producer] %s enqueued Order #%d (%s). Buffer: %d/%d%n",
                Thread.currentThread().getName(), request.getRequestId(), request.getUrgency(), buffer.size(), capacity);

        notifyAll();
    }

    public synchronized TransferRequest consume() throws InterruptedException {

        while (buffer.isEmpty() && !isShutdown) {
            wait();
        }

        if (buffer.isEmpty() && isShutdown) {
            return null;
        }

        TransferRequest req = buffer.poll();
        System.out.printf("   [Coordinator] %s dequeued Order #%d (%s units of %s). Buffer: %d/%d%n",
                Thread.currentThread().getName(), req.getRequestId(), req.getQuantity(), req.getBatchCode(), buffer.size(), capacity);

        notifyAll();
        return req;
    }

    public synchronized void shutdown() {
        isShutdown = true;
        notifyAll();
    }

    public synchronized int size() {
        return buffer.size();
    }

    public boolean isShutdown() {
        return isShutdown;
    }
}
