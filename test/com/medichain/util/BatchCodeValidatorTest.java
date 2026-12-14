package com.medichain.util;

import com.medichain.exception.InvalidBatchFormatException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BatchCodeValidatorTest {

    @Test
    void validBatchCodeShouldBeNormalizedToUppercase() throws InvalidBatchFormatException {
        assertEquals("MED-2026-B101", BatchCodeValidator.validate("  med-2026-b101  "));
    }

    @Test
    void nullOrBlankBatchCodeShouldThrow() {
        assertThrows(InvalidBatchFormatException.class, () -> BatchCodeValidator.validate(null));
        assertThrows(InvalidBatchFormatException.class, () -> BatchCodeValidator.validate("   "));
    }

    @Test
    void invalidFormatShouldThrow() {
        assertThrows(InvalidBatchFormatException.class, () -> BatchCodeValidator.validate("ABC-2026-101"));
        assertThrows(InvalidBatchFormatException.class, () -> BatchCodeValidator.validate("MED-26-B101"));
    }
}
