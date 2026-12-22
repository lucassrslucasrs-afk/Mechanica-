package com.mechanica.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class IdValidatorTest {
    @Test
    void acceptsValidPaths() {
        assertTrue(IdValidator.isValidPath("gear"));
        assertTrue(IdValidator.isValidPath("machines/crusher_1"));
        assertTrue(IdValidator.isValidPath("a.b-c"));
    }

    @Test
    void rejectsInvalidPaths() {
        assertFalse(IdValidator.isValidPath(""));
        assertFalse(IdValidator.isValidPath(null));
        assertFalse(IdValidator.isValidPath("Gear"));
        assertFalse(IdValidator.isValidPath("a b"));
        assertFalse(IdValidator.isValidPath("mechanica:gear"));
        assertThrows(IllegalArgumentException.class, () -> IdValidator.requireValidPath("BAD"));
    }
}
