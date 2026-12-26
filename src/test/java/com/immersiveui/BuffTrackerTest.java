package com.immersiveui;

import com.immersiveui.BuffTracker.Buff;
import com.immersiveui.BuffTracker.State;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class BuffTrackerTest
{
    private static final int READY = 17;
    private final Client client = mock(Client.class);
    private final BuffTracker buffs = new BuffTracker();

    @Before
    public void setup()
    {
        when(client.getBoostedSkillLevel(Skill.MAGIC)).thenReturn(99);
        when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(90);
        tick(1);
    }

    private void tick(int tick)
    {
        when(client.getTickCount()).thenReturn(tick);
        buffs.sample(client);
    }

    private void bit(int varbit, int value)
    {
        when(client.getVarbitValue(varbit)).thenReturn(value);
    }

    private void message(ChatMessageType type, String text)
    {
        ChatMessage message = new ChatMessage();
        message.setType(type);
        message.setMessage(text);
        buffs.message(client, message);
    }

    private void message(String text)
    {
        message(ChatMessageType.GAMEMESSAGE, text);
    }

    private void check(Buff buff, State state, int remaining)
    {
        assertEquals(state, buffs.state(buff, READY));
        assertEquals(remaining, buffs.remaining(buff));
    }

    @Test
    public void thrallRecastDuringTheOldFlagKeepsTheNewTime()
    {
        String cast = "<col=ef0083>You resurrect a superior skeletal thrall.</col>";
        message(ChatMessageType.PUBLICCHAT, cast);
        check(Buff.THRALL, State.NONE, BuffTracker.UNKNOWN);
        bit(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 1);
        message(cast);
        tick(2);
        check(Buff.THRALL, State.ACTIVE, 102);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        tick(20);
        assertFalse(buffs.ending(Buff.THRALL, 8));
        // The old thrall leaves just after the new cast.
        message(cast);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        tick(21);
        check(Buff.THRALL, State.ACTIVE, 102);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        tick(115);
        assertTrue(buffs.ending(Buff.THRALL, 8));
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        bit(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 0);
        tick(123);
        check(Buff.THRALL, State.READY, BuffTracker.UNKNOWN);
        tick(123 + READY);
        check(Buff.THRALL, State.NONE, BuffTracker.UNKNOWN);
        bit(VarbitID.CA_TIER_STATUS_MASTER, 2);
        message(cast);
        check(Buff.THRALL, State.ACTIVE, 202);
    }

    @Test
    public void vengeanceGoesFromActiveToCooldownToReady()
    {
        bit(VarbitID.VENGEANCE_REBOUND, 1);
        bit(VarbitID.VENGEANCE_TIMELIMIT, 1);
        tick(10);
        check(Buff.VENGEANCE, State.ACTIVE, BuffTracker.UNKNOWN);
        assertFalse(buffs.ending(Buff.VENGEANCE, 100));
        bit(VarbitID.VENGEANCE_REBOUND, 0);
        tick(15);
        check(Buff.VENGEANCE, State.COOLDOWN, 45);
        bit(VarbitID.VENGEANCE_TIMELIMIT, 0);
        tick(60);
        check(Buff.VENGEANCE, State.READY, BuffTracker.UNKNOWN);
        assertEquals(State.NONE, buffs.state(Buff.VENGEANCE, 0));
        // Used after its cooldown ended.
        bit(VarbitID.VENGEANCE_REBOUND, 1);
        tick(100);
        bit(VarbitID.VENGEANCE_REBOUND, 0);
        tick(200);
        check(Buff.VENGEANCE, State.READY, BuffTracker.UNKNOWN);
    }

    @Test
    public void deathChargeCountsDownUntilUsed()
    {
        bit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 2);
        bit(VarbitID.ARCEUUS_DEATH_CHARGE_COOLDOWN, 1);
        tick(10);
        check(Buff.DEATH_CHARGE, State.ACTIVE, 100);
        bit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 1);
        tick(30);
        check(Buff.DEATH_CHARGE, State.ACTIVE, 80);
        bit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 0);
        tick(40);
        check(Buff.DEATH_CHARGE, State.COOLDOWN, 70);
    }

    @Test
    public void markWarnsThenFadesAndLastsLongerWithThePurgingStaff()
    {
        message("You have placed a Mark of Darkness upon yourself.");
        check(Buff.MARK_OF_DARKNESS, State.ACTIVE, 270);
        message("Your Mark of Darkness is about to run out.");
        assertTrue(buffs.ending(Buff.MARK_OF_DARKNESS, 0));
        message("Your Mark of Darkness has faded away.");
        check(Buff.MARK_OF_DARKNESS, State.READY, BuffTracker.UNKNOWN);

        Item staff = new Item(ItemID.PURGING_STAFF, 1);
        ItemContainer worn = mock(ItemContainer.class);
        when(worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx())).thenReturn(staff);
        when(client.getItemContainer(InventoryID.WORN)).thenReturn(worn);
        message("You have placed a Mark of Darkness upon yourself.");
        check(Buff.MARK_OF_DARKNESS, State.ACTIVE, 1350);
        assertFalse(buffs.ending(Buff.MARK_OF_DARKNESS, 0));
        buffs.death();
        assertEquals(State.READY, buffs.state(Buff.MARK_OF_DARKNESS, READY));
    }

    @Test
    public void wardUsesItsTimeThenItsCooldown()
    {
        when(client.getRealSkillLevel(Skill.MAGIC)).thenReturn(40);
        message("Your defence against Arceuus magic has been strengthened.");
        bit(VarbitID.ARCEUUS_WARD_COOLDOWN, 1);
        tick(2);
        check(Buff.WARD_OF_ARCEUUS, State.ACTIVE, 39);
        // Without the message that ends it, the estimate does.
        tick(47);
        check(Buff.WARD_OF_ARCEUUS, State.COOLDOWN, 5);
    }

    private void clock(int clock)
    {
        when(client.getVarpValue(VarPlayerID.MAP_CLOCK)).thenReturn(clock);
    }

    private void game(int variable, int value)
    {
        when(client.getVarcIntValue(variable)).thenReturn(value);
    }

    @Test
    public void timesFromTheBuffBarReplaceTheEstimatesOnce()
    {
        clock(5000);
        message("You have placed a Mark of Darkness upon yourself.");
        game(VarClientID.BUFF_MARK_OF_DARKNESS_START, 5000);
        game(VarClientID.BUFF_MARK_OF_DARKNESS_DURATION, 300);
        tick(2);
        check(Buff.MARK_OF_DARKNESS, State.ACTIVE, 300);
        clock(5010);
        tick(12);
        check(Buff.MARK_OF_DARKNESS, State.ACTIVE, 290);
        // The old time stays behind after a death and must not bring the mark back.
        buffs.death();
        tick(13);
        check(Buff.MARK_OF_DARKNESS, State.READY, BuffTracker.UNKNOWN);
        // A time from another world's clock.
        game(VarClientID.BUFF_MARK_OF_DARKNESS_START, 900000);
        tick(14);
        check(Buff.MARK_OF_DARKNESS, State.READY, BuffTracker.UNKNOWN);
    }

    @Test
    public void timesFromTheBuffBarFillInAfterLogin()
    {
        buffs.reset();
        clock(5000);
        game(VarClientID.BUFF_MARK_OF_DARKNESS_START, 5000);
        game(VarClientID.BUFF_MARK_OF_DARKNESS_DURATION, 120);
        game(VarClientID.BUFF_WARD_OF_ARCEUUS_ACTIVE_START, 4960);
        game(VarClientID.BUFF_RESURRECTION_ACTIVE_START, 4980);
        game(VarClientID.BUFF_RESURRECTION_ACTIVE_DURATION, 99);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        tick(3);
        check(Buff.MARK_OF_DARKNESS, State.ACTIVE, 120);
        check(Buff.WARD_OF_ARCEUUS, State.ACTIVE, 50);
        check(Buff.THRALL, State.ACTIVE, 76);
    }

    private void castThrallThenLogOut()
    {
        bit(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 1);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        message("You resurrect a superior skeletal thrall.");
        message("You have placed a Mark of Darkness upon yourself.");
        tick(5);
        buffs.hold();
        buffs.reset();
        // Later states of the same logout have nothing new to keep.
        buffs.hold();
        buffs.reset();
    }

    @Test
    public void runningTimesReturnAfterLoginWhenTheGameStillReportsThem()
    {
        castThrallThenLogOut();
        tick(6);
        check(Buff.THRALL, State.ACTIVE, 98);
        // The game does not report the mark, so it may be gone.
        check(Buff.MARK_OF_DARKNESS, State.NONE, BuffTracker.UNKNOWN);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        tick(7);
        check(Buff.THRALL, State.COOLDOWN, 15);
    }

    @Test
    public void loggedOutTimesAreDroppedForAnEndedEffectOrAnotherAccount()
    {
        castThrallThenLogOut();
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 0);
        bit(VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 0);
        tick(6);
        check(Buff.THRALL, State.NONE, BuffTracker.UNKNOWN);

        castThrallThenLogOut();
        when(client.getAccountHash()).thenReturn(7L);
        tick(7);
        check(Buff.THRALL, State.ACTIVE, BuffTracker.UNKNOWN);
    }

    @Test
    public void cooldownsAreUnknownAfterLoginExceptTheHeart()
    {
        buffs.reset();
        bit(VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, 1);
        bit(VarbitID.ARCEUUS_RESURRECTION_ACTIVE, 1);
        bit(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE, 1);
        bit(VarbitID.IMBUED_HEART_TIMER, 70);
        tick(5);
        check(Buff.CORRUPTION, State.COOLDOWN, BuffTracker.UNKNOWN);
        check(Buff.THRALL, State.ACTIVE, BuffTracker.UNKNOWN);
        check(Buff.DEATH_CHARGE, State.ACTIVE, BuffTracker.UNKNOWN);
        check(Buff.HEART, State.COOLDOWN, 700);
        tick(9);
        assertEquals(696, buffs.remaining(Buff.HEART));
        bit(VarbitID.IMBUED_HEART_TIMER, 69);
        tick(15);
        assertEquals(690, buffs.remaining(Buff.HEART));
        bit(VarbitID.IMBUED_HEART_TIMER, 0);
        bit(VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, 0);
        tick(20);
        check(Buff.HEART, State.READY, BuffTracker.UNKNOWN);
        check(Buff.CORRUPTION, State.READY, BuffTracker.UNKNOWN);
        buffs.reset();
        for (Buff buff : Buff.values()) assertEquals(State.NONE, buffs.state(buff, READY));
    }
}
