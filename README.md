# MediChain — Smart Pharmaceutical Inventory & Redistribution System

MediChain is a Java 21+ console application with MySQL 8.0+ JDBC persistence for managing pharmacy networks, medicine master catalogs, FEFO (First-Expiry-First-Out) batch inventory, dispensing, and inter-pharmacy stock redistribution.

## Features

- **MySQL 8.0+ Write-Through Persistence**: All pharmacies, medicines, batches, and transfer transactions persist to MySQL via `PharmacyDAO`, `MedicineDAO`, `BatchDAO`, and `TransferDAO`.
- **Automatic First-Time Database Setup**: On startup, `InventoryService.initialize()` connects to MySQL using `config.properties` and automatically initializes `medichaindb` from `schema.sql` if the database does not exist yet (with an in-memory fallback when offline).
- **FEFO Expiry Management**: Tracks batches in a `TreeSet` ordered by earliest expiration date, plus a background `ExpiryMonitorDaemon` thread.
- **Smart Surplus-to-Shortage Redistribution**: Pairs near-expiry surplus stock with pharmacies facing shortages using a `PriorityQueue` (`EMERGENCY` over `ROUTINE`) and atomic JDBC transactions (`commit` / `rollback`).
- **Interactive Console Menus**:
  - `1`: View Registered Pharmacies, Medicine Catalog, & Warehouse Rack Layout
  - `2`: Validate Batch Code Format (`MED-YYYY-BXXX`)
  - `3`: View Inventory in Expiry Order (FEFO)
  - `4`: Dispense Medicine to Patient / Ward
  - `5`: Transfer Medicine Between Pharmacies
  - `6`: View Stock Analytics & Reports
  - `7`: Clean Depleted Batches & View Transfer History
  - `8`: Run Concurrent Transfer Simulations
  - `9`: Database Operations & Transactions
  - `10`: File Operations (CSV Import, Wastage Export, Binary Backup, Script Runner)
  - `11`: Register New Pharmacy
  - `12`: Add New Medicine to Catalog
  - `13`: Add New Medicine Batch

## Project Structure

```texts
.
├── build_and_run.sh
├── config.properties
├── schema.sql
├── data/
│   ├── batch_commands.txt
│   ├── incoming_stock.csv
│   └── rejected_records.txt
├── lib/
│   └── mysql-connector-j-8.4.0.jar
└── src/com/medichain/
    ├── dao/        # DBConnection, PharmacyDAO, MedicineDAO, BatchDAO, TransferDAO
    ├── exception/  # ExpiredBatchException, InsufficientStockException, InvalidBatchFormatException
    ├── main/       # Main console UI
    ├── model/      # Pharmacy, MedicalItem, TabletMedicine, SyrupMedicine, ColdChainVaccine, MedicineBatch, TransferRequest, WarehouseRack
    ├── service/    # InventoryService, RedistributionService, AnalyticsService, InventoryResponse
    ├── thread/     # ExpiryMonitorDaemon, ConcurrentStockTransferSimulation, TransferBuffer, Producer/Consumer
    └── util/       # AuditLogger, BatchCodeValidator, ConsoleReceiptBuilder, ConsoleTablePrinter, FileDataHandler, GenericReportHelper
```

## Prerequisites

- **Java**: JDK 21 or newer
- **MySQL**: MySQL 8.0+ (optional; falls back to in-memory sample data if offline)

## Configuration & Running

1. Update MySQL credentials in `config.properties` if needed:
   ```properties
   db.url=jdbc:mysql://localhost:3306/medichaindb?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.user=root
   db.password=
   ```
2. Build and run:
   ```bash
   bash build_and_run.sh
   ```

## Inspecting the Database in MySQL

```sql
USE medichaindb;
SELECT * FROM pharmacies;
SELECT * FROM medicines;
SELECT * FROM medicine_batches ORDER BY expiry_date ASC;
SELECT * FROM transfer_requests ORDER BY request_id DESC;
```
