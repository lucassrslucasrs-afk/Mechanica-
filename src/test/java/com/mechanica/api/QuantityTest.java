package com.mechanica.api;

import static org.junit.jupiter.api.Assertions.*;

import com.mechanica.api.sensor.Quantity;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QuantityTest {
    @Test
    void everyQuantityHasUniqueNonEmptyUnit() {
        Set<String> seen = new HashSet<>();
        for (Quantity q : Quantity.values()) {
            assertFalse(q.unitSymbol().isBlank());
            assertTrue(seen.add(q.unitSymbol()), "unidade repetida: " + q.unitSymbol());
        }
    }
}
