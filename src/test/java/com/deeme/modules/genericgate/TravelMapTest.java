package com.deeme.modules.genericgate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.github.manolo8.darkbot.core.manager.StarManager;
import com.github.manolo8.darkbot.core.objects.Map;

class TravelMapTest {

    private static Map map(int id, String name) {
        return new Map(id, name, false, false);
    }

    @Test
    void listsTheIdsOfEveryKnownMap() {
        StarManager star = mock(StarManager.class);
        when(star.getMaps()).thenReturn(Arrays.asList(
                map(1, "1-1"),
                map(8, "1-8"),
                map(26, "5-1")));

        List<Integer> options = new TravelMap.MapsDropdown(star).options();

        assertEquals(Arrays.asList(1, 8, 26), options);
    }

    @Test
    void showsTheMapNameAsText() {
        StarManager star = mock(StarManager.class);
        when(star.getMaps()).thenReturn(Arrays.asList(map(8, "1-8")));
        when(star.byId(8)).thenReturn(map(8, "1-8"));

        TravelMap.MapsDropdown dropdown = new TravelMap.MapsDropdown(star);

        assertEquals("1-8", dropdown.getText(8));
    }

    @Test
    void showsAnEmptyTextForNoOption() {
        StarManager star = mock(StarManager.class);
        when(star.getMaps()).thenReturn(Arrays.asList(map(8, "1-8")));

        assertEquals("", new TravelMap.MapsDropdown(star).getText(null));
    }

    @Test
    void startsDisabledOnTheDefaultMap() {
        TravelMap travelMap = new TravelMap();

        assertFalse(travelMap.active);
        assertEquals(8, travelMap.map);
    }
}
