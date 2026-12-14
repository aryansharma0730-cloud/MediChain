package com.medichain.service;

import com.medichain.model.MedicineBatch;
import com.medichain.model.Pharmacy;
import com.medichain.model.TabletMedicine;
import com.medichain.service.RedistributionService.TransferRecommendation;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RedistributionServiceTest {

    @Test
    void evaluateAndCreateRedistributionPlansShouldPairSurplusWithShortage() {
        InventoryService inventoryService = new InventoryService();
        inventoryService.registerPharmacy(new Pharmacy(101, "City Central", "LIC-101", "NY", "555-0101"));
        inventoryService.registerPharmacy(new Pharmacy(102, "North General", "LIC-102", "NY", "555-0102"));

        TabletMedicine med = new TabletMedicine("MED-AMX-500", "Amoxicillin 500mg", "Pfizer", 12.50, 10, true);
        inventoryService.addMedicine(med);

        // Pharmacy 101 has near-expiry surplus (150 units expiring in 20 days)
        inventoryService.addBatch(new MedicineBatch("MED-2026-B101", med, 101, 150,
                LocalDate.now().minusMonths(6), LocalDate.now().plusDays(20), 10.0), 0, 0);

        // Pharmacy 102 has shortage (5 units)
        inventoryService.addBatch(new MedicineBatch("MED-2026-B102", med, 102, 5,
                LocalDate.now().minusMonths(1), LocalDate.now().plusDays(200), 10.0), 0, 1);

        RedistributionService redistributionService = new RedistributionService(inventoryService);
        List<TransferRecommendation> plans = redistributionService.computeRedistributionRecommendations(20);

        assertFalse(plans.isEmpty());
        assertEquals(101, plans.get(0).getSourcePharmacyId());
        assertEquals(102, plans.get(0).getDestPharmacyId());
        assertTrue(plans.get(0).getTransferUnits() > 0);
    }
}
