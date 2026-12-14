package com.medichain.main;

import com.medichain.dao.BatchDAO;
import com.medichain.dao.DBConnection;
import com.medichain.dao.TransferDAO;
import com.medichain.exception.ExpiredBatchException;
import com.medichain.exception.InsufficientStockException;
import com.medichain.exception.InvalidBatchFormatException;
import com.medichain.model.ColdChainVaccine;
import com.medichain.model.MedicalItem;
import com.medichain.model.MedicineBatch;
import com.medichain.model.Pharmacy;
import com.medichain.model.SyrupMedicine;
import com.medichain.model.TabletMedicine;
import com.medichain.model.TransferRequest;
import com.medichain.model.TransferStatus;
import com.medichain.model.TransferUrgency;
import com.medichain.model.WarehouseRack;
import com.medichain.service.AnalyticsService;
import com.medichain.service.InventoryResponse;
import com.medichain.service.InventoryService;
import com.medichain.service.RedistributionService;
import com.medichain.service.RedistributionService.TransferRecommendation;
import com.medichain.thread.ConcurrentStockTransferSimulation;
import com.medichain.thread.DispatchCoordinatorConsumer;
import com.medichain.thread.ExpiryMonitorDaemon;
import com.medichain.thread.PharmacyStaffProducer;
import com.medichain.thread.TransferBuffer;
import com.medichain.util.AuditLogger;
import com.medichain.util.BatchCodeValidator;
import com.medichain.util.ConsoleReceiptBuilder;
import com.medichain.util.ConsoleTablePrinter;
import com.medichain.util.FileDataHandler;
import com.medichain.util.GenericReportHelper;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.TreeSet;

public class Main {

    private static final Scanner scanner = new Scanner(System.in);
    private static final InventoryService inventoryService = new InventoryService();
    private static final RedistributionService redistributionService = new RedistributionService(inventoryService);
    private static final AnalyticsService analyticsService = new AnalyticsService(inventoryService);
    private static final ExpiryMonitorDaemon expiryDaemon = new ExpiryMonitorDaemon(inventoryService, 5000L);

    private static final BatchDAO batchDAO = new BatchDAO();
    private static final TransferDAO transferDAO = new TransferDAO();

