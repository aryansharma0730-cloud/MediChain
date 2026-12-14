package com.medichain.exception;

public class InvalidBatchFormatException extends Exception {
    private final String invalidCode;

    public InvalidBatchFormatException(String invalidCode) {
        super(String.format("Invalid batch code '%s'. Expected format: MED-YYYY-BXXX (e.g. MED-2026-B101).",
                invalidCode));
        this.invalidCode = invalidCode;
    }

    public InvalidBatchFormatException(String invalidCode, String reason) {
        super(String.format("Invalid batch code '%s': %s (Expected format: MED-YYYY-BXXX)",
                invalidCode, reason));
        this.invalidCode = invalidCode;
    }

    public String getInvalidCode() {
        return invalidCode;
    }
}
