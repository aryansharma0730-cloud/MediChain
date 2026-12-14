package com.medichain.util;

import com.medichain.exception.InvalidBatchFormatException;
import com.medichain.model.MedicineBatch;
import com.medichain.model.TabletMedicine;
import com.medichain.service.InventoryService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StreamTokenizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public final class FileDataHandler {
    private FileDataHandler() {}

    public static List<MedicineBatch> importIncomingStock(String csvPath, String rejectedLogPath) throws IOException {
        List<MedicineBatch> validBatches = new ArrayList<>();
        File csvFile = new File(csvPath);
        if (!csvFile.exists()) {
            System.err.println("[File Warning] CSV import file not found: " + csvPath);
            return validBatches;
        }

        File rejectedFile = new File(rejectedLogPath);
        if (rejectedFile.getParentFile() != null && !rejectedFile.getParentFile().exists()) {
            rejectedFile.getParentFile().mkdirs();
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(csvFile));
             BufferedWriter rejectWriter = new BufferedWriter(new FileWriter(rejectedFile, true))) {

            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();

                if (line.isEmpty() || line.startsWith("#") || (lineNumber == 1 && line.toLowerCase().startsWith("batchcode"))) {
                    continue;
                }

                String[] tokens = line.split(",");
                if (tokens.length < 9) {
                    rejectWriter.write(String.format("Line %d [MALFORMED]: Insufficient columns (%d/9) -> %s\n",
                            lineNumber, tokens.length, line));
                    continue;
                }

                try {
                    String rawBatchCode = tokens[0].trim();
                    String validatedCode = BatchCodeValidator.validate(rawBatchCode);

                    String itemCode = tokens[1].trim();
                    String itemName = tokens[2].trim();
                    String mfg = tokens[3].trim();
                    double price = Double.parseDouble(tokens[4].trim());
                    int pharmId = Integer.parseInt(tokens[5].trim());
                    int qty = Integer.parseInt(tokens[6].trim());
                    LocalDate mfgDate = LocalDate.parse(tokens[7].trim());
                    LocalDate expDate = LocalDate.parse(tokens[8].trim());

                    if (qty <= 0) {
                        rejectWriter.write(String.format("Line %d [REJECTED]: Non-positive quantity %d for %s\n",
                                lineNumber, qty, rawBatchCode));
                        continue;
                    }

                    if (expDate.isBefore(LocalDate.now())) {
                        rejectWriter.write(String.format("Line %d [EXPIRED]: Batch %s already expired on %s\n",
                                lineNumber, rawBatchCode, expDate));
                        continue;
                    }

                    TabletMedicine item = new TabletMedicine(itemCode, itemName, mfg, price, 10, false);
                    MedicineBatch batch = new MedicineBatch(validatedCode, item, pharmId, qty, mfgDate, expDate, price);
                    validBatches.add(batch);

                } catch (InvalidBatchFormatException | NumberFormatException | DateTimeParseException e) {
                    rejectWriter.write(String.format("Line %d [ERROR]: %s -> %s\n", lineNumber, e.getMessage(), line));
                }
            }
        }

        return validBatches;
    }

    public static void exportWastageReport(List<MedicineBatch> batches, String exportPath) throws IOException {
        File file = new File(exportPath);
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("BatchCode,ItemCode,ItemName,Manufacturer,PharmacyID,Quantity,ExpiryDate,DaysRemaining,FinancialRiskValue");
            writer.newLine();

            for (MedicineBatch b : batches) {
                double riskVal = b.getQuantity() * b.getPurchaseCost();
                String line = String.format("%s,%s,%s,%s,%d,%d,%s,%d,%.2f",
                        b.getBatchCode(),
                        b.getItem() != null ? b.getItem().getItemCode() : "N/A",
                        b.getItem() != null ? b.getItem().getItemName() : "N/A",
                        b.getItem() != null ? b.getItem().getManufacturer() : "N/A",
                        b.getPharmacyId(),
                        b.getQuantity(),
                        b.getExpiryDate(),
                        b.getDaysUntilExpiry(),
                        riskVal
                );
                writer.write(line);
                writer.newLine();
            }
        }
    }

    public static void backupReportBinary(String sourceReportPath, String backupDatPath) throws IOException {
        File source = new File(sourceReportPath);
        if (!source.exists()) {
            throw new IOException("Source file does not exist: " + sourceReportPath);
        }

        File backup = new File(backupDatPath);
        if (backup.getParentFile() != null && !backup.getParentFile().exists()) {
            backup.getParentFile().mkdirs();
        }

        try (FileInputStream fis = new FileInputStream(source);
             FileOutputStream fos = new FileOutputStream(backup)) {

            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
            fos.flush();
        }
    }

    public static int executeBatchCommandScript(String scriptPath, InventoryService inventoryService) throws IOException {
        File file = new File(scriptPath);
        if (!file.exists()) {
            System.err.println("[File Warning] Command script not found: " + scriptPath);
            return 0;
        }

        int executedCount = 0;
        try (FileReader fr = new FileReader(file);
             BufferedReader br = new BufferedReader(fr)) {

            StreamTokenizer tokenizer = new StreamTokenizer(br);
            tokenizer.eolIsSignificant(true);
            tokenizer.commentChar('#');
            tokenizer.wordChars('-', '-');
            tokenizer.wordChars('_', '_');

            String command = null;
            String batchCode = null;
            int quantity = 0;

            int token;
            while ((token = tokenizer.nextToken()) != StreamTokenizer.TT_EOF) {
                if (token == StreamTokenizer.TT_WORD) {
                    if (command == null) {
                        command = tokenizer.sval.toUpperCase();
                    } else if (batchCode == null) {
                        batchCode = tokenizer.sval.toUpperCase();
                    }
                } else if (token == StreamTokenizer.TT_NUMBER) {
                    quantity = (int) tokenizer.nval;
                } else if (token == StreamTokenizer.TT_EOL) {

                    if ("RESTOCK".equals(command) && batchCode != null && quantity > 0) {
                        boolean updated = inventoryService.restockBatchDirect(batchCode, quantity);
                        if (updated) {
                            executedCount++;
                            AuditLogger.log("StreamTokenizer", "RESTOCK_COMMAND",
                                    String.format("Added %d units to %s", quantity, batchCode));
                        }
                    }

                    command = null;
                    batchCode = null;
                    quantity = 0;
                }
            }

            if ("RESTOCK".equals(command) && batchCode != null && quantity > 0) {
                if (inventoryService.restockBatchDirect(batchCode, quantity)) {
                    executedCount++;
                }
            }
        }

        return executedCount;
    }
}
