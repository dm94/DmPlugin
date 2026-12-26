package com.deeme.behaviours.bestability;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class SupportedAbilitiesTest {

    @Test
    void exposesTheSupportedAbilityNames() {
        List<String> names = Arrays.stream(SupportedAbilities.values())
                .map(Enum::name)
                .toList();

        assertEquals(54, names.size());
        assertEquals(names.size(), names.stream().distinct().count());
        assertTrueContaining(names, "AEGIS_HP_REPAIR");
        assertTrueContaining(names, "AEGIS_SHIELD_REPAIR");
        assertTrueContaining(names, "SOLACE");
        assertTrueContaining(names, "SENTINEL");
    }

    @Test
    void valueOfReturnsTheSameConstantAsValues() {
        SupportedAbilities[] values = SupportedAbilities.values();

        assertArrayEquals(values, SupportedAbilities.values());
        for (SupportedAbilities ability : values) {
            assertSame(ability, SupportedAbilities.valueOf(ability.name()));
        }
        assertNotNull(SupportedAbilities.valueOf("VENOM").name());
    }

    private static void assertTrueContaining(List<String> names, String needle) {
        if (!names.contains(needle)) {
            throw new AssertionError(needle + " is missing from " + names);
        }
    }
}
