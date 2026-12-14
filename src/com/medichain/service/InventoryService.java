package com.medichain.service;

import com.medichain.dao.BatchDAO;
import com.medichain.dao.DBConnection;
import com.medichain.dao.MedicineDAO;
import com.medichain.dao.PharmacyDAO;
import com.medichain.dao.TransferDAO;
import com.medichain.exception.ExpiredBatchException;
import com.medichain.exception.InsufficientStockException;
import com.medichain.model.ColdChainVaccine;
import com.medichain.model.MedicalItem;
import com.medichain.model.MedicineBatch;
import com.medichain.model.Pharmacy;
import com.medichain.model.SyrupMedicine;
import com.medichain.model.TabletMedicine;
import com.medichain.model.TransferRequest;
import com.medichain.model.WarehouseRack;
import com.medichain.util.AuditLogger;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

public class InventoryService {

    private final Map<String, List<MedicineBatch>> batchesByMedicineCode = new HashMap<>();

    private final TreeSet<MedicineBatch> fefoExpiryTree = new TreeSet<>();

    private final Set<String> registeredPharmacyLicenses = ConcurrentHashMap.newKeySet();

    private final Map<String, String> recentActionsAuditMap = Collections.synchronizedMap(new LinkedHashMap<>());

    private final List<MedicineBatch> activeInventoryList = new ArrayList<>();

    private final List<TransferRequest> transferHistoryList = Collections.synchronizedList(new LinkedList<>());

    private final Map<Integer, Pharmacy> pharmacyRegistry = new ConcurrentHashMap<>();

    private final Map<String, MedicalItem> medicineCatalog = new ConcurrentHashMap<>();

    private final WarehouseRack warehouseRack = new WarehouseRack();

    private final Object inventoryLock = new Object();

    private final PharmacyDAO pharmacyDAO = new PharmacyDAO();
    private final MedicineDAO medicineDAO = new MedicineDAO();
    private final BatchDAO batchDAO = new BatchDAO();
    private final TransferDAO transferDAO = new TransferDAO();

    private volatile boolean dbConnected = false;

    public InventoryService() {
    }

    public synchronized void initialize() {
        clearInMemoryState();

        if (DBConnection.ensureDatabaseReady("schema.sql")) {
            try {
                List<Pharmacy> dbPharmacies = pharmacyDAO.findAllPharmacies();
                for (Pharmacy p : dbPharmacies) {
                    registeredPharmacyLicenses.add(p.getLicenseNumber());
                    pharmacyRegistry.put(p.getId(), p);
                }

                List<MedicalItem> dbMedicines = medicineDAO.findAllMedicines();
                for (MedicalItem item : dbMedicines) {
                    medicineCatalog.put(item.getItemCode().toUpperCase(), item);
                }

                List<MedicineBatch> dbBatches = batchDAO.findAllBatches();
                int slotIndex = 0;
                for (MedicineBatch b : dbBatches) {
                    if (b.getItem() != null) {
                        MedicalItem catalogItem = medicineCatalog.get(b.getItem().getItemCode().toUpperCase());
                        if (catalogItem != null) {
                            b.setItem(catalogItem);
                        } else {
                            medicineCatalog.put(b.getItem().getItemCode().toUpperCase(), b.getItem());
                        }
                    }
                    int aisle = (slotIndex / WarehouseRack.COLS) % WarehouseRack.ROWS;
                    int shelf = slotIndex % WarehouseRack.COLS;
                    addBatchToMemory(b, aisle, shelf);
                    slotIndex++;
                }

                List<TransferRequest> dbTransfers = transferDAO.findAllTransfers();
                synchronized (transferHistoryList) {
                    transferHistoryList.addAll(dbTransfers);
                }

                dbConnected = true;
                AuditLogger.log("SYSTEM", "DB_INIT", String.format(
                        "Loaded %d pharmacies, %d medicines, %d batches, %d transfers from MySQL.",
                        dbPharmacies.size(), dbMedicines.size(), dbBatches.size(), dbTransfers.size()));
                return;
            } catch (SQLException e) {
                AuditLogger.log("SYSTEM", "DB_INIT_FAILED", "Falling back to sample data: " + e.getMessage());
            }
        }

        dbConnected = false;
        seedInitialData();
        AuditLogger.log("SYSTEM", "FALLBACK_INIT", "Database unreachable; loaded in-memory sample dataset.");
    }

