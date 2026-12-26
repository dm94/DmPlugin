package com.deeme.behaviours.bestformation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SupportedFormationsTest {

    @Test
    void buildsTheDroneFormationIdOfEveryFormation() {
        assertEquals("drone_formation_f-04-st", SupportedFormations.STAR.getId());
        assertEquals("drone_formation_f-05-pi", SupportedFormations.PINCER.getId());
        assertEquals("drone_formation_f-06-da", SupportedFormations.DOUBLE_ARROW.getId());
        assertEquals("drone_formation_f-07-di", SupportedFormations.DIAMOND.getId());
        assertEquals("drone_formation_f-08-ch", SupportedFormations.CHEVRON.getId());
        assertEquals("drone_formation_f-09-mo", SupportedFormations.MOTH.getId());
        assertEquals("drone_formation_f-10-cr", SupportedFormations.CRAB.getId());
        assertEquals("drone_formation_f-12-ba", SupportedFormations.BARRAGE.getId());
        assertEquals("drone_formation_f-13-bt", SupportedFormations.BAT.getId());
        assertEquals("drone_formation_f-3d-dr", SupportedFormations.DRILL.getId());
        assertEquals("drone_formation_f-3d-vt", SupportedFormations.VETERAN.getId());
        assertEquals("drone_formation_f-3d-wl", SupportedFormations.WHEEL.getId());
    }

    @Test
    void exposesEveryFormation() {
        assertEquals(12, SupportedFormations.values().length);
    }
}
