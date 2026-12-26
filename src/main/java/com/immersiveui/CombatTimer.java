package com.immersiveui;

import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.gameval.VarbitID;

final class CombatTimer
{
    // About five seconds after you stop targeting them, like RuneLite's Opponent Information.
    private static final int OPPONENT_TICKS = 8;
    private Player opponent;
    private int opponentTick;
    private boolean hit;
    private int lastTick = -1;
    private int sampledTick;

    void reset()
    {
        lastTick = -1;
        hit = false;
        opponent = null;
    }

    /** Notes damage of any kind on the player, and blocked hits. Healing and drained stats are not a fight. */
    void hit(Hitsplat hitsplat)
    {
        int type = hitsplat.getHitsplatType();
        hit |= hitsplat.isMine() || type == HitsplatID.POISON || type == HitsplatID.VENOM
            || type == HitsplatID.BLEED || type == HitsplatID.BURN;
    }

    void sample(Client client)
    {
        // RuneLite advances its tick counter after dispatching GameTick.
        // Compare timestamps from that event only, never from a render frame.
        sampledTick = client.getTickCount();
        Player player = client.getLocalPlayer();
        Actor target = player == null ? null : player.getInteracting();
        if (target instanceof Player)
        {
            opponent = (Player) target;
            opponentTick = sampledTick;
        }
        else if (sampledTick < opponentTick || sampledTick - opponentTick >= OPPONENT_TICKS) opponent = null;
        if (hit) lastTick = sampledTick;
        hit = false;
        if (target instanceof NPC)
        {
            // Some NPCs only become attackable in a form chosen by a game variable.
            NPCComposition npc = ((NPC) target).getTransformedComposition();
            if (npc == null) npc = ((NPC) target).getComposition();
            String[] actions = npc == null ? null : npc.getActions();
            if (actions == null) return;
            for (String action : actions)
            {
                if ("Attack".equalsIgnoreCase(action))
                {
                    lastTick = sampledTick;
                    return;
                }
            }
        }
        else if (target instanceof Player && pvp(client))
        {
            lastTick = sampledTick;
        }
    }

    /** Whether this is the player you target, or did a moment ago. */
    boolean opponent(Actor actor)
    {
        return actor != null && actor == opponent;
    }

    static boolean pvp(Client client)
    {
        return client.getVarbitValue(VarbitID.PVP_AREA_CLIENT) == 1;
    }

    boolean visible(int delay)
    {
        return delay <= 0 || (lastTick >= 0 && sampledTick >= lastTick && sampledTick - lastTick < delay);
    }
}
