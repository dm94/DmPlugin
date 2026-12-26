package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.game.group.GroupMember;
import eu.darkbot.api.game.group.PartialGroupMember;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.managers.GroupAPI;

class GroupResourceTest {

    private static JsonObject read(GroupAPI group) {
        return JsonParser.parseString(new GroupResource(group).read("mcp://group")).getAsJsonObject();
    }

    @Test
    void reportsNoGroupWithoutReadingTheRest() {
        GroupAPI group = mock(GroupAPI.class);
        when(group.hasGroup()).thenReturn(false);

        JsonObject json = read(group);

        assertFalse(json.get("in_group").getAsBoolean());
        assertFalse(json.has("members"));
        assertFalse(json.has("id"));
    }

    @Test
    void exposesTheGroupDetailsAndItsMembers() {
        GroupAPI group = mock(GroupAPI.class);
        when(group.hasGroup()).thenReturn(true);
        when(group.getId()).thenReturn(42);
        when(group.getSize()).thenReturn(2);
        when(group.getMaxSize()).thenReturn(8);
        when(group.isLeader()).thenReturn(true);
        when(group.isOpen()).thenReturn(false);
        when(group.canInvite()).thenReturn(true);

        GroupMember member = mock(GroupMember.class);
        when(member.getId()).thenReturn(7);
        when(member.getUsername()).thenReturn("pilot");
        when(member.getMapId()).thenReturn(1);
        when(member.getLevel()).thenReturn(20);
        when(member.isLeader()).thenReturn(true);
        when(member.isDead()).thenReturn(false);
        when(member.isAttacked()).thenReturn(true);
        when(member.isCloaked()).thenReturn(false);
        when(member.isLocked()).thenReturn(true);

        Location location = mock(Location.class);
        when(location.getX()).thenReturn(1000.123456);
        when(location.getY()).thenReturn(2000.0);
        when(member.getLocation()).thenReturn(location);

        List<GroupMember> members = Arrays.asList(member, null);
        doReturn(members).when(group).getMembers();
        doReturn(Collections.emptyList()).when(group).getInvites();

        JsonObject json = read(group);

        assertEquals(42, json.get("id").getAsInt());
        assertEquals(2, json.get("size").getAsInt());
        assertEquals(8, json.get("max_size").getAsInt());
        assertTrue(json.get("is_leader").getAsBoolean());
        assertFalse(json.get("is_open").getAsBoolean());
        assertTrue(json.get("can_invite").getAsBoolean());

        assertEquals(1, json.getAsJsonArray("members").size());
        JsonObject m = json.getAsJsonArray("members").get(0).getAsJsonObject();
        assertEquals(7, m.get("id").getAsInt());
        assertEquals("pilot", m.get("username").getAsString());
        assertEquals(1, m.get("map_id").getAsInt());
        assertEquals(20, m.get("level").getAsInt());
        assertTrue(m.get("leader").getAsBoolean());
        assertTrue(m.get("attacked").getAsBoolean());
        assertTrue(m.get("locked").getAsBoolean());
        assertEquals(1000.12, m.getAsJsonObject("location").get("x").getAsDouble());
        assertEquals(2000.0, m.getAsJsonObject("location").get("y").getAsDouble());

        assertEquals(0, json.getAsJsonArray("invites").size());
    }

    @Test
    void omitsTheLocationWhenTheMemberHasNone() {
        GroupAPI group = mock(GroupAPI.class);
        when(group.hasGroup()).thenReturn(true);

        GroupMember member = mock(GroupMember.class);
        when(member.getLocation()).thenReturn(null);
        doReturn(Collections.singletonList(member)).when(group).getMembers();
        doReturn(Collections.emptyList()).when(group).getInvites();

        JsonObject json = read(group);

        JsonObject m = json.getAsJsonArray("members").get(0).getAsJsonObject();
        assertFalse(m.has("location"));
    }

    @Test
    void exposesPendingInvites() {
        GroupAPI group = mock(GroupAPI.class);
        when(group.hasGroup()).thenReturn(true);
        doReturn(Collections.emptyList()).when(group).getMembers();

        PartialGroupMember inviter = mock(PartialGroupMember.class);
        when(inviter.getUsername()).thenReturn("leader");
        PartialGroupMember invited = mock(PartialGroupMember.class);
        when(invited.getUsername()).thenReturn("newbie");

        GroupMember.Invite invite = mock(GroupMember.Invite.class);
        when(invite.isIncoming()).thenReturn(true);
        when(invite.isValid()).thenReturn(true);
        when(invite.getInviter()).thenReturn(inviter);
        when(invite.getInvited()).thenReturn(invited);
        doReturn(Collections.singletonList(invite)).when(group).getInvites();

        JsonObject json = read(group);

        JsonObject inv = json.getAsJsonArray("invites").get(0).getAsJsonObject();
        assertTrue(inv.get("incoming").getAsBoolean());
        assertTrue(inv.get("valid").getAsBoolean());
        assertEquals("leader", inv.get("inviter").getAsString());
        assertEquals("newbie", inv.get("invited").getAsString());
    }
}
