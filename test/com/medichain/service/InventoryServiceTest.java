package com.medichain.service;

import com.medichain.exception.ExpiredBatchException;
import com.medichain.exception.InsufficientStockException;
import com.medichain.model.MedicineBatch;
import com.medichain.model.Pharmacy;
import com.medichain.model.TabletMedicine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InventoryServiceTest {

    private InventoryService inventoryService;
    private TabletMedicine amoxicillin;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService();
        inventoryService.registerPharmacy(new Pharmacy(101, "City Central", "LIC-101", "NY", "555-0101"));
        amoxicillin = new TabletMedicine("MED-AMX-500", "Amoxicillin 500mg", "Pfizer", 12.50, 10, true);
        inventoryService.addMedicine(amoxicillin);
    }

    @Test
    void fefoSortingShouldOrderEarliestExpiryFirst() {
        MedicineBatch later = new MedicineBatch("MED-2026-B202", amoxicillin, 101, 50,
                LocalDate.now().minusMonths(1), LocalDate.now().plusDays(120), 10.0);
        MedicineBatch sooner = new MedicineBatch("MED-2026-B201", amoxicillin, 101, 50,
                LocalDate.now().minusMonths(2), LocalDate.now().plusDays(15), 10.0);

        inventoryService.addBatch(later, 0, 0);
        inventoryService.addBatch(sooner, 0, 1);

        List<MedicineBatch> sorted = new ArrayList<>(inventoryService.getFEFOSortedBatches());
        assertEquals(2, sorted.size());
        assertEquals("MED-2026-B201", sorted.get(0).getBatchCode());
        assertEquals("MED-2026-B202", sorted.get(1).getBatchCode());
    }

    @Test
    void dispenseExpiredBatchShouldThrowExpiredBatchException() {
        MedicineBatch expired = new MedicineBatch("MED-2025-B001", amoxicillin, 101, 20,
                LocalDate.now().minusYears(1), LocalDate.now().minusDays(1), 10.0);
        inventoryService.addBatch(expired, 0, 0);

        assertThrows(ExpiredBatchException.class,
                () -> inventoryService.dispenseMedicine(101, "MED-2025-B001", 5));
    }

    @Test
    void dispenseMoreThanAvailableShouldThrowInsufficientStockException() {
        MedicineBatch valid = new MedicineBatch("MED-2026-B101", amoxicillin, 101, 10,
                LocalDate.now().minusMonths(1), LocalDate.now().plusDays(60), 10.0);
        inventoryService.addBatch(valid, 0, 0);

        assertThrows(InsufficientStockException.class,
                () -> inventoryService.dispenseMedicine(101, "MED-2026-B101", 25));
    }

    @Test
    void dispenseValidQuantityShouldDeductStock() throws Exception {
        MedicineBatch valid = new MedicineBatch("MED-2026-B101", amoxicillin, 101, 30,
                LocalDate.now().minusMonths(1), LocalDate.now().plusDays(60), 10.0);
        inventoryService.addBatch(valid, 0, 0);

        inventoryService.dispenseMedicine(101, "MED-2026-B101", 12);
        assertEquals(18, valid.getQuantity());
    }
}
