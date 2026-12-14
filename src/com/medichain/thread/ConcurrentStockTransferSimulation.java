package com.medichain.thread;

import com.medichain.model.MedicineBatch;
import com.medichain.model.TabletMedicine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ConcurrentStockTransferSimulation {

    public static void runSimulation() {
        System.out.println("\n" + "=".repeat(75));
        System.out.println("   CONCURRENT STOCK TRANSFER SIMULATION");
        System.out.println("=".repeat(75));

        System.out.println("\n[TEST 1] Concurrent Stock Claims Without Lock Protection:");
        System.out.println("Scenario: 5 concurrent threads attempt to claim 10 units each from a batch with ONLY 30 units available.");
        System.out.println("Notice: Without locks, race conditions cause overselling beyond available inventory.");

        TabletMedicine item = new TabletMedicine("MED-AMX-500", "Amoxicillin 500mg", "Pfizer", 12.0, 10, true);
        UnsafeBatch unsafeBatch = new UnsafeBatch(30);

        List<Thread> unsafeThreads = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            final int threadId = i;
            Thread t = new Thread(() -> {
                for (int attempt = 0; attempt < 1; attempt++) {
                    unsafeBatch.unsafeDeduct(10, "Pharmacy-" + (100 + threadId));
                }
            }, "Worker-" + threadId);
            unsafeThreads.add(t);
        }

        for (Thread t : unsafeThreads) t.start();

        for (Thread t : unsafeThreads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        System.out.printf("-> Initial Stock: 30 | Claim Requested: 50 | Final Remaining Stock: %d%n", unsafeBatch.stock);
        System.out.printf("-> Total Successful Claims Recorded: %d (oversold beyond initial 30 units!)%n", unsafeBatch.successfulClaims);

        System.out.println("\n[TEST 2] Concurrent Stock Claims With Synchronization Lock:");
        System.out.println("Scenario: Same 5 concurrent threads with synchronization locking.");
        System.out.println("Notice: Exactly 3 claims succeed (30 units); remaining 2 claims are safely denied.");

        SafeBatch safeBatch = new SafeBatch(30);
        List<Thread> safeThreads = new ArrayList<>();

        for (int i = 1; i <= 5; i++) {
            final int threadId = i;
            Thread t = new Thread(() -> {
                safeBatch.safeDeduct(10, "Pharmacy-" + (100 + threadId));
            }, "SafeWorker-" + threadId);
            safeThreads.add(t);
        }

        for (Thread t : safeThreads) t.start();

        for (Thread t : safeThreads) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        System.out.printf("-> Initial Stock: 30 | Claim Requested: 50 | Final Remaining Stock: %d%n", safeBatch.stock);
        System.out.printf("-> Total Successful Claims: %d | Total Denied: %d (Zero Overselling)%n",
                safeBatch.successfulClaims, safeBatch.rejectedClaims);
        System.out.println("-> Result: Stock balance strictly protected by synchronization lock.");
        System.out.println("=".repeat(75));
    }

    private static class UnsafeBatch {
        int stock;
        int successfulClaims = 0;

        UnsafeBatch(int initialStock) {
            this.stock = initialStock;
        }

        void unsafeDeduct(int amount, String threadName) {
            if (stock >= amount) {
                try {

                    Thread.sleep(15);
                } catch (InterruptedException ignored) {}

                stock -= amount;
                successfulClaims++;
                System.out.printf("   [Unsafe Thread %s] Deducted %d units. Remaining stock: %d%n", threadName, amount, stock);
            } else {
                System.out.printf("   [Unsafe Thread %s] Denied: Insufficient stock (%d available)%n", threadName, stock);
            }
        }
    }

    private static class SafeBatch {
        private int stock;
        private int successfulClaims = 0;
        private int rejectedClaims = 0;
        private final Object lock = new Object();

        SafeBatch(int initialStock) {
            this.stock = initialStock;
        }

        void safeDeduct(int amount, String threadName) {
            synchronized (lock) {
                if (stock >= amount) {
                    try {
                        Thread.sleep(15);
                    } catch (InterruptedException ignored) {}

                    stock -= amount;
                    successfulClaims++;
                    System.out.printf("   [Safe Lock %s] Approved %d units. Remaining stock: %d%n", threadName, amount, stock);
                } else {
                    rejectedClaims++;
                    System.out.printf("   [Safe Lock %s] Denied: Only %d units available (insufficient)%n", threadName, stock);
                }
            }
        }
    }
}
