package com.mechanica.data;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class VersionCheckTest {
    @Test
    void classifies() {
        assertEquals(VersionCheck.Status.CURRENT, VersionCheck.classify(3, 3));
        assertEquals(VersionCheck.Status.OLDER, VersionCheck.classify(1, 3));
        assertEquals(VersionCheck.Status.NEWER, VersionCheck.classify(4, 3));
        assertEquals(VersionCheck.Status.INVALID, VersionCheck.classify(0, 3));
        assertEquals(VersionCheck.Status.INVALID, VersionCheck.classify(-2, 3));
        assertEquals(VersionCheck.Status.INVALID, VersionCheck.classify(1, 0));
    }
}
