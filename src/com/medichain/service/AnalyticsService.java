package com.medichain.service;

import com.medichain.model.MedicineBatch;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class AnalyticsService {
    private final InventoryService inventoryService;

    public AnalyticsService(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    public List<MedicineBatch> getTopSoonToExpireSurplusBatches(int limitCount) {

        Predicate<MedicineBatch> surplusPredicate = b -> !b.isExpired() && b.getQuantity() > 20;

        return inventoryService.getAllBatches().stream()
                .filter(surplusPredicate)
                .sorted(Comparator.comparing(MedicineBatch::getExpiryDate))
                .limit(limitCount)
                .collect(Collectors.toList());
    }

    public List<String> getUniqueManufacturersWithLowStock(int lowStockThreshold) {

        Predicate<MedicineBatch> lowStockPredicate = b -> b.getQuantity() <= lowStockThreshold;

        Function<MedicineBatch, String> manufacturerExtractor = b ->
                b.getItem() != null ? b.getItem().getManufacturer() : "Unknown";

        return inventoryService.getAllBatches().stream()
                .filter(lowStockPredicate)
                .map(manufacturerExtractor)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    public List<MedicineBatch> getPaginatedInventory(int pageIndex, int pageSize) {
        int skipCount = Math.max(0, pageIndex * pageSize);
        return inventoryService.getAllBatches().stream()
                .sorted(Comparator.comparing(MedicineBatch::getBatchCode))
                .skip(skipCount)
                .limit(pageSize)
                .collect(Collectors.toList());
    }

    public void executeBatchInspection(Consumer<MedicineBatch> batchConsumer, Supplier<String> reportHeaderSupplier) {
        System.out.println("=== " + reportHeaderSupplier.get() + " ===");
        inventoryService.getAllBatches().forEach(batchConsumer);
    }

    public double calculateTotalValuation() {
        return inventoryService.getAllBatches().stream()
                .filter(b -> !b.isExpired())
                .map(b -> b.getQuantity() * b.getPurchaseCost())
                .reduce(0.0, Double::sum);
    }
}