    public static void main(String[] args) {

        inventoryService.initialize();

        expiryDaemon.startDaemon();
        AuditLogger.log("SYSTEM", "STARTUP", "MediChain application started.");

        printWelcomeBanner();
        if (inventoryService.isDatabasePersistenceActive()) {
            System.out.println("  [DB] Connected to MySQL (" + DBConnection.getJdbcUrl() + ")");
        } else {
            System.out.println("  [DB] MySQL offline - running in fallback in-memory mode.");
        }

        boolean running = true;
        while (running) {
            printMainMenu();
            System.out.print("Enter your choice (0-14): ");
            String input = scanner.nextLine().trim();

            int choice;
            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Please enter a valid number from 0 to 14.\n");
                continue;
            }

            switch (choice) {
                case 1 -> handleCatalogAndWarehouseRack();
                case 2 -> handleBatchCodeAndStringPool();
                case 3 -> handleInventoryAndFEFOOrder();
                case 4 -> handleDispenseMedicine();
                case 5 -> handleSmartRedistribution();
                case 6 -> handleStreamAnalyticsAndGenerics();
                case 7 -> handleIteratorPurgeAndTraversal();
                case 8 -> handleMultithreadingAndConcurrency();
                case 9 -> handleDatabaseOperations();
                case 10 -> handleFileHandlingAndStreams();
                case 11 -> handleRegisterNewPharmacy();
                case 12 -> handleAddNewMedicine();
                case 13 -> handleAddNewMedicineBatch();
                case 14 -> handleEditOrDeleteMenu();
                case 0 -> {
                    System.out.println("\nStopping background monitor...");
                    expiryDaemon.stopDaemon();
                    System.out.println("\n--- Recent System Audit Logs ---");
                    System.out.println(AuditLogger.getAuditTrail());
                    System.out.println("MediChain session ended. Goodbye!\n");
                    running = false;
                }
                default -> System.out.println("[ERROR] Choice out of range. Please choose between 0 and 14.\n");
            }

            if (running) {
                System.out.print("\nPress ENTER to continue...");
                scanner.nextLine();
            }
        }
    }

    private static void printWelcomeBanner() {
        System.out.println();
        System.out.println("====================================================================");
        System.out.println("           MediChain - Pharmacy Inventory & Transfer System         ");
        System.out.println("              Console Application for Medicine Management          ");
        System.out.println("====================================================================");
    }

    private static void printMainMenu() {
        System.out.println();
        System.out.println("--------------------------- MAIN MENU ------------------------------");
        System.out.println("  1. View Medicine Catalog & Warehouse Rack Layout");
        System.out.println("  2. Validate Batch Code Format");
        System.out.println("  3. View Inventory in Expiry Order (FEFO)");
        System.out.println("  4. Dispense Medicine to Patient / Ward");
        System.out.println("  5. Transfer Medicine Between Pharmacies");
        System.out.println("  6. View Stock Analytics & Reports");
        System.out.println("  7. Clean Depleted Batches & View Transfer History");
        System.out.println("  8. Run Concurrent Transfer Simulations");
        System.out.println("  9. Database Operations & Transactions");
        System.out.println(" 10. File Operations (Import, Backup, Run Script)");
        System.out.println(" 11. Register New Pharmacy");
        System.out.println(" 12. Add New Medicine to Catalog");
        System.out.println(" 13. Add New Medicine Batch");
        System.out.println(" 14. Edit / Delete Pharmacy, Medicine, or Batch");
        System.out.println("  0. Exit MediChain");
        System.out.println("--------------------------------------------------------------------");
    }

    private static void handleCatalogAndWarehouseRack() {
        System.out.println("\n--- Option 1: Medicine Catalog & Warehouse Rack Layout ---");
        System.out.println("Shows registered pharmacies and physical rack slots (4 aisles x 6 shelves).\n");

        String[] pharmHeaders = {"ID", "Pharmacy Name", "License Number", "City", "Contact"};
        List<String[]> pharmRows = new ArrayList<>();
        for (Pharmacy p : inventoryService.getPharmacyRegistry().values()) {
            pharmRows.add(new String[]{
                    String.valueOf(p.getId()), p.getName(), p.getLicenseNumber(), p.getCity(), p.getContactNumber()
            });
        }
        ConsoleTablePrinter.printTable("Registered Pharmacies", pharmHeaders, pharmRows);

        String[] catHeaders = {"Item Code", "Name", "Manufacturer", "Form", "Base Price"};
        List<String[]> catRows = new ArrayList<>();
        for (MedicalItem item : inventoryService.getMedicineCatalog().values()) {
            String form = (item instanceof SyrupMedicine) ? "SYRUP"
                    : (item instanceof ColdChainVaccine) ? "VACCINE" : "TABLET";
            catRows.add(new String[]{
                    item.getItemCode(),
                    item.getItemName(),
                    item.getManufacturer(),
                    form,
                    String.format("$%.2f", item.getBasePrice())
            });
        }
        ConsoleTablePrinter.printTable("Medicine Master Catalog", catHeaders, catRows);

        inventoryService.getWarehouseRack().displayRackOccupancy();

        System.out.println("\nRack Options: [L] Locate Batch | [A] Assign Batch to Slot | [B] Back");
        System.out.print("Enter choice: ");
        String sub = scanner.nextLine().trim().toUpperCase();

        if ("L".equals(sub)) {
            System.out.print("Enter Batch Code to locate (e.g. MED-2026-B101): ");
            String code = scanner.nextLine().trim();
            int[] pos = inventoryService.getWarehouseRack().locateBatch(code);
            if (pos != null) {
                System.out.printf("[FOUND] Batch %s is located at Aisle %d (Row %d), Shelf %d (Col %d)%n",
                        code, pos[0] + 1, pos[0], pos[1] + 1, pos[1]);
            } else {
                System.out.printf("[NOT FOUND] Batch %s is not currently in the rack.%n", code);
            }
        } else if ("A".equals(sub)) {
            try {
                System.out.print("Enter Batch Code: ");
                String code = scanner.nextLine().trim();
                Optional<MedicineBatch> bOpt = inventoryService.findBatchByCode(code);
                if (bOpt.isEmpty()) {
                    System.out.println("[ERROR] Batch does not exist in inventory.");
                    return;
                }
                System.out.print("Enter Target Aisle (Row 0-3): ");
                int aisle = Integer.parseInt(scanner.nextLine().trim());
                System.out.print("Enter Target Shelf (Col 0-5): ");
                int shelf = Integer.parseInt(scanner.nextLine().trim());

                boolean placed = inventoryService.getWarehouseRack().assignBatch(bOpt.get(), aisle, shelf);
                if (placed) {
                    System.out.printf("[SUCCESS] Batch %s placed at Rack Aisle %d, Shelf %d.%n", code, aisle, shelf);
                } else {
                    System.out.println("[ERROR] Could not place batch: slot already occupied or coordinates out of bounds.");
                }
            } catch (NumberFormatException e) {
                System.out.println("[ERROR] Aisle and Shelf must be numeric values.");
            }
        }
    }

    private static void handleBatchCodeAndStringPool() {
        System.out.println("\n--- Option 2: Batch Code Validation ---");
        System.out.println("Checks batch format rules (MED-YYYY-BXXX) and tests memory string equality.\n");

        BatchCodeValidator.demonstrateStringPoolMechanics();

        System.out.println("\n[Interactive Validation Test]");
        System.out.println("Expected Format: MED-YYYY-BXXX (e.g. MED-2026-B109)");
        System.out.print("Enter a batch code to test: ");
        String testCode = scanner.nextLine().trim();

        try {
            String sanitized = BatchCodeValidator.validate(testCode);
            System.out.printf("[VALID] Batch code '%s' is valid and matches format rules.%n", sanitized);
        } catch (InvalidBatchFormatException e) {
            System.out.printf("[INVALID] %s%n", e.getMessage());
        }
    }

    private static void handleInventoryAndFEFOOrder() {
        System.out.println("\n--- Option 3: Live Inventory in Expiry Order ---");
        System.out.println("Batches are automatically sorted by earliest expiration date (FEFO).\n");

        TreeSet<MedicineBatch> fefoSet = inventoryService.getFEFOSortedBatches();

        String[] headers = {"Batch Code", "Item Code", "Medicine Name", "Pharm ID", "Quantity", "Expiry Date", "Days Left", "Storage Risk"};
        List<String[]> rows = new ArrayList<>();

        for (MedicineBatch b : fefoSet) {
            String riskStr = b.getItem() != null ? String.format("%.2f", b.getItem().calculateStorageRisk()) : "N/A";
            String daysStr = b.isExpired() ? "EXPIRED" : b.getDaysUntilExpiry() + " days";
            rows.add(new String[]{
                    b.getBatchCode(),
                    b.getItem() != null ? b.getItem().getItemCode() : "N/A",
                    b.getItem() != null ? b.getItem().getItemName() : "N/A",
                    String.valueOf(b.getPharmacyId()),
                    String.valueOf(b.getQuantity()),
                    b.getExpiryDate().toString(),
                    daysStr,
                    riskStr
            });
        }
        ConsoleTablePrinter.printTable("Active Inventory (Sorted by Earliest Expiry)", headers, rows);

        System.out.print("\nFast Search: Enter Medicine Code to find all matching batches (or press ENTER to skip): ");
        String itemCode = scanner.nextLine().trim();
        if (!itemCode.isEmpty()) {
            List<MedicineBatch> matching = inventoryService.getBatchesByItemCode(itemCode);
            System.out.printf("Found %d batch(es) for medicine '%s':%n", matching.size(), itemCode);
            for (MedicineBatch b : matching) {
                System.out.printf("  - Batch %s at Pharmacy %d | Qty: %d | Expiry: %s%n",
                        b.getBatchCode(), b.getPharmacyId(), b.getQuantity(), b.getExpiryDate());
            }
        }
    }

    private static void handleDispenseMedicine() {
        System.out.println("\n--- Option 4: Dispense Medicine ---");
        System.out.println("Deducts units from a batch while checking stock availability and expiration date.\n");
        printAvailablePharmacies();
        printAvailableBatches();

        try {
            System.out.print("Enter Pharmacy ID (e.g. 101): ");
            int pharmId = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Enter Batch Code (e.g. MED-2026-B101): ");
            String batchCode = scanner.nextLine().trim();

            System.out.print("Enter Quantity to Dispense: ");
            int qty = Integer.parseInt(scanner.nextLine().trim());

            inventoryService.dispenseMedicine(pharmId, batchCode, qty);
            System.out.printf("[SUCCESS] Dispensed %d units from batch %s at Pharmacy %d.%n",
                    qty, batchCode, pharmId);

        } catch (NumberFormatException e) {
            System.out.println("[ERROR] Pharmacy ID and Quantity must be valid integers.");
        } catch (ExpiredBatchException e) {
            System.out.printf("[BLOCKED] ExpiredBatchException: %s (Expired on: %s)%n",
                    e.getMessage(), e.getExpiryDate());
        } catch (InsufficientStockException e) {
            System.out.printf("[BLOCKED] InsufficientStockException: %s%n", e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.printf("[ERROR] %s%n", e.getMessage());
        } finally {
            System.out.println("  [Status] Dispense operation verification completed.");
        }
    }

    private static void handleSmartRedistribution() {
        System.out.println("\n--- Option 5: Transfer Medicine Between Pharmacies ---");
        System.out.println("Pairs surplus near-expiry stock with pharmacies facing shortages.\n");

        System.out.print("Enter Shortage Threshold (e.g. 20): ");
        int threshold = 20;
        try {
            String in = scanner.nextLine().trim();
            if (!in.isEmpty()) threshold = Integer.parseInt(in);
        } catch (NumberFormatException ignored) {}

        List<TransferRecommendation> recs = redistributionService.computeRedistributionRecommendations(threshold);

        if (recs.isEmpty()) {
            System.out.println("No matching surplus-to-shortage transfers found for threshold " + threshold);
            return;
        }

        String[] headers = {"Donor Batch", "Medicine Name", "From Pharmacy", "To Pharmacy", "Units", "Discount %"};
        List<String[]> rows = new ArrayList<>();
        for (TransferRecommendation r : recs) {
            rows.add(new String[]{
                    r.getSourceBatch().getBatchCode(),
                    r.getSourceBatch().getItem().getItemName(),
                    "Pharmacy #" + r.getSourcePharmacyId(),
                    "Pharmacy #" + r.getDestPharmacyId(),
                    String.valueOf(r.getTransferUnits()),
                    String.format("%.1f%%", r.getDiscountRate() * 100)
            });
        }
        ConsoleTablePrinter.printTable("Available Transfer Recommendations", headers, rows);

        System.out.print("\nExecute and dispatch the first recommendation? (Y/N): ");
        String confirm = scanner.nextLine().trim().toUpperCase();
        if ("Y".equals(confirm)) {
            TransferRecommendation rec = recs.get(0);
            System.out.print("Select Transfer Urgency: [1] EMERGENCY | [2] ROUTINE: ");
            String uChoice = scanner.nextLine().trim();
            TransferUrgency urgency = "1".equals(uChoice) ? TransferUrgency.EMERGENCY : TransferUrgency.ROUTINE;

            TransferRequest order = new TransferRequest(
                    (int) (System.currentTimeMillis() % 10000),
                    rec.getSourcePharmacyId(),
                    rec.getDestPharmacyId(),
                    rec.getSourceBatch().getBatchCode(),
                    rec.getTransferUnits(),
                    urgency
            );

            redistributionService.enqueueTransferRequest(order);
            System.out.printf("[INFO] Order #%d added to priority queue with urgency [%s].%n",
                    order.getRequestId(), urgency);

            System.out.println("\nDispatching next order from priority queue...");
            TransferRequest dispatched = redistributionService.pollNextTransfer();
            if (dispatched != null) {
                boolean executed = redistributionService.executeTransfer(dispatched);
                if (executed) {
                    Pharmacy fromP = inventoryService.getPharmacyRegistry().get(dispatched.getFromPharmacyId());
                    Pharmacy toP = inventoryService.getPharmacyRegistry().get(dispatched.getToPharmacyId());
                    String manifest = ConsoleReceiptBuilder.buildTransferManifest(
                            dispatched, rec.getSourceBatch(), fromP, toP
                    );
                    System.out.println(manifest);
                } else {
                    System.out.println("[ERROR] Transfer failed: " + dispatched.getRemarks());
                }
            }
        }
    }

    private static void handleStreamAnalyticsAndGenerics() {
        System.out.println("\n--- Option 6: Stock Analytics & Reports ---");
        System.out.println("Generates real-time reports for near-expiry batches, shortages, and total valuation.\n");

        System.out.println("[Report 1] Top 5 Near-Expiry Surplus Batches:");
        List<MedicineBatch> topExpiring = analyticsService.getTopSoonToExpireSurplusBatches(5);
        for (MedicineBatch b : topExpiring) {
            System.out.printf("  * %s (%s) | Qty: %d | Expiry: %s (%d days left)%n",
                    b.getBatchCode(), b.getItem().getItemName(), b.getQuantity(), b.getExpiryDate(), b.getDaysUntilExpiry());
        }

        System.out.println("\n[Report 2] Manufacturers with Low Stock (<= 25 units):");
        List<String> lowStockMfgs = analyticsService.getUniqueManufacturersWithLowStock(25);
        System.out.println("  Manufacturers: " + lowStockMfgs);

        System.out.println("\n[Report 3] Paginated Catalog View (Page 0, Size 3):");
        List<MedicineBatch> page0 = analyticsService.getPaginatedInventory(0, 3);
        for (MedicineBatch b : page0) {
            System.out.printf("  [Item] %s | %s | Qty: %d%n", b.getBatchCode(), b.getItem().getItemName(), b.getQuantity());
        }

        double totalVal = analyticsService.calculateTotalValuation();
        System.out.printf("\n[Financial Metric] Total Value of Active Stock: $%,.2f%n", totalVal);

        System.out.println("\n[Report 4] Storage Risk Assessment (Risk <= 0.40):");
        List<MedicalItem> sampleItems = Arrays.asList(
                new TabletMedicine("MED-AMX-500", "Amoxicillin", "Pfizer", 12.0, 10, true),
                new SyrupMedicine("MED-PCM-SYR", "Paracetamol Suspension", "GSK", 6.5, 100.0, true),
                new ColdChainVaccine("VAC-COVID-01", "mRNA Vaccine", "Moderna", 45.0, -20.0, -15.0)
        );
        List<MedicalItem> safeItems = GenericReportHelper.filterByRiskThreshold(sampleItems, 0.40);
        System.out.printf("  Filtered %d safe item(s) from %d items tested:%n", safeItems.size(), sampleItems.size());
        for (MedicalItem item : safeItems) {
            System.out.printf("  - %s (Risk: %.2f) | Storage: %s%n",
                    item.getItemName(), item.calculateStorageRisk(), item.getStorageInstructions());
        }

        GenericReportHelper.printBatchSummary(inventoryService.getAllBatches());

        InventoryResponse<List<MedicineBatch>> response = InventoryResponse.success("Fetched top expiring batches", topExpiring);
        System.out.printf("  Status Response: %s%n", response);
    }

    private static void handleIteratorPurgeAndTraversal() {
        System.out.println("\n--- Option 7: Clean Depleted Batches & View Transfer History ---");
        System.out.println("Cleans zero-quantity batches and displays historical transfer logs.\n");

        System.out.println("Cleaning zero-quantity depleted batches from inventory...");
        int purged = inventoryService.purgeDepletedBatchesWithIterator();
        System.out.printf("[INFO] Cleaned %d depleted batches from inventory.%n", purged);

        System.out.println("\nViewing Transfer History:");
        System.out.println("1. Forward Order (Oldest to Newest):");
        List<TransferRequest> forward = inventoryService.traverseTransferLogsWithListIterator(false);
        if (forward.isEmpty()) {
            System.out.println("  (No transfer history records yet. Perform a transfer in Option 5 first.)");
        } else {
            for (TransferRequest req : forward) {
                System.out.printf("  [Forward] Order #%d: Batch %s (%d units) | Status: %s%n",
                        req.getRequestId(), req.getBatchCode(), req.getQuantity(), req.getStatus());
            }

            System.out.println("\n2. Reverse Order (Newest to Oldest):");
            List<TransferRequest> reverse = inventoryService.traverseTransferLogsWithListIterator(true);
            for (TransferRequest req : reverse) {
                System.out.printf("  [Reverse] Order #%d: Batch %s (%d units) | Status: %s%n",
                        req.getRequestId(), req.getBatchCode(), req.getQuantity(), req.getStatus());
            }
        }
    }

    private static void handleMultithreadingAndConcurrency() {
        System.out.println("\n--- Option 8: Concurrent Transfer Simulations ---");
        System.out.println("Tests simultaneous requests, concurrent orders, and dispatch queuing.\n");

        System.out.println("Choose a test to run:");
        System.out.println("  [A] Run Concurrent Stock Claims Test (Without vs With Safety Lock)");
        System.out.println("  [B] Run Staff Order & Dispatch Queue Simulation");
        System.out.println("  [C] Check Background Expiry Monitor Status");
        System.out.print("Enter choice (A/B/C): ");
        String sub = scanner.nextLine().trim().toUpperCase();

        if ("A".equals(sub)) {

            ConcurrentStockTransferSimulation.runSimulation();
        } else if ("B".equals(sub)) {
            System.out.println("\nStarting Staff & Dispatch Queue test (Buffer capacity = 3)...");
            TransferBuffer buffer = new TransferBuffer(3);

            List<TransferRequest> staff1Requests = Arrays.asList(
                    new TransferRequest(801, 101, 102, "MED-2026-B101", 15, TransferUrgency.EMERGENCY),
                    new TransferRequest(802, 103, 101, "MED-2026-B103", 20, TransferUrgency.ROUTINE)
            );
            List<TransferRequest> staff2Requests = Arrays.asList(
                    new TransferRequest(803, 104, 102, "MED-2026-B105", 10, TransferUrgency.EMERGENCY),
                    new TransferRequest(804, 102, 103, "MED-2026-B102", 25, TransferUrgency.ROUTINE)
            );

            PharmacyStaffProducer p1 = new PharmacyStaffProducer("Staff-Manhattan", buffer, staff1Requests);
            PharmacyStaffProducer p2 = new PharmacyStaffProducer("Staff-Brooklyn", buffer, staff2Requests);
            DispatchCoordinatorConsumer c1 = new DispatchCoordinatorConsumer("Coordinator-Alex", buffer, redistributionService);

            Thread producerThread1 = new Thread(p1, "Producer-1");
            Thread producerThread2 = new Thread(p2, "Producer-2");
            Thread consumerThread = new Thread(c1, "Consumer-Main");

            consumerThread.start();
            producerThread1.start();
            producerThread2.start();

            try {

                producerThread1.join();
                producerThread2.join();

                Thread.sleep(600);
                buffer.shutdown();

                consumerThread.join();

                System.out.println("\n[SUCCESS] Staff & Dispatch Queue simulation finished.");
                System.out.printf("[INFO] Total orders processed: %d%n", c1.getProcessedCount());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

        } else if ("C".equals(sub)) {
            System.out.printf("[Status] Background Expiry Scanner is active: %b%n", expiryDaemon.isRunning());
            System.out.println("The background scanner monitors near-expiry stock every 5 seconds.");
        }
    }

    private static void handleDatabaseOperations() {
        System.out.println("\n--- Option 9: Database Operations & Transactions ---");
        System.out.println("Connects to MySQL database to query batches and execute atomic transfer transactions.\n");

        System.out.printf("Database URL: %s%n", DBConnection.getJdbcUrl());
        boolean dbLive = DBConnection.isDatabaseAvailable();

        if (!dbLive) {
            String connError = DBConnection.testConnectionError();
            System.out.printf("Connection Status: [OFFLINE] %s%n",
                    (connError != null ? connError : "Unable to connect to MySQL database"));

            System.out.print("\nWould you like to enter your MySQL username/password? (Y/N): ");
            String promptCreds = scanner.nextLine().trim().toUpperCase();
            if ("Y".equals(promptCreds)) {
                System.out.print("Enter MySQL Username [default: " + DBConnection.getUsername() + "]: ");
                String u = scanner.nextLine().trim();
                System.out.print("Enter MySQL Password: ");
                String p = scanner.nextLine();
                DBConnection.setCredentials(u.isEmpty() ? DBConnection.getUsername() : u, p);

                dbLive = DBConnection.isDatabaseAvailable();
                if (dbLive) {
                    System.out.println("[SUCCESS] Connected to MySQL successfully!");
                    inventoryService.initialize();
                } else {
                    String err = DBConnection.testConnectionError();
                    System.out.printf("[ERROR] Connection failed: %s%n", err != null ? err : "Unknown authentication error");
                    return;
                }
            } else {
                System.out.println("\n[Note] You can also start MySQL and supply credentials via environment variables:");
                System.out.println("  DB_USER=root DB_PASS=yourpassword ./build_and_run.sh");
                return;
            }
        } else {
            System.out.println("Connection Status: [ONLINE] Connected to MySQL");
        }

        try {
            List<MedicineBatch> dbBatches = batchDAO.findAllBatches();
            if (dbBatches.isEmpty()) {
                System.out.print("\nDatabase table 'medicine_batches' is empty or not initialized. Initialize from schema.sql now? (Y/N): ");
                String initChoice = scanner.nextLine().trim().toUpperCase();
                if ("Y".equals(initChoice)) {
                    boolean initOk = DBConnection.initializeSchema("schema.sql");
                    if (initOk) {
                        System.out.println("[SUCCESS] Database schema and sample batches initialized from schema.sql!");
                        inventoryService.initialize();
                        dbBatches = batchDAO.findAllBatches();
                    } else {
                        System.out.println("[ERROR] Could not automatically run schema.sql. Please import schema.sql into MySQL.");
                    }
                }
            }

            System.out.println("\nFetching records via BatchDAO.findAllBatches()...");
            System.out.printf("Retrieved %d batch(es) from database.%n", dbBatches.size());
            for (MedicineBatch b : dbBatches) {
                System.out.printf("  * Batch: %s | Item: %s | Qty: %d | Expiry: %s | Cost: $%.2f%n",
                        b.getBatchCode(), b.getItem().getItemName(), b.getQuantity(), b.getExpiryDate(), b.getPurchaseCost());
            }

            System.out.println("\nTesting atomic transfer transaction (commit/rollback)...");
            boolean txSuccess = transferDAO.executeAtomicTransferTransaction(
                    101, 102, "MED-2026-B101", 10, TransferUrgency.EMERGENCY, "Test transfer"
            );
            if (txSuccess) {
                System.out.println("[SUCCESS] Transaction committed successfully.");
            } else {
                System.out.println("[FAILED] Transaction rolled back: insufficient stock or batch not found.");
            }
        } catch (SQLException e) {
            System.out.printf("[DATABASE ERROR] %s%n", e.getMessage());
        }
    }

    private static void handleFileHandlingAndStreams() {
        System.out.println("\n--- Option 10: File Operations ---");
        System.out.println("Handles CSV file reading, writing wastage reports, binary backup, and command scripts.\n");

        String csvPath = "data/incoming_stock.csv";
        String rejectedPath = "data/rejected_records.txt";
        String wastagePath = "data/wastage_report.csv";
        String backupPath = "data/backup_report.dat";
        String scriptPath = "data/batch_commands.txt";

        System.out.println("Select File Operation:");
        System.out.println("  1. Import Incoming Stock from CSV");
        System.out.println("  2. Export Wastage Report & Binary Backup");
        System.out.println("  3. Run Batch Restock Script");
        System.out.print("Enter choice (1-3): ");
        String fChoice = scanner.nextLine().trim();

        try {
            switch (fChoice) {
                case "1" -> {
                    System.out.printf("Reading '%s'...%n", csvPath);
                    List<MedicineBatch> imported = FileDataHandler.importIncomingStock(csvPath, rejectedPath);
                    System.out.printf("[SUCCESS] Imported %d valid batches from CSV.%n", imported.size());
                    for (MedicineBatch b : imported) {
                        inventoryService.addBatch(b, 2, 1);
                    }
                    System.out.printf("[INFO] Malformed or expired records were logged to '%s'.%n", rejectedPath);
                }
                case "2" -> {
                    System.out.printf("Exporting near-expiry batches to '%s'...%n", wastagePath);
                    FileDataHandler.exportWastageReport(inventoryService.getAllBatches(), wastagePath);
                    System.out.println("[SUCCESS] Wastage report exported.");

                    System.out.printf("Creating binary backup at '%s'...%n", backupPath);
                    FileDataHandler.backupReportBinary(wastagePath, backupPath);
                    System.out.println("[SUCCESS] Binary backup file created.");
                }
                case "3" -> {
                    System.out.printf("Parsing script '%s'...%n", scriptPath);
                    int count = FileDataHandler.executeBatchCommandScript(scriptPath, inventoryService);
                    System.out.printf("[SUCCESS] Executed %d restock command(s) successfully.%n", count);
                }
                default -> System.out.println("[ERROR] Invalid choice. Please enter 1, 2, or 3.");
            }
        } catch (IOException e) {
            System.out.printf("[FILE ERROR] %s%n", e.getMessage());
        }
    }

    private static void handleRegisterNewPharmacy() {
        System.out.println("\n--- Option 11: Register New Pharmacy ---");
        System.out.println("Creates a new pharmacy node and persists it to MySQL.\n");

        try {
            System.out.print("Enter Pharmacy ID (e.g. 105, or 0 for auto-ID): ");
            int id = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Enter Pharmacy Name: ");
            String name = scanner.nextLine().trim();

            System.out.print("Enter License Number (e.g. LIC-NY-9025): ");
            String license = scanner.nextLine().trim();

            System.out.print("Enter City: ");
            String city = scanner.nextLine().trim();

            System.out.print("Enter Contact Number: ");
            String contact = scanner.nextLine().trim();

            if (name.isEmpty() || license.isEmpty() || city.isEmpty() || contact.isEmpty()) {
                System.out.println("[ERROR] All fields are required.");
                return;
            }

            Pharmacy pharmacy = new Pharmacy(id, name, license, city, contact);
            if (inventoryService.registerPharmacy(pharmacy)) {
                System.out.printf("[SUCCESS] Registered pharmacy %s (ID: %d).%n",
                        pharmacy.getName(), pharmacy.getId());
            } else {
                System.out.println("[ERROR] Could not register pharmacy (duplicate ID/license or DB error).");
            }
        } catch (NumberFormatException e) {
            System.out.println("[ERROR] Pharmacy ID must be a valid integer.");
        }
    }

    private static void handleAddNewMedicine() {
        System.out.println("\n--- Option 12: Add New Medicine to Catalog ---");
        System.out.println("Adds a new medicine definition and persists it to MySQL.\n");

        try {
            System.out.print("Enter Item Code (e.g. MED-IBU-400): ");
            String itemCode = scanner.nextLine().trim().toUpperCase();

            System.out.print("Enter Medicine Name: ");
            String itemName = scanner.nextLine().trim();

            System.out.print("Enter Manufacturer: ");
            String manufacturer = scanner.nextLine().trim();

            System.out.print("Select Type ([1] Tablet, [2] Syrup, [3] Vaccine): ");
            String typeChoice = scanner.nextLine().trim();

            System.out.print("Enter Base Price ($): ");
            double basePrice = Double.parseDouble(scanner.nextLine().trim());

            if (itemCode.isEmpty() || itemName.isEmpty() || manufacturer.isEmpty() || basePrice < 0) {
                System.out.println("[ERROR] Invalid medicine details.");
                return;
            }

            MedicalItem item = switch (typeChoice) {
                case "1" -> new TabletMedicine(itemCode, itemName, manufacturer, basePrice, 10, false);
                case "2" -> new SyrupMedicine(itemCode, itemName, manufacturer, basePrice, 100.0, true);
                case "3" -> new ColdChainVaccine(itemCode, itemName, manufacturer, basePrice, 2.0, 8.0);
                default -> null;
            };

            if (item == null) {
                System.out.println("[ERROR] Invalid type choice. Enter 1, 2, or 3.");
                return;
            }

            if (inventoryService.addMedicine(item)) {
                System.out.printf("[SUCCESS] Added medicine %s (%s) to catalog.%n",
                        item.getItemName(), item.getItemCode());
            } else {
                System.out.println("[ERROR] Could not add medicine (duplicate item code or DB error).");
            }
        } catch (NumberFormatException e) {
            System.out.println("[ERROR] Base Price must be a valid number.");
        }
    }

    private static void handleAddNewMedicineBatch() {
        System.out.println("\n--- Option 13: Add New Medicine Batch ---");
        System.out.println("Creates a new physical inventory batch and persists it to MySQL.\n");
        printAvailableMedicines();
        printAvailablePharmacies();

        try {
            System.out.print("Enter Batch Code (format MED-YYYY-BXXX, e.g. MED-2026-B201): ");
            String rawCode = scanner.nextLine().trim();
            String batchCode = BatchCodeValidator.validate(rawCode);

            System.out.print("Enter Item Code from Catalog (e.g. MED-AMX-500): ");
            String itemCode = scanner.nextLine().trim().toUpperCase();
            Optional<MedicalItem> itemOpt = inventoryService.findMedicineByCode(itemCode);
            if (itemOpt.isEmpty()) {
                System.out.println("[ERROR] Item Code not found in catalog. Add it via Option 12 first.");
                return;
            }

            System.out.print("Enter Pharmacy ID (e.g. 101): ");
            int pharmacyId = Integer.parseInt(scanner.nextLine().trim());
            if (!inventoryService.getPharmacyRegistry().containsKey(pharmacyId)) {
                System.out.println("[ERROR] Pharmacy ID not found. Register it via Option 11 first.");
                return;
            }

            System.out.print("Enter Quantity: ");
            int quantity = Integer.parseInt(scanner.nextLine().trim());
            if (quantity <= 0) {
                System.out.println("[ERROR] Quantity must be greater than zero.");
                return;
            }

            System.out.print("Enter Manufacturing Date (YYYY-MM-DD): ");
            LocalDate mfgDate = LocalDate.parse(scanner.nextLine().trim());

            System.out.print("Enter Expiry Date (YYYY-MM-DD): ");
            LocalDate expDate = LocalDate.parse(scanner.nextLine().trim());
            if (!expDate.isAfter(mfgDate)) {
                System.out.println("[ERROR] Expiry Date must be after Manufacturing Date.");
                return;
            }

            System.out.print("Enter Purchase Cost ($): ");
            double cost = Double.parseDouble(scanner.nextLine().trim());

            System.out.print("Enter Warehouse Rack Aisle (0-3, or ENTER for auto): ");
            String aisleIn = scanner.nextLine().trim();
            int aisle = aisleIn.isEmpty() ? 0 : Integer.parseInt(aisleIn);

            System.out.print("Enter Warehouse Rack Shelf (0-5, or ENTER for auto): ");
            String shelfIn = scanner.nextLine().trim();
            int shelf = shelfIn.isEmpty() ? 0 : Integer.parseInt(shelfIn);

            MedicineBatch batch = new MedicineBatch(
                    batchCode, itemOpt.get(), pharmacyId, quantity, mfgDate, expDate, cost
            );
            inventoryService.addBatch(batch, aisle, shelf);
            System.out.printf("[SUCCESS] Batch %s (Qty: %d) saved for Pharmacy #%d.%n",
                    batchCode, quantity, pharmacyId);
        } catch (InvalidBatchFormatException e) {
            System.out.printf("[INVALID BATCH CODE] %s%n", e.getMessage());
        } catch (java.time.format.DateTimeParseException e) {
            System.out.println("[ERROR] Invalid date format. Use YYYY-MM-DD (e.g. 2026-12-31).");
        } catch (NumberFormatException e) {
            System.out.println("[ERROR] Numeric field (Pharmacy ID, Quantity, Cost, Aisle/Shelf) is invalid.");
        }
    }

    private static void printAvailablePharmacies() {
        System.out.println("Available Pharmacies:");
        for (Pharmacy p : inventoryService.getPharmacyRegistry().values()) {
            System.out.printf("  - ID %d: %s (%s)%n", p.getId(), p.getName(), p.getCity());
        }
        System.out.println();
    }

    private static void printAvailableMedicines() {
        System.out.println("Available Medicines:");
        for (MedicalItem m : inventoryService.getMedicineCatalog()) {
            System.out.printf("  - %s: %s (%s)%n", m.getItemCode(), m.getItemName(), m.getManufacturer());
        }
        System.out.println();
    }

    private static void printAvailableBatches() {
        System.out.println("Available Batches:");
        for (MedicineBatch b : inventoryService.getMasterBatchList()) {
            System.out.printf("  - %s | Pharm %d | %s | Qty: %d | Exp: %s%n",
                    b.getBatchCode(), b.getPharmacyId(),
                    b.getItem() != null ? b.getItem().getItemCode() : "N/A",
                    b.getQuantity(), b.getExpiryDate());
        }
        System.out.println();
    }

    private static void handleEditOrDeleteMenu() {
        System.out.println("\n--- Option 14: Edit / Delete Pharmacy, Medicine, or Batch ---");
        System.out.println("  1. Edit Pharmacy");
        System.out.println("  2. Delete Pharmacy");
        System.out.println("  3. Edit Medicine");
        System.out.println("  4. Delete Medicine");
        System.out.println("  5. Edit Batch");
        System.out.println("  6. Delete Batch");
        System.out.print("Choose an action (1-6): ");
        String sub = scanner.nextLine().trim();

        try {
            switch (sub) {
                case "1" -> {
                    printAvailablePharmacies();
                    System.out.print("Enter Pharmacy ID to edit: ");
                    int id = Integer.parseInt(scanner.nextLine().trim());
                    Pharmacy existing = inventoryService.getPharmacyRegistry().get(id);
                    if (existing == null) {
                        System.out.println("[ERROR] Pharmacy not found.");
                        return;
                    }
                    System.out.printf("New Name (ENTER to keep '%s'): ", existing.getName());
                    String name = scanner.nextLine().trim();
                    if (!name.isEmpty()) existing.setName(name);
                    System.out.printf("New City (ENTER to keep '%s'): ", existing.getCity());
                    String city = scanner.nextLine().trim();
                    if (!city.isEmpty()) existing.setCity(city);
                    System.out.printf("New Contact (ENTER to keep '%s'): ", existing.getContactNumber());
                    String contact = scanner.nextLine().trim();
                    if (!contact.isEmpty()) existing.setContactNumber(contact);
                    new com.medichain.dao.PharmacyDAO().updatePharmacy(existing);
                    System.out.println("[SUCCESS] Pharmacy updated.");
                }
                case "2" -> {
                    printAvailablePharmacies();
                    System.out.print("Enter Pharmacy ID to delete: ");
                    int id = Integer.parseInt(scanner.nextLine().trim());
                    if (new com.medichain.dao.PharmacyDAO().deletePharmacy(id)) {
                        inventoryService.getPharmacyRegistry().remove(id);
                        System.out.println("[SUCCESS] Pharmacy deleted.");
                    } else {
                        System.out.println("[ERROR] Pharmacy not found.");
                    }
                }
                case "3" -> {
                    printAvailableMedicines();
                    System.out.print("Enter Item Code to edit: ");
                    String code = scanner.nextLine().trim().toUpperCase();
                    Optional<MedicalItem> opt = inventoryService.findMedicineByCode(code);
                    if (opt.isEmpty()) {
                        System.out.println("[ERROR] Medicine not found.");
                        return;
                    }
                    MedicalItem item = opt.get();
                    System.out.printf("New Name (ENTER to keep '%s'): ", item.getItemName());
                    String name = scanner.nextLine().trim();
                    if (!name.isEmpty()) item.setItemName(name);
                    System.out.printf("New Base Price (ENTER to keep %.2f): ", item.getBasePrice());
                    String priceIn = scanner.nextLine().trim();
                    if (!priceIn.isEmpty()) item.setBasePrice(Double.parseDouble(priceIn));
                    new com.medichain.dao.MedicineDAO().updateMedicine(item);
                    System.out.println("[SUCCESS] Medicine updated.");
                }
                case "4" -> {
                    printAvailableMedicines();
                    System.out.print("Enter Item Code to delete: ");
                    String code = scanner.nextLine().trim().toUpperCase();
                    if (new com.medichain.dao.MedicineDAO().deleteMedicine(code)) {
                        inventoryService.getMedicineCatalog().removeIf(m -> m.getItemCode().equalsIgnoreCase(code));
                        System.out.println("[SUCCESS] Medicine deleted.");
                    } else {
                        System.out.println("[ERROR] Medicine not found.");
                    }
                }
                case "5" -> {
                    printAvailableBatches();
                    System.out.print("Enter Batch Code to edit: ");
                    String batchCode = scanner.nextLine().trim();
                    System.out.print("Enter Pharmacy ID: ");
                    int pharmId = Integer.parseInt(scanner.nextLine().trim());
                    MedicineBatch target = inventoryService.getMasterBatchList().stream()
                            .filter(b -> b.getBatchCode().equalsIgnoreCase(batchCode) && b.getPharmacyId() == pharmId)
                            .findFirst().orElse(null);
                    if (target == null) {
                        System.out.println("[ERROR] Batch not found.");
                        return;
                    }
                    System.out.printf("New Quantity (ENTER to keep %d): ", target.getQuantity());
                    String qtyIn = scanner.nextLine().trim();
                    if (!qtyIn.isEmpty()) target.setQuantity(Integer.parseInt(qtyIn));
                    System.out.printf("New Purchase Cost (ENTER to keep %.2f): ", target.getPurchaseCost());
                    String costIn = scanner.nextLine().trim();
                    if (!costIn.isEmpty()) target.setPurchaseCost(Double.parseDouble(costIn));
                    new com.medichain.dao.BatchDAO().updateBatch(target);
                    System.out.println("[SUCCESS] Batch updated.");
                }
                case "6" -> {
                    printAvailableBatches();
                    System.out.print("Enter Batch Code to delete: ");
                    String batchCode = scanner.nextLine().trim();
                    System.out.print("Enter Pharmacy ID: ");
                    int pharmId = Integer.parseInt(scanner.nextLine().trim());
                    if (new com.medichain.dao.BatchDAO().deleteBatch(batchCode, pharmId)) {
                        inventoryService.getMasterBatchList().removeIf(
                                b -> b.getBatchCode().equalsIgnoreCase(batchCode) && b.getPharmacyId() == pharmId);
                        System.out.println("[SUCCESS] Batch deleted.");
                    } else {
                        System.out.println("[ERROR] Batch not found.");
                    }
                }
                default -> System.out.println("[ERROR] Invalid choice.");
            }
        } catch (Exception e) {
            System.out.println("[ERROR] Operation failed: " + e.getMessage());
        }
    }
}
