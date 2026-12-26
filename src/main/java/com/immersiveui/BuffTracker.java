package com.immersiveui;

import java.awt.Color;
import java.util.Arrays;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;

/** The player's own spells and heart. The game's flags only say on or off for most of them, so this keeps the time. */
final class BuffTracker
{
    /** The time left is not known, usually after logging in. */
    static final int UNKNOWN = -1;
    private static final int NONE = Integer.MIN_VALUE, NO_END = Integer.MAX_VALUE;
    // The flag of a new thrall or charge can arrive a few ticks after the cast.
    private static final int CAST_DELAY = 5;
    private static final int DEATH_CHARGE_TICKS = 100;
    // The time a thrall takes to appear comes on top of the time it lasts.
    private static final int THRALL_SPAWN_TICKS = 4;
    // The game's buff bar takes this much off the time a thrall lasts.
    private static final int THRALL_BAR_TICKS = 3;
    // The heart's counter drops once every ten ticks.
    private static final int HEART_STEP = 10;
    // The longest Mark of Darkness, with the purging staff. A longer time is left over from another world's clock.
    private static final int MAX_TICKS = 1500;

    enum State { ACTIVE, COOLDOWN, READY, NONE }

    enum Buff
    {
        THRALL(SpriteID.MagicNecroOn.RESURRECT_SUPERIOR_SKELETON, 0xa8d838, VarbitID.ARCEUUS_RESURRECTION_COOLDOWN, 17),
        VENGEANCE(SpriteID.LunarMagicOn.VENGEANCE, 0xff5030, VarbitID.VENGEANCE_TIMELIMIT, 50),
        DEATH_CHARGE(SpriteID.MagicNecroOn.DEATH_CHARGE, 0xa060f0, VarbitID.ARCEUUS_DEATH_CHARGE_COOLDOWN, 100),
        MARK_OF_DARKNESS(SpriteID.MagicNecroOn.MARK_OF_DARKNESS, 0x8a50c8, -1, 0),
        CORRUPTION(SpriteID.MagicNecroOn.GREATER_CORRUPTION, 0xf06a50, VarbitID.ARCEUUS_CORRUPTION_COOLDOWN, 50),
        WARD_OF_ARCEUUS(SpriteID.MagicNecroOn.WARD_OF_ARCEUUS, 0x30d0b0, VarbitID.ARCEUUS_WARD_COOLDOWN, 50),
        // The heart has an item icon instead of a sprite.
        HEART(-1, 0xb08098, VarbitID.IMBUED_HEART_TIMER, 0);

        final int icon;
        final Color colour;
        private final int cooldownFlag, cooldownTicks;

        Buff(int icon, int colour, int cooldownFlag, int cooldownTicks)
        {
            this.icon = icon;
            this.colour = new Color(colour);
            this.cooldownFlag = cooldownFlag;
            this.cooldownTicks = cooldownTicks;
        }
    }

    private static final int COUNT = Buff.values().length;
    // Ticks at which each effect or cooldown ends. NO_END marks one without a known end.
    private final int[] activeUntil = new int[COUNT], cooldownUntil = new int[COUNT];
    private final int[] cooldownValue = new int[COUNT], castAt = new int[COUNT], endedAt = new int[COUNT];
    // The end last read from the game's buff bar, on the world's own clock.
    private final int[] gameEnd = new int[COUNT];
    private int tick, charges;
    private boolean sampled, markFading;
    // The ends of timers that were running at the last logout or world hop, and whose they were.
    private int[] heldActive, heldCooldown;
    private int heldAt;
    private long account, heldAccount;

    BuffTracker()
    {
        reset();
    }

    void reset()
    {
        for (int[] times : new int[][]{activeUntil, cooldownUntil, castAt, endedAt}) Arrays.fill(times, NONE);
        Arrays.fill(cooldownValue, 0);
        Arrays.fill(gameEnd, 0);
        charges = 0;
        sampled = markFading = false;
    }

    /**
     * Keeps the running times through a logout or world hop. Game ticks stop meanwhile, so the ends stay valid.
     * They return only for effects and cooldowns that the game still reports after logging in.
     */
    void hold()
    {
        if (!sampled) return;
        heldActive = activeUntil.clone();
        heldCooldown = cooldownUntil.clone();
        heldAt = tick;
        heldAccount = account;
    }