    public boolean isDatabasePersistenceActive() {
        return dbConnected || DBConnection.isDatabaseAvailable();
    }

    private void clearInMemoryState() {
        synchronized (inventoryLock) {
            activeInventoryList.clear();
            fefoExpiryTree.clear();
            batchesByMedicineCode.clear();
            for (int r = 0; r < WarehouseRack.ROWS; r++) {
                for (int c = 0; c < WarehouseRack.COLS; c++) {
                    warehouseRack.removeBatch(r, c);
                }
            }
        }
        registeredPharmacyLicenses.clear();
        pharmacyRegistry.clear();
        medicineCatalog.clear();
        synchronized (transferHistoryList) {
            transferHistoryList.clear();
        }
        recentActionsAuditMap.clear();
    }

    private void seedInitialData() {

        registerPharmacyInMemory(new Pharmacy(101, "City Central Pharmacy", "LIC-NY-9021", "Manhattan", "+1-555-0101"));
        registerPharmacyInMemory(new Pharmacy(102, "North General Medical", "LIC-NY-9022", "Bronx", "+1-555-0102"));
        registerPharmacyInMemory(new Pharmacy(103, "Metro Health Drugstore", "LIC-NY-9023", "Brooklyn", "+1-555-0103"));
        registerPharmacyInMemory(new Pharmacy(104, "Queens Care Dispensary", "LIC-NY-9024", "Queens", "+1-555-0104"));

        TabletMedicine amoxicillin = new TabletMedicine("MED-AMX-500", "Amoxicillin 500mg", "Pfizer Labs", 12.50, 10, true);
        TabletMedicine azithromycin = new TabletMedicine("MED-AZT-250", "Azithromycin 250mg", "Teva Pharma", 18.00, 6, false);
        SyrupMedicine paracetamol = new SyrupMedicine("MED-PCM-SYR", "Paracetamol Suspension", "GSK Consumer", 6.50, 100.0, true);
        TabletMedicine metformin = new TabletMedicine("MED-MET-850", "Metformin 850mg", "Merck", 8.20, 14, false);
        ColdChainVaccine vaccine = new ColdChainVaccine("VAC-COVID-01", "mRNA Vaccine SpikeVax", "Moderna", 45.00, -20.0, -15.0);

        medicineCatalog.put(amoxicillin.getItemCode(), amoxicillin);
        medicineCatalog.put(azithromycin.getItemCode(), azithromycin);
        medicineCatalog.put(paracetamol.getItemCode(), paracetamol);
        medicineCatalog.put(metformin.getItemCode(), metformin);
        medicineCatalog.put(vaccine.getItemCode(), vaccine);

        LocalDate now = LocalDate.now();

        addBatchToMemory(new MedicineBatch("MED-2026-B101", amoxicillin, 101, 150, now.minusMonths(11), now.plusDays(25), 10.00), 0, 0);
        addBatchToMemory(new MedicineBatch("MED-2026-B102", amoxicillin, 102, 12, now.minusMonths(5), now.plusMonths(12), 10.00), 0, 1);
        addBatchToMemory(new MedicineBatch("MED-2026-B103", azithromycin, 102, 120, now.minusMonths(10), now.plusDays(45), 15.00), 1, 0);
        addBatchToMemory(new MedicineBatch("MED-2026-B104", azithromycin, 103, 5, now.minusMonths(3), now.plusMonths(14), 15.00), 1, 1);
        addBatchToMemory(new MedicineBatch("MED-2026-B105", paracetamol, 104, 200, now.minusMonths(2), now.plusMonths(18), 5.20), 2, 0);
        addBatchToMemory(new MedicineBatch("MED-2026-B106", metformin, 101, 250, now.minusMonths(6), now.plusMonths(10), 6.80), 3, 0);
    }

