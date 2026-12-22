package com.mechanica.data;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.data.validation.Validate;
import org.junit.jupiter.api.Test;

class ValidateTest {
    @Test
    void acceptsValid() throws Exception {
        assertEquals(1.5, Validate.finite(1.5, "a"));
        assertEquals(0.0, Validate.nonNegative(0.0, "a"));
        assertEquals(5.0, Validate.inRange(5.0, 0.0, 10.0, "a"));
        assertEquals(7, Validate.inRange(7, 1, 7, "a"));
    }

    @Test
    void rejectsInvalid() {
        assertThrows(DataCorruptionException.class, () -> Validate.finite(Double.NaN, "a"));
        assertThrows(DataCorruptionException.class, () -> Validate.finite(Double.POSITIVE_INFINITY, "a"));
        assertThrows(DataCorruptionException.class, () -> Validate.nonNegative(-0.001, "a"));
        assertThrows(DataCorruptionException.class, () -> Validate.inRange(11.0, 0.0, 10.0, "a"));
        assertThrows(DataCorruptionException.class, () -> Validate.inRange(0, 1, 7, "a"));
    }
}
