package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.game.enums.PetGear;
import eu.darkbot.api.managers.PetAPI;
import eu.darkbot.api.utils.ItemNotEquippedException;

class SetPetGearToolTest {

    private PetAPI pet;
    private SetPetGearTool tool;

    @BeforeEach
    void setUp() {
        pet = mock(PetAPI.class);
        when(pet.isEnabled()).thenReturn(false);
        when(pet.getGear()).thenReturn(PetGear.PASSIVE);
        tool = new SetPetGearTool(pet);
    }

    private JsonObject call(Map<String, Object> args) {
        return JsonParser.parseString(tool.call(args)).getAsJsonObject();
    }

    @Test
    void describesItself() {
        assertEquals("set_pet", tool.getName());
        assertTrue(tool.getDescription().contains("PET"));
        assertTrue(tool.getInputSchema().getAsJsonObject("properties")
                .getAsJsonObject("gear").has("enum"));
    }

    @Test
    void withoutArgumentsItFails() {
        assertTrue(call(Collections.emptyMap()).get("error").getAsString().contains("enabled"));
        assertTrue(call(Collections.singletonMap("gear", "null"))
                .get("error").getAsString().contains("enabled"));
    }

    @Test
    void enablesThePet() {
        Map<String, Object> args = new HashMap<>();
        args.put("enabled", true);

        JsonObject result = call(args);

        verify(pet).setEnabled(true);
        assertFalse(result.get("previous_enabled").getAsBoolean());
        assertEquals("PASSIVE", result.get("previous_gear").getAsString());
    }

    @Test
    void changesTheGearWhenItIsEquipped() throws Exception {
        when(pet.hasGear(PetGear.LOOTER)).thenReturn(true);
        when(pet.getGear()).thenReturn(PetGear.LOOTER);

        JsonObject result = call(Collections.singletonMap("gear", "LOOTER"));

        verify(pet).setGear(PetGear.LOOTER);
        assertEquals("LOOTER", result.get("current_gear").getAsString());
    }

    @Test
    void aGearThatIsNotEquippedIsRejected() throws Exception {
        when(pet.hasGear(PetGear.GUARD)).thenReturn(false);

        JsonObject result = call(Collections.singletonMap("gear", "GUARD"));

        assertTrue(result.get("error").getAsString().contains("not equipped"));
        verify(pet, never()).setGear(PetGear.GUARD);
    }

    @Test
    void anUnknownGearNameIsRejected() {
        JsonObject result = call(Collections.singletonMap("gear", "NOT_A_GEAR"));

        assertTrue(result.get("error").getAsString().contains("Unknown PetGear"));
    }

    @Test
    void aNullGearAloneIsRejected() {
        Map<String, Object> args = new HashMap<>();
        args.put("gear", "null");

        assertTrue(call(args).get("error").getAsString().contains("enabled"));
    }

    @Test
    void enablingWithANullGearKeepsTheCurrentGear() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("enabled", true);
        args.put("gear", "null");

        call(args);

        verify(pet).setEnabled(true);
        verify(pet, never()).setGear(org.mockito.ArgumentMatchers.<Integer>isNull());
    }

    @Test
    void anEmptyGearResetsToTheConfiguredGear() throws Exception {
        call(Collections.singletonMap("gear", "  "));

        verify(pet).setGear(org.mockito.ArgumentMatchers.<Integer>isNull());
    }

    @Test
    void aGearNotEquippedExceptionIsReported() throws Exception {
        when(pet.hasGear(PetGear.REPAIR)).thenReturn(true);
        org.mockito.Mockito.doThrow(new ItemNotEquippedException(PetGear.REPAIR))
                .when(pet).setGear(PetGear.REPAIR);

        JsonObject result = call(Collections.singletonMap("gear", "REPAIR"));

        assertTrue(result.get("error").getAsString().contains("not equipped"));
    }
}