    public synchronized boolean registerPharmacy(Pharmacy pharmacy) {
        if (pharmacy == null) return false;
        if (pharmacy.getId() > 0 && pharmacyRegistry.containsKey(pharmacy.getId())) {
            AuditLogger.log("SYSTEM", "PHARMACY_REG_REJECTED", "Duplicate ID: " + pharmacy.getId());
            return false;
        }
        if (registeredPharmacyLicenses.contains(pharmacy.getLicenseNumber())) {
            AuditLogger.log("SYSTEM", "PHARMACY_REG_REJECTED", "Duplicate license: " + pharmacy.getLicenseNumber());
            return false;
        }

        if (isDatabasePersistenceActive()) {
            try {
                if (!pharmacyDAO.insertPharmacy(pharmacy)) {
                    return false;
                }
                dbConnected = true;
            } catch (SQLException e) {
                AuditLogger.log("DATABASE", "PHARMACY_INSERT_FAILED", e.getMessage());
                System.err.println("[DATABASE ERROR] Could not persist pharmacy: " + e.getMessage());
                return false;
            }
        }

        return registerPharmacyInMemory(pharmacy);
    }

    private boolean registerPharmacyInMemory(Pharmacy pharmacy) {
        if (!registeredPharmacyLicenses.add(pharmacy.getLicenseNumber())) {
            return false;
        }
        pharmacyRegistry.put(pharmacy.getId(), pharmacy);
        recordAction("REGISTER_PHARMACY", "Added " + pharmacy.getName() + " [Lic: " + pharmacy.getLicenseNumber() + "]");
        return true;
    }

    public synchronized boolean addMedicine(MedicalItem item) {
        if (item == null || item.getItemCode() == null || item.getItemCode().trim().isEmpty()) {
            return false;
        }
        String key = item.getItemCode().trim().toUpperCase();
        if (medicineCatalog.containsKey(key)) {
            AuditLogger.log("SYSTEM", "MEDICINE_ADD_REJECTED", "Duplicate item code: " + key);
            return false;
        }

        if (isDatabasePersistenceActive()) {
            try {
                if (!medicineDAO.insertMedicine(item)) {
                    return false;
                }
                dbConnected = true;
            } catch (SQLException e) {
                AuditLogger.log("DATABASE", "MEDICINE_INSERT_FAILED", e.getMessage());
                System.err.println("[DATABASE ERROR] Could not persist medicine: " + e.getMessage());
                return false;
            }
        }

        medicineCatalog.put(key, item);
        recordAction("ADD_MEDICINE", "Added " + item.getItemName() + " [" + key + "]");
        AuditLogger.log("CATALOG", "ADD_MEDICINE", item.toString());
        return true;
    }

    public Optional<MedicalItem> findMedicineByCode(String itemCode) {
        if (itemCode == null) return Optional.empty();
        return Optional.ofNullable(medicineCatalog.get(itemCode.trim().toUpperCase()));
    }

    public Map<String, MedicalItem> getMedicineCatalog() {
        return Collections.unmodifiableMap(medicineCatalog);
    }

    public synchronized void addBatch(MedicineBatch batch, int aisle, int shelf) {
        if (batch == null) return;

        if (isDatabasePersistenceActive()) {
            try {
                batchDAO.upsertBatchQuantity(batch);
                dbConnected = true;
            } catch (SQLException e) {
                AuditLogger.log("DATABASE", "BATCH_INSERT_FAILED", e.getMessage());
                System.err.println("[DATABASE ERROR] Could not persist batch: " + e.getMessage());
                return;
            }
        }

        addBatchToMemory(batch, aisle, shelf);
    }

    public void addBatchToMemory(MedicineBatch batch, int aisle, int shelf) {
        if (batch == null) return;

        synchronized (inventoryLock) {
            Optional<MedicineBatch> existingOpt = findBatchInternal(batch.getBatchCode(), batch.getPharmacyId());
            if (existingOpt.isPresent()) {
                existingOpt.get().addStock(batch.getQuantity());
            } else {
                activeInventoryList.add(batch);
                fefoExpiryTree.add(batch);

                String itemCode = batch.getItem() != null ? batch.getItem().getItemCode() : "UNKNOWN";
                batchesByMedicineCode.computeIfAbsent(itemCode, k -> new ArrayList<>()).add(batch);

                if (!warehouseRack.assignBatch(batch, aisle, shelf)) {
                    assignToNextFreeRackSlot(batch);
                }
            }
        }

        recordAction("ADD_BATCH", String.format("Added batch %s (Qty: %d) at Pharmacy %d",
                batch.getBatchCode(), batch.getQuantity(), batch.getPharmacyId()));
        AuditLogger.log("INVENTORY", "ADD_BATCH", batch.toString());
    }

