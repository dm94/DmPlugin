package com.deeme.behaviours.bootykeymanager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.game.stats.Stats;

class BootyKeyResourceMapperTest {

    @Test
    void mapsEveryKnownBootyKey() {
        Map<Stats.BootyKey, String> expected = new LinkedHashMap<>();
        expected.put(Stats.BootyKey.GREEN, "PIRATE_BOOTY_GOLD");
        expected.put(Stats.BootyKey.BLUE, "PIRATE_BOOTY_BLUE");
        expected.put(Stats.BootyKey.RED, "PIRATE_BOOTY_RED");
        expected.put(Stats.BootyKey.SILVER, "PIRATE_BOOTY_SILVER");
        expected.put(Stats.BootyKey.APOCALYPSE, "MASQUE_BOOTY_BOX");
        expected.put(Stats.BootyKey.PROMETHEUS, "PROMETHEUS_BOOTY_BOX");
        expected.put(Stats.BootyKey.OBSIDIAN_MICROCHIP, "BLACK_BOOTY_BOX");
        expected.put(Stats.BootyKey.PROSPEROUS_FRAGMENT, "PROSPEROUS_BOOTY_BOX");
        expected.put(Stats.BootyKey.ASTRAL, "ASTRAL_BOOTY_BOX");
        expected.put(Stats.BootyKey.ASTRAL_SUPREME, "ASTRAL_PRIME_BOOTY_BOX");
        expected.put(Stats.BootyKey.EMPYRIAN, "EMPYRIAN_BOOTY_BOX");
        expected.put(Stats.BootyKey.PERSEUS, "PERSEUS_BLESSING_BOOTY_BOX");
        expected.put(Stats.BootyKey.LUCENT, "LUCENT_ALIEN_EGG_BOOTY_BOX");
        expected.put(Stats.BootyKey.BLACK_LIGHT_CODE, "UNSTABLE_BLACKLIGHT_CACHE");
        expected.put(Stats.BootyKey.BLACK_LIGHT_DECODER, "BLACKLIGHT-CRYPT");

        expected.forEach((key, resource) -> assertEquals(resource,
                BootyKeyResourceMapper.getResourceNameForBootyKey(key).orElse(null),
                "unexpected resource for " + key));
    }

    @Test
    void unknownKeysHaveNoResource() {
        assertFalse(BootyKeyResourceMapper.getResourceNameForBootyKey(null).isPresent());
    }
}