    private int held(int[] times, Buff buff)
    {
        if (sampled || times == null || account != heldAccount || tick < heldAt) return NO_END;
        int until = times[buff.ordinal()];
        return until > tick ? until : NO_END;
    }

    /** The game clears its own flags. These timers need clearing here. */
    void death()
    {
        end(Buff.MARK_OF_DARKNESS);
        end(Buff.WARD_OF_ARCEUUS);
    }

    void message(Client client, ChatMessage event)
    {
        ChatMessageType type = event.getType();
        if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM) return;
        String text = Text.removeTags(event.getMessage());
        tick = client.getTickCount();
        if (text.startsWith("You resurrect a ") && text.endsWith(" thrall."))
        {
            // A thrall lasts a tick for each Magic level, or two after the Master combat achievements.
            int level = client.getBoostedSkillLevel(Skill.MAGIC);
            cast(Buff.THRALL, THRALL_SPAWN_TICKS
                + (client.getVarbitValue(VarbitID.CA_TIER_STATUS_MASTER) == 2 ? 2 * level : level));
        }
        else if (text.endsWith("Your defence against Arceuus magic has been strengthened."))
            cast(Buff.WARD_OF_ARCEUUS, client.getRealSkillLevel(Skill.MAGIC));
        else if (matches(text, "Your Ward of Arceuus has expired.")) end(Buff.WARD_OF_ARCEUUS);
        else if (text.endsWith("You have placed a Mark of Darkness upon yourself."))
        {
            cast(Buff.MARK_OF_DARKNESS, client.getRealSkillLevel(Skill.MAGIC) * 3 * (purgingStaff(client) ? 5 : 1));
            markFading = false;
        }
        else if (matches(text, "Your Mark of Darkness is about to run out."))
        {
            if (activeUntil[Buff.MARK_OF_DARKNESS.ordinal()] == NONE) cast(Buff.MARK_OF_DARKNESS, NO_END);
            markFading = true;
        }
        else if (matches(text, "Your Mark of Darkness has faded away.")) end(Buff.MARK_OF_DARKNESS);
    }

    private static boolean matches(String text, String ending)
    {
        return text.regionMatches(true, text.length() - ending.length(), ending, 0, ending.length());
    }

    private static boolean purgingStaff(Client client)
    {
        ItemContainer worn = client.getItemContainer(InventoryID.WORN);
        Item weapon = worn == null ? null : worn.getItem(EquipmentInventorySlot.WEAPON.getSlotIdx());
        return weapon != null && weapon.getId() == ItemID.PURGING_STAFF;
    }

    private void cast(Buff buff, int ticks)
    {
        castAt[buff.ordinal()] = tick;
        activeUntil[buff.ordinal()] = ticks == NO_END ? NO_END : tick + ticks;
    }

    private void end(Buff buff)
    {
        if (activeUntil[buff.ordinal()] == NONE) return;
        activeUntil[buff.ordinal()] = NONE;
        endedAt[buff.ordinal()] = tick;
        if (buff == Buff.MARK_OF_DARKNESS) markFading = false;
    }

    void sample(Client client)
    {
        tick = client.getTickCount();
        account = client.getAccountHash();
        for (Buff buff : Buff.values()) if (buff.cooldownFlag >= 0) cooldown(buff, client.getVarbitValue(buff.cooldownFlag));
        flag(Buff.THRALL, client.getVarbitValue(VarbitID.ARCEUUS_RESURRECTION_ACTIVE) > 0);
        flag(Buff.VENGEANCE, client.getVarbitValue(VarbitID.VENGEANCE_REBOUND) > 0);
        int charge = client.getVarbitValue(VarbitID.ARCEUUS_DEATH_CHARGE_ACTIVE);
        // The upgraded spell counts two charges down. Only an increase is a new cast.
        if (sampled && charge > charges) cast(Buff.DEATH_CHARGE, DEATH_CHARGE_TICKS);
        charges = charge;
        flag(Buff.DEATH_CHARGE, charge > 0);
        gameTimes(client);
        // These have no flag. The message that ends them can be a little later than the estimate.
        expire(Buff.WARD_OF_ARCEUUS);
        expire(Buff.MARK_OF_DARKNESS);
        sampled = true;
        heldActive = heldCooldown = null;
    }

    /** The client keeps the times for the game's own buff bar, even while the bar is hidden. They replace the estimates. */
    private void gameTimes(Client client)
    {
        int clock = client.getVarpValue(VarPlayerID.MAP_CLOCK);
        gameTime(Buff.MARK_OF_DARKNESS, clock, client.getVarcIntValue(VarClientID.BUFF_MARK_OF_DARKNESS_START),
            client.getVarcIntValue(VarClientID.BUFF_MARK_OF_DARKNESS_DURATION));
        gameTime(Buff.WARD_OF_ARCEUUS, clock, client.getVarcIntValue(VarClientID.BUFF_WARD_OF_ARCEUUS_ACTIVE_START),
            client.getRealSkillLevel(Skill.MAGIC));
        // The time of the cast is closer for a thrall, so this only fills in one that is missing after logging in.
        if (activeUntil[Buff.THRALL.ordinal()] == NO_END)
            gameTime(Buff.THRALL, clock, client.getVarcIntValue(VarClientID.BUFF_RESURRECTION_ACTIVE_START),
                client.getVarcIntValue(VarClientID.BUFF_RESURRECTION_ACTIVE_DURATION) - THRALL_BAR_TICKS);
    }

    // Only a new time counts. The game can leave the old one in place after the effect ends early.
    private void gameTime(Buff buff, int clock, int start, int duration)
    {
        int i = buff.ordinal(), end = start + duration, left = end - clock;
        if (start <= 0 || end == gameEnd[i]) return;
        gameEnd[i] = end;
        if (left <= 0 || left > MAX_TICKS) return;
        activeUntil[i] = tick + left;
        if (buff == Buff.MARK_OF_DARKNESS) markFading = false;
    }

    private void cooldown(Buff buff, int value)
    {
        int i = buff.ordinal();
        if (value == cooldownValue[i] && sampled) return;
        if (value > 0)
        {
            cooldownUntil[i] = buff == Buff.HEART ? tick + value * HEART_STEP
                : sampled ? tick + buff.cooldownTicks : held(heldCooldown, buff);
        }
        else
        {
            if (cooldownValue[i] > 0) endedAt[i] = tick;
            cooldownUntil[i] = NONE;
        }
        cooldownValue[i] = value;
    }

    private void flag(Buff buff, boolean on)
    {
        int i = buff.ordinal();
        if (on && activeUntil[i] == NONE) activeUntil[i] = held(heldActive, buff);
        // Recasting can briefly clear the flag of the old thrall.
        else if (!on && (castAt[i] == NONE || tick > castAt[i] + CAST_DELAY || buff == Buff.DEATH_CHARGE)) end(buff);
    }

    private void expire(Buff buff)
    {
        int until = activeUntil[buff.ordinal()];
        if (until != NONE && until != NO_END && tick > until + CAST_DELAY) end(buff);
    }

    /** Active wins over a cooldown. A finished buff stays ready for the given number of ticks. */
    State state(Buff buff, int readyTicks)
    {
        int i = buff.ordinal();
        if (activeUntil[i] != NONE) return State.ACTIVE;
        if (cooldownUntil[i] != NONE) return State.COOLDOWN;
        return endedAt[i] != NONE && tick - endedAt[i] < readyTicks ? State.READY : State.NONE;
    }

    /** Game ticks left of the effect or cooldown, or UNKNOWN. */
    int remaining(Buff buff)
    {
        int i = buff.ordinal();
        int until = activeUntil[i] != NONE ? activeUntil[i] : cooldownUntil[i];
        return until == NONE || until == NO_END ? UNKNOWN : Math.max(0, until - tick);
    }

    /** The game warns before Mark of Darkness ends, which is more exact than the estimate. */
    boolean ending(Buff buff, int warningTicks)
    {
        if (activeUntil[buff.ordinal()] == NONE) return false;
        int left = remaining(buff);
        return buff == Buff.MARK_OF_DARKNESS && markFading || left != UNKNOWN && left <= warningTicks;
    }
}