    private void assignToNextFreeRackSlot(MedicineBatch batch) {
        for (int r = 0; r < WarehouseRack.ROWS; r++) {
            for (int c = 0; c < WarehouseRack.COLS; c++) {
                if (warehouseRack.getBatchAt(r, c) == null) {
                    warehouseRack.assignBatch(batch, r, c);
                    return;
                }
            }
        }
    }

    public List<MedicineBatch> getBatchesByItemCode(String itemCode) {
        if (itemCode == null) return Collections.emptyList();
        synchronized (inventoryLock) {
            List<MedicineBatch> list = batchesByMedicineCode.get(itemCode);
            return list != null ? Collections.unmodifiableList(new ArrayList<>(list)) : Collections.emptyList();
        }
    }

    public TreeSet<MedicineBatch> getFEFOSortedBatches() {
        synchronized (inventoryLock) {
            return new TreeSet<>(fefoExpiryTree);
        }
    }

    public synchronized void dispenseMedicine(int pharmacyId, String batchCode, int quantity)
            throws ExpiredBatchException, InsufficientStockException {

        if (quantity <= 0) {
            throw new IllegalArgumentException("Dispense quantity must be greater than zero.");
        }

        synchronized (inventoryLock) {
            Optional<MedicineBatch> batchOpt = findBatchInternal(batchCode, pharmacyId);
            if (batchOpt.isEmpty()) {
                throw new InsufficientStockException("Batch [" + batchCode + "] does not exist at Pharmacy #" + pharmacyId + ".");
            }

            MedicineBatch batch = batchOpt.get();

            Integer availableStock = batch.getQuantity();
            if (Objects.equals(availableStock, 0) || availableStock < quantity) {
                throw new InsufficientStockException(batchCode, quantity, availableStock);
            }

            if (batch.isExpired()) {
                throw new ExpiredBatchException(batchCode, batch.getExpiryDate());
            }

            int newQty = availableStock - quantity;
            if (isDatabasePersistenceActive()) {
                try {
                    if (!batchDAO.updateQuantity(batch.getBatchCode(), batch.getPharmacyId(), newQty)) {
                        throw new IllegalStateException("Batch not found in MySQL during dispense update.");
                    }
                    dbConnected = true;
                } catch (SQLException e) {
                    AuditLogger.log("DATABASE", "DISPENSE_UPDATE_FAILED", e.getMessage());
                    throw new IllegalStateException("Database error while dispensing stock: " + e.getMessage(), e);
                }
            }

            batch.reduceStock(quantity);
            recordAction("DISPENSE", String.format("Dispensed %d units from %s at Pharmacy %d",
                    quantity, batchCode, pharmacyId));
            AuditLogger.log("PHARMACY_" + pharmacyId, "DISPENSE",
                    String.format("Dispensed %d units from %s. Remaining: %d", quantity, batchCode, batch.getQuantity()));
        }
    }

    public synchronized boolean restockBatchDirect(String batchCode, int quantity) {
        synchronized (inventoryLock) {
            Optional<MedicineBatch> bOpt = findBatchByCode(batchCode);
            if (bOpt.isPresent()) {
                MedicineBatch b = bOpt.get();
                int newQty = b.getQuantity() + quantity;
                if (isDatabasePersistenceActive()) {
                    try {
                        if (!batchDAO.updateQuantity(b.getBatchCode(), b.getPharmacyId(), newQty)) {
                            return false;
                        }
                        dbConnected = true;
                    } catch (SQLException e) {
                        AuditLogger.log("DATABASE", "RESTOCK_UPDATE_FAILED", e.getMessage());
                        return false;
                    }
                }
                b.addStock(quantity);
                recordAction("SCRIPT_RESTOCK", "Restocked " + quantity + " units to " + batchCode);
                return true;
            }
        }
        return false;
    }

