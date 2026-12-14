package com.medichain.util;

import com.medichain.model.MedicalItem;
import com.medichain.model.MedicineBatch;

import java.util.ArrayList;
import java.util.List;

public final class GenericReportHelper {
    private GenericReportHelper() {}

    public static <T extends MedicalItem> List<T> filterByRiskThreshold(List<T> items, double maxRisk) {
        List<T> safeItems = new ArrayList<>();
        if (items == null) return safeItems;

        for (T item : items) {
            if (item != null && item.calculateStorageRisk() <= maxRisk) {
                safeItems.add(item);
            }
        }
        return safeItems;
    }

    public static void printBatchSummary(List<? extends MedicineBatch> batches) {
        if (batches == null || batches.isEmpty()) {
            System.out.println("[Inventory Summary] No batches in target collection.");
            return;
        }

        int totalUnits = 0;
        double totalValue = 0.0;
        int expiredCount = 0;

        for (MedicineBatch b : batches) {
            if (b != null) {
                totalUnits += b.getQuantity();
                totalValue += (b.getQuantity() * b.getPurchaseCost());
                if (b.isExpired()) {
                    expiredCount++;
                }
            }
        }

        System.out.printf("[Inventory Summary] Processed %d batches | " +
                          "Total Units: %d | Valuation: $%,.2f | Expired: %d%n",
                batches.size(), totalUnits, totalValue, expiredCount);
    }
}
