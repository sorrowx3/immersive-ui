package com.immersiveui;

import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.gameval.VarbitID;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class CombatTimerTest
{
    private final CombatTimer timer = new CombatTimer();
    private final Client client = mock(Client.class);
    private final Player me = mock(Player.class);

    @Before
    public void setup()
    {
        when(client.getLocalPlayer()).thenReturn(me);
    }

    @Test
    public void countsFromLastCombatTickAndRestartsOnReentry()
    {
        assertTrue(timer.visible(0));
        assertFalse(timer.visible(10));
        NPC target = mock(NPC.class);
        NPCComposition npc = mock(NPCComposition.class);
        when(target.getComposition()).thenReturn(npc);
        when(me.getInteracting()).thenReturn(target);
        when(client.getTickCount()).thenReturn(10);
        when(npc.getActions()).thenReturn(new String[]{"Talk-to", null});
        timer.sample(client);
        assertFalse(timer.visible(10));
        when(npc.getActions()).thenReturn(new String[]{null, "Attack"});
        timer.sample(client);
        assertTrue(timer.visible(10));
        when(client.getTickCount()).thenReturn(11);
        assertTrue(timer.visible(1));
        when(me.getInteracting()).thenReturn(null);
        when(client.getTickCount()).thenReturn(19);
        timer.sample(client);
        assertTrue(timer.visible(10));
        when(client.getTickCount()).thenReturn(20);
        timer.sample(client);
        assertFalse(timer.visible(10));
        when(me.getInteracting()).thenReturn(target);
        when(client.getTickCount()).thenReturn(23);
        timer.sample(client);
        assertTrue(timer.visible(10));
        timer.reset();
        assertFalse(timer.visible(10));
    }

    @Test
    public void playerInteractionRequiresPvpArea()
    {
        when(me.getInteracting()).thenReturn(mock(Player.class));
        when(client.getTickCount()).thenReturn(4);
        timer.sample(client);
        assertFalse(timer.visible(4));
        when(client.getVarbitValue(VarbitID.PVP_AREA_CLIENT)).thenReturn(1);
        timer.sample(client);
        assertTrue(timer.visible(4));
        when(client.getTickCount()).thenReturn(8);
        when(me.getInteracting()).thenReturn(null);
        timer.sample(client);
        assertFalse(timer.visible(4));
    }

    @Test
    public void recognisesAnAttackableForm()
    {
        NPC target = mock(NPC.class);
        NPCComposition base = mock(NPCComposition.class), form = mock(NPCComposition.class);
        when(target.getComposition()).thenReturn(base);
        when(target.getTransformedComposition()).thenReturn(form);
        when(me.getInteracting()).thenReturn(target);
        when(client.getTickCount()).thenReturn(3);
        when(base.getActions()).thenReturn(new String[]{"Attack"});
        when(form.getActions()).thenReturn(new String[]{"Talk-to"});
        timer.sample(client);
        assertFalse(timer.visible(5));
        when(form.getActions()).thenReturn(new String[]{null, "Attack"});
        timer.sample(client);
        assertTrue(timer.visible(5));
    }

    @Test
    public void attackerKeepsTheFightGoingWithoutRetaliation()
    {
        NPC attacker = npc("Attack");
        when(attacker.getInteracting()).thenReturn(me);
        world(List.of(attacker), List.of());
        at(10);
        assertFalse("Only targeted so far", timer.visible(1));
        hit(HitsplatID.BLOCK_ME);
        at(11);
        assertTrue(timer.visible(1));
        at(26);
        assertTrue("A slow or splashing attacker", timer.visible(1));
        at(27);
        assertFalse(timer.visible(1));
        hit(HitsplatID.DAMAGE_ME);
        at(28);
        when(attacker.getInteracting()).thenReturn(null);
        at(29);
        assertTrue(timer.visible(2));
        at(30);
        assertFalse(timer.visible(2));
    }

    @Test
    public void hitCountsWithoutAKnownAttacker()
    {
        hit(HitsplatID.DAMAGE_MAX_ME);
        at(5);
        assertTrue(timer.visible(1));
        at(6);
        assertFalse(timer.visible(1));
        hit(HitsplatID.DAMAGE_ME);
        timer.reset();
        at(7);
        assertFalse(timer.visible(10));
    }

    @Test
    public void poisonAndVenomHoldBetweenTheirHits()
    {
        for (int type : new int[]{HitsplatID.POISON, HitsplatID.VENOM})
        {
            timer.reset();
            hit(type);
            for (int tick = 100; tick < 130; tick++)
            {
                at(tick);
                assertTrue(timer.visible(6));
            }
            hit(type);
            at(130);
            at(180);
            assertTrue(timer.visible(6));
            at(181);
            assertFalse(timer.visible(6));
            assertTrue("A longer setting wins", timer.visible(101));
            hit(HitsplatID.DAMAGE_ME);
            at(182);
            at(188);
            assertFalse("Other fights keep their delay", timer.visible(6));
        }
    }

    @Test
    public void bleedAndBurnCountAsOrdinaryHits()
    {
        for (int type : new int[]{HitsplatID.BLEED, HitsplatID.BURN})
        {
            timer.reset();
            hit(type);
            at(5);
            assertTrue(timer.visible(6));
            at(11);
            assertFalse(timer.visible(6));
        }
    }

    @Test
    public void healingAndDrainsAreNotAFight()
    {
        for (int type : new int[]{HitsplatID.DISEASE, HitsplatID.HEAL, HitsplatID.PRAYER_DRAIN}) hit(type);
        at(5);
        assertFalse(timer.visible(10));
    }

    @Test
    public void followersAndFriendlyNpcsDoNotStartOrProlongAFight()
    {
        NPC pet = npc("Talk-to");
        Player follower = mock(Player.class);
        when(pet.getInteracting()).thenReturn(me);
        when(follower.getInteracting()).thenReturn(me);
        world(List.of(pet), List.of(follower));
        at(5);
        assertFalse(timer.visible(10));
        hit(HitsplatID.DAMAGE_ME);
        at(6);
        at(7);
        assertFalse(timer.visible(1));
        when(client.getVarbitValue(VarbitID.PVP_AREA_CLIENT)).thenReturn(1);
        at(8);
        assertTrue("Another player can attack here", timer.visible(1));
        at(22);
        assertFalse("They only follow now", timer.visible(1));
    }

    @Test
    public void findsAnAttackerOnABoat()
    {
        NPC attacker = npc("Attack");
        when(attacker.getInteracting()).thenReturn(me);
        WorldView top = world(List.of(), List.of()), deck = world(List.of(attacker), List.of());
        WorldEntity boat = mock(WorldEntity.class);
        when(boat.getWorldView()).thenReturn(deck);
        IndexedObjectSet boats = set(List.of(boat));
        when(top.worldEntities()).thenReturn(boats);
        when(client.getTopLevelWorldView()).thenReturn(top);
        hit(HitsplatID.DAMAGE_ME);
        at(5);
        at(8);
        assertTrue(timer.visible(1));
    }

    private void at(int tick)
    {
        when(client.getTickCount()).thenReturn(tick);
        timer.sample(client);
    }

    private void hit(int type)
    {
        // The real isMine() decides which types count.
        timer.hit(new Hitsplat()
        {
            public int getHitsplatType() { return type; }
            public int getAmount() { return 1; }
            public int getDisappearsOnGameCycle() { return 0; }
        });
    }

    private static NPC npc(String action)
    {
        NPC npc = mock(NPC.class);
        NPCComposition type = mock(NPCComposition.class);
        when(type.getActions()).thenReturn(new String[]{action});
        when(npc.getComposition()).thenReturn(type);
        return npc;
    }

    private WorldView world(List<NPC> npcs, List<Player> players)
    {
        WorldView world = mock(WorldView.class);
        IndexedObjectSet monsters = set(npcs), others = set(players), none = set(List.of());
        when(world.npcs()).thenReturn(monsters);
        when(world.players()).thenReturn(others);
        when(world.worldEntities()).thenReturn(none);
        when(client.getTopLevelWorldView()).thenReturn(world);
        return world;
    }

    private static <T> IndexedObjectSet<T> set(List<T> items)
    {
        IndexedObjectSet<T> set = mock(IndexedObjectSet.class);
        when(set.iterator()).thenAnswer(i -> items.iterator());
        return set;
    }
}
