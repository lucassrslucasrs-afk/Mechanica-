package com.mechanica.materials;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SourceRefTest {
    @Test
    void parsesItemsAndTags() {
        SourceRef item = SourceRef.parse("minecraft:iron_ingot").orElseThrow();
        assertFalse(item.tag());
        assertEquals("minecraft", item.namespace());
        assertEquals("iron_ingot", item.path());
        SourceRef tag = SourceRef.parse("#c:ingots/iron").orElseThrow();
        assertTrue(tag.tag());
        assertEquals("ingots/iron", tag.path());
        assertEquals("#c:ingots/iron", tag.toString());
    }

    @Test
    void rejectsMalformed() {
        assertTrue(SourceRef.parse(null).isEmpty());
        assertTrue(SourceRef.parse("").isEmpty());
        assertTrue(SourceRef.parse("iron_ingot").isEmpty());
        assertTrue(SourceRef.parse("Minecraft:Iron").isEmpty());
        assertTrue(SourceRef.parse("##a:b").isEmpty());
        assertTrue(SourceRef.parse("a:b c").isEmpty());
    }
}
