package com.immersiveui;

import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.Hitsplat;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.gameval.VarbitID;

final class CombatTimer
{
    // About five seconds after you stop targeting them, like RuneLite's Opponent Information.
    private static final int OPPONENT_TICKS = 8;
    // About ten seconds. Covers slow attackers, and spells that miss without showing a hit.
    private static final int ATTACKER_TICKS = 16;
    private Player opponent;
    private int opponentTick;
    private boolean hit;
    private int hitTick = -1;
    private int lastTick = -1;
    private int sampledTick;

    void reset()
    {
        lastTick = hitTick = -1;
        hit = false;
        opponent = null;
    }

    /** Notes a hit on the player, blocked ones too. Poison, healing and other effects are not a fight. */
    void hit(Hitsplat hitsplat)
    {
        if (hitsplat.isMine()) hit = true;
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
        if (hit) hitTick = sampledTick;
        if (hit || attackable(client, target) || recentlyHit() && targeted(client, player)) lastTick = sampledTick;
        hit = false;
    }

    private boolean recentlyHit()
    {
        return hitTick >= 0 && sampledTick >= hitTick && sampledTick - hitTick < ATTACKER_TICKS;
    }

    // Being targeted is not enough to start a fight: players follow each other, and some attackable NPCs also talk.
    private static boolean targeted(Client client, Player player)
    {
        WorldView world = client.getTopLevelWorldView();
        if (player == null || world == null) return false;
        if (targeted(client, player, world)) return true;
        // Each boat has its own view.
        for (WorldEntity entity : world.worldEntities())
            if (entity.getWorldView() != null && targeted(client, player, entity.getWorldView())) return true;
        return false;
    }

    private static boolean targeted(Client client, Player player, WorldView world)
    {
        for (NPC npc : world.npcs())
            if (npc != null && npc.getInteracting() == player && attackable(client, npc)) return true;
        for (Player other : world.players())
            if (other != null && other.getInteracting() == player && attackable(client, other)) return true;
        return false;
    }

    private static boolean attackable(Client client, Actor actor)
    {
        if (actor instanceof Player) return pvp(client);
        if (!(actor instanceof NPC)) return false;
        // Some NPCs only become attackable in a form chosen by a game variable.
        NPCComposition npc = ((NPC) actor).getTransformedComposition();
        if (npc == null) npc = ((NPC) actor).getComposition();
        String[] actions = npc == null ? null : npc.getActions();
        if (actions == null) return false;
        for (String action : actions) if ("Attack".equalsIgnoreCase(action)) return true;
        return false;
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
