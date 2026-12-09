package com.deeme.tasks.mcp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class MemoryInspectorTest {

    private static long parsed(String text) {
        Optional<Long> address = MemoryInspector.parseAddress(text);
        assertTrue(address.isPresent(), "expected to parse: " + text);
        return address.get();
    }

    @Test
    void parsesHexadecimalAddresses() {
        assertEquals(0x1234L, parsed("0x1234"));
        assertEquals(0xDEADBEEFL, parsed("0xDEADBEEF"));
        assertEquals(0xDEADBEEFL, parsed("0Xdeadbeef"));
        assertEquals(0L, parsed("0x0"));
    }

    @Test
    void parsesDecimalAddresses() {
        assertEquals(1234L, parsed("1234"));
        assertEquals(0L, parsed("0"));
    }

    @Test
    void trimsSurroundingSpaces() {
        assertEquals(0x10L, parsed("  0x10  "));
    }

    @Test
    void acceptsTheWholeUnsignedLongRange() {
        assertEquals(0xFFFFFFFFFFFFFFFFL, parsed("0xFFFFFFFFFFFFFFFF"));
    }

    @Test
    void rejectsInvalidAddresses() {
        assertFalse(MemoryInspector.parseAddress(null).isPresent());
        assertFalse(MemoryInspector.parseAddress("").isPresent());
        assertFalse(MemoryInspector.parseAddress("   ").isPresent());
        assertFalse(MemoryInspector.parseAddress("hello").isPresent());
        assertFalse(MemoryInspector.parseAddress("0xZZ").isPresent());
        assertFalse(MemoryInspector.parseAddress("0xFFFFFFFFFFFFFFFFF").isPresent());
    }
}