    public synchronized int purgeDepletedBatchesWithIterator() {
        int removedCount = 0;
        synchronized (inventoryLock) {
            Iterator<MedicineBatch> it = activeInventoryList.iterator();
            while (it.hasNext()) {
                MedicineBatch b = it.next();
                if (b.getQuantity() <= 0) {
                    if (isDatabasePersistenceActive()) {
                        try {
                            batchDAO.deleteBatch(b.getBatchCode(), b.getPharmacyId());
                            dbConnected = true;
                        } catch (SQLException e) {
                            AuditLogger.log("DATABASE", "BATCH_DELETE_FAILED", e.getMessage());
                            continue;
                        }
                    }

                    it.remove();
                    fefoExpiryTree.remove(b);

                    int[] coords = warehouseRack.locateBatch(b.getBatchCode());
                    if (coords != null) {
                        warehouseRack.removeBatch(coords[0], coords[1]);
                    }

                    if (b.getItem() != null) {
                        List<MedicineBatch> bucket = batchesByMedicineCode.get(b.getItem().getItemCode());
                        if (bucket != null) {
                            bucket.remove(b);
                        }
                    }
                    removedCount++;
                }
            }
        }

        recordAction("PURGE_DEPLETED", "Purged " + removedCount + " depleted batches via Iterator.");
        AuditLogger.log("SYSTEM", "PURGE_DEPLETED", "Purged count: " + removedCount);
        return removedCount;
    }

    public List<TransferRequest> traverseTransferLogsWithListIterator(boolean reverse) {
        List<TransferRequest> result = new ArrayList<>();
        synchronized (transferHistoryList) {
            if (!reverse) {
                ListIterator<TransferRequest> it = transferHistoryList.listIterator();
                while (it.hasNext()) {
                    result.add(it.next());
                }
            } else {
                ListIterator<TransferRequest> it = transferHistoryList.listIterator(transferHistoryList.size());
                while (it.hasPrevious()) {
                    result.add(it.previous());
                }
            }
        }
        return result;
    }

    public synchronized void recordTransferRequest(TransferRequest request) {
        synchronized (transferHistoryList) {
            transferHistoryList.add(request);
        }
        recordAction("TRANSFER_RECORDED", "Order #" + request.getRequestId() + " (" + request.getUrgency() + ")");
        AuditLogger.log("TRANSFER", "NEW_ORDER", request.toString());
    }

    public Optional<MedicineBatch> findBatch(String batchCode, int pharmacyId) {
        synchronized (inventoryLock) {
            return findBatchInternal(batchCode, pharmacyId);
        }
    }

    private Optional<MedicineBatch> findBatchInternal(String batchCode, int pharmacyId) {
        if (batchCode == null) return Optional.empty();
        for (MedicineBatch b : activeInventoryList) {
            if (b.getPharmacyId() == pharmacyId && batchCode.equalsIgnoreCase(b.getBatchCode())) {
                return Optional.of(b);
            }
        }
        return Optional.empty();
    }

    public Optional<MedicineBatch> findBatchByCode(String code) {
        if (code == null) return Optional.empty();
        synchronized (inventoryLock) {
            for (MedicineBatch b : activeInventoryList) {
                if (code.equalsIgnoreCase(b.getBatchCode())) {
                    return Optional.of(b);
                }
            }
        }
        return Optional.empty();
    }

    public List<MedicineBatch> getAllBatches() {
        synchronized (inventoryLock) {
            return Collections.unmodifiableList(new ArrayList<>(activeInventoryList));
        }
    }

    public Map<Integer, Pharmacy> getPharmacyRegistry() {
        return Collections.unmodifiableMap(pharmacyRegistry);
    }

    public WarehouseRack getWarehouseRack() {
        return warehouseRack;
    }

    public Map<String, String> getRecentActionsAuditMap() {
        synchronized (recentActionsAuditMap) {
            return Collections.unmodifiableMap(new LinkedHashMap<>(recentActionsAuditMap));
        }
    }

    private void recordAction(String action, String details) {
        String key = String.format("%s_%d", action, System.currentTimeMillis() % 100000);
        recentActionsAuditMap.put(key, details);
    }
}
