package com.medichain.util;

import com.medichain.model.MedicineBatch;
import com.medichain.model.Pharmacy;
import com.medichain.model.Redistributable;
import com.medichain.model.TransferRequest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ConsoleReceiptBuilder {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ConsoleReceiptBuilder() {}

    public static String buildTransferManifest(TransferRequest request, MedicineBatch batch,
                                               Pharmacy sourcePharmacy, Pharmacy destPharmacy) {
        StringBuilder sb = new StringBuilder();
        double basePrice = batch.getItem() != null ? batch.getItem().getBasePrice() : batch.getPurchaseCost();
        double discountPercent = 0.0;

        if (batch.getItem() instanceof Redistributable) {
            discountPercent = ((Redistributable) batch.getItem()).calculateTransferDiscount();
        }

        double discountedUnitPrice = basePrice * (1.0 - discountPercent);
        double totalValue = discountedUnitPrice * request.getQuantity();

        sb.append("\n================================================================================\n");
        sb.append("                  MEDICHAIN INTER-PHARMACY DISPATCH MANIFEST                    \n");
        sb.append("================================================================================\n");
        sb.append(String.format(" Transfer Order ID : #%05d\n", request.getRequestId()));
        sb.append(String.format(" Priority Level    : %s\n", request.getUrgency()));
        sb.append(String.format(" Dispatch Status   : %s\n", request.getStatus()));
        sb.append(String.format(" Timestamp         : %s\n", LocalDateTime.now().format(DATE_TIME_FORMATTER)));
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(String.format(" Source Facility   : [ID %d] %s (%s)\n",
                sourcePharmacy.getId(), sourcePharmacy.getName(), sourcePharmacy.getCity()));
        sb.append(String.format(" Dest. Facility    : [ID %d] %s (%s)\n",
                destPharmacy.getId(), destPharmacy.getName(), destPharmacy.getCity()));
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(" PHARMACEUTICAL ITEM DETAILS:\n");
        sb.append(String.format("   Batch Code      : %s\n", batch.getBatchCode()));
        sb.append(String.format("   Medicine Name   : %s\n", batch.getItem() != null ? batch.getItem().getItemName() : "N/A"));
        sb.append(String.format("   Manufacturer    : %s\n", batch.getItem() != null ? batch.getItem().getManufacturer() : "N/A"));
        sb.append(String.format("   Units Shipped   : %d units\n", request.getQuantity()));
        sb.append(String.format("   Expiry Date     : %s (%d days remaining)\n", batch.getExpiryDate(), batch.getDaysUntilExpiry()));
        sb.append(String.format("   Storage Guide   : %s\n", batch.getItem() != null ? batch.getItem().getStorageInstructions() : "Standard"));
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(String.format(" Base Unit Price   : $%.2f\n", basePrice));
        sb.append(String.format(" Transfer Discount : %.1f%% (Clearance Incentive)\n", discountPercent * 100.0));
        sb.append(String.format(" Net Unit Price    : $%.2f\n", discountedUnitPrice));
        sb.append(String.format(" TOTAL SHIP VALUE  : $%,.2f\n", totalValue));
        sb.append("================================================================================\n");

        return sb.toString();
    }
}
