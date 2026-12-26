package com.immersiveui;

import net.runelite.api.Client;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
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
    public void damageOfAnyKindIsAFight()
    {
        for (int type : new int[]{HitsplatID.DAMAGE_ME, HitsplatID.DAMAGE_MAX_ME, HitsplatID.BLOCK_ME, HitsplatID.POISON,
            HitsplatID.VENOM, HitsplatID.BLEED, HitsplatID.BURN})
        {
            timer.reset();
            hit(type);
            at(10);
            at(15);
            assertTrue(timer.visible(6));
            at(16);
            assertFalse(timer.visible(6));
        }
        hit(HitsplatID.DAMAGE_ME);
        timer.reset();
        at(17);
        assertFalse(timer.visible(6));
    }

    @Test
    public void healingAndDrainsAreNotAFight()
    {
        for (int type : new int[]{HitsplatID.DISEASE, HitsplatID.HEAL, HitsplatID.PRAYER_DRAIN}) hit(type);
        at(5);
        assertFalse(timer.visible(10));
    }

    @Test
    public void theDefaultDelayCoversTheGapBetweenPoisonHits()
    {
        GameHud hud = new GameHud(client, new ImmersiveUIConfig() {});
        hud.combat.hit(hitsplat(HitsplatID.POISON));
        for (int tick = 100; tick <= 134; tick++)
        {
            when(client.getTickCount()).thenReturn(tick);
            hud.combat.sample(client);
            assertTrue(hud.fighting());
        }
        when(client.getTickCount()).thenReturn(135);
        hud.combat.sample(client);
        assertFalse(hud.fighting());
    }

    private void at(int tick)
    {
        when(client.getTickCount()).thenReturn(tick);
        timer.sample(client);
    }

    private void hit(int type)
    {
        timer.hit(hitsplat(type));
    }

    // The real isMine() decides which types count.
    private static Hitsplat hitsplat(int type)
    {
        return new Hitsplat()
        {
            public int getHitsplatType() { return type; }
            public int getAmount() { return 1; }
            public int getDisappearsOnGameCycle() { return 0; }
        };
    }
}
