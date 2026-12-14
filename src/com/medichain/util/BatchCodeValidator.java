package com.medichain.util;

import com.medichain.exception.InvalidBatchFormatException;

public final class BatchCodeValidator {

    private static final String BATCH_CODE_REGEX = "^MED-\\d{4}-B\\d{3,4}$";

    private BatchCodeValidator() {}

    public static String validate(String batchCode) throws InvalidBatchFormatException {
        if (batchCode == null || batchCode.trim().isEmpty()) {
            throw new InvalidBatchFormatException("NULL/EMPTY", "Batch code cannot be empty.");
        }

        String trimmed = batchCode.trim().toUpperCase();

        if (!trimmed.startsWith("MED-")) {
            throw new InvalidBatchFormatException(trimmed, "Must start with pharmaceutical prefix 'MED-'.");
        }

        String[] tokens = trimmed.split("-");
        if (tokens.length != 3) {
            throw new InvalidBatchFormatException(trimmed, "Must consist of 3 segments separated by hyphens (MED-YYYY-BXXX).");
        }

        try {
            int year = Integer.parseInt(tokens[1]);
            if (year < 2020 || year > 2035) {
                throw new InvalidBatchFormatException(trimmed, String.format("Year %d is out of valid operational range (2020-2035).", year));
            }
        } catch (NumberFormatException e) {
            throw new InvalidBatchFormatException(trimmed, "Year segment must be numeric (e.g., 2026).");
        }

        if (!tokens[2].startsWith("B") || tokens[2].length() < 2) {
            throw new InvalidBatchFormatException(trimmed, "Batch identifier segment must start with 'B' followed by digits (e.g., B101).");
        }

        if (!trimmed.matches(BATCH_CODE_REGEX)) {
            throw new InvalidBatchFormatException(trimmed, "Does not match regular expression ^MED-\\d{4}-B\\d{3,4}$");
        }

        return trimmed;
    }

    public static void demonstrateStringPoolMechanics() {
        System.out.println("\n--- String Memory & Comparison Diagnostics (equals vs ==) ---");

        String literal1 = "MED-2026-B101";
        String literal2 = "MED-2026-B101";

        String heapString = new String("MED-2026-B101");

        String internedString = heapString.intern();

        System.out.println("String literal1 = \"MED-2026-B101\";");
        System.out.println("String literal2 = \"MED-2026-B101\";");
        System.out.println("String heapString = new String(\"MED-2026-B101\");");
        System.out.println("String internedString = heapString.intern();");

        System.out.println("literal1 == literal2           : " + (literal1 == literal2) + " (Identical memory reference)");
        System.out.println("literal1 == heapString         : " + (literal1 == heapString) + " (Separate allocated instances)");
        System.out.println("literal1.equals(heapString)    : " + literal1.equals(heapString) + " (Identical character sequence via .equals())");
        System.out.println("literal1 == internedString     : " + (literal1 == internedString) + " (Canonical memory reference via .intern())");

        String original = "MED-2026";
        String modified = original.concat("-B101");
        System.out.println("original: '" + original + "', modified: '" + modified + "' (String is immutable: original remains unchanged)");
        System.out.println("---------------------------------------------------------------------------\n");
    }
}
