package com.deeme.modules.astral;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The private.jar types used by the config are treated as empty: only the
 * plugin defaults and the local enums are checked.
 */
class AstralConfigTest {

    @Test
    void hasSensibleDefaults() {
        AstralConfig config = new AstralConfig();

        assertEquals(560, config.radioMin);
        assertEquals(0, config.minCPUs);
        assertEquals("ammunition_laser_lcb-10", config.defaultLaser);
        assertEquals("ammunition_rocket_plt-2026", config.defaultRocket);
        assertFalse(config.alwaysTheClosestNPC);
        assertEquals(0.2, config.minShieldToRepair, 0.0001);
        assertEquals(BestAmmoConfig.ONLY_MARKED, config.useBestAmmoLogic);
        assertEquals(AvailableShips.ZEPHYR, config.shipType);
        assertFalse(config.autoChoose);
        assertTrue(config.portalInfos.isEmpty());
        assertNotNull(config.customItemPriority);
        assertNotNull(config.astralPlusConfig);
    }

    @Test
    void shipIdsArePrefixed() {
        assertEquals("ship_zephyr", AvailableShips.ZEPHYR.getId());
        assertEquals("ship_diminisher", AvailableShips.DIMINISHER.getId());
        assertEquals(4, AvailableShips.values().length);
    }

    @Test
    void bestAmmoModesAreStable() {
        assertEquals(3, BestAmmoConfig.values().length);
        assertEquals(BestAmmoConfig.ALWAYS, BestAmmoConfig.valueOf("ALWAYS"));
    }

    @Test
    void theNpcFlagDescribesItself() {
        assertEquals(1, ExtraNpcFlags.values().length);
        assertEquals("ABM", ExtraNpcFlags.BEST_AMMO.getShortName());
        assertEquals("Auto Best Ammo", ExtraNpcFlags.BEST_AMMO.getName());
        assertTrue(ExtraNpcFlags.BEST_AMMO.getDescription().contains("ammo"));
    }
}
