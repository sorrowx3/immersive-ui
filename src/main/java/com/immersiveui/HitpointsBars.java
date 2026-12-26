package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.HitpointsText;
import java.awt.Dimension;
import java.awt.Graphics2D;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.game.NPCManager;
import net.runelite.client.hiscore.HiscoreEndpoint;
import net.runelite.client.hiscore.HiscoreManager;
import net.runelite.client.hiscore.HiscoreResult;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.Text;

/** Draws the game's hitpoints bars over players and monsters as cells, in the place and for the time that the game shows them. */
final class HitpointsBars extends Overlay
{
    // The game's bars are 30 to 160 pixels wide. The smallest gets room for its number.
    private static final int MIN_WIDTH = 34, MAX_WIDTH = 160;
    // Someone stays the opponent for five seconds after the player stops facing them.
    private static final int OPPONENT_TICKS = 8;

    private final ImmersiveUIPlugin plugin;
    private final Client client;
    private final ImmersiveUIConfig config;
    private final CharacterBars own;
    private final NPCManager npcs;
    private final RenderCallbackManager visibility;
    private final HiscoreManager hiscores;
    private Actor opponent;
    private int facedAt;

    HitpointsBars(ImmersiveUIPlugin plugin, Client client, ImmersiveUIConfig config, CharacterBars own, NPCManager npcs,
        RenderCallbackManager visibility, HiscoreManager hiscores)
    {
        super(plugin);
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        this.own = own;
        this.npcs = npcs;
        this.visibility = visibility;
        this.hiscores = hiscores;
        setLayer(OverlayLayer.UNDER_WIDGETS);
        setPosition(OverlayPosition.DYNAMIC);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!config.characterBars() || !config.replaceBars() || client.getGameState() != GameState.LOGGED_IN || plugin.paused
            || MapWidgets.current(client) == null) return null;
        WorldView world = client.getTopLevelWorldView();
        if (world == null) return null;
        trackOpponent();
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            g.setFont(FontManager.getRunescapeSmallFont());
            draw(g, world);
            // Each boat has its own view.
            for (WorldEntity entity : world.worldEntities()) if (entity.getWorldView() != null) draw(g, entity.getWorldView());
        }
        finally
        {
            g.dispose();
        }
        return null;
    }

    private void trackOpponent()
    {
        Player player = client.getLocalPlayer();
        Actor target = player == null ? null : player.getInteracting();
        int tick = client.getTickCount();
        if (target != null)
        {
            opponent = target;
            facedAt = tick;
        }
        else if (tick - facedAt > OPPONENT_TICKS) opponent = null;
    }

    private void draw(Graphics2D g, WorldView world)
    {
        for (NPC npc : world.npcs()) if (npc != null) draw(g, npc);
        for (Player player : world.players())
            if (player != null && (player != client.getLocalPlayer() || !own.showsHitpoints())) draw(g, player);
    }

    private void draw(Graphics2D g, Actor actor)
    {
        // The game sends a health ratio only while it shows a bar.
        int ratio = actor.getHealthRatio(), scale = actor.getHealthScale();
        LocalPoint location = actor.getLocalLocation();
        // Plugins such as Entity Hider can hide what the game draws over someone.
        if (ratio < 0 || scale <= 0 || location == null || !visibility.addEntity(actor, true)) return;
        Point place = CharacterBars.overhead(client, actor, location);
        if (place == null) return;
        int width = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, scale));
        double fraction = Math.min(1, ratio / (double) scale);
        CharacterBars.drawBar(g, place.getX() - width / 2, place.getY() - 4, width, fraction, own.hitpointsColour(),
            text(actor, ratio, scale), fraction <= .25, false);
    }

    private String text(Actor actor, int ratio, int scale)
    {
        HitpointsText style = config.replaceText();
        boolean stranger = actor instanceof Player && actor != client.getLocalPlayer();
        if (style == HitpointsText.OFF || stranger && !config.playerText()) return null;
        if (style == HitpointsText.HITPOINTS && actor instanceof NPC)
        {
            int left = hitpoints((NPC) actor, ratio, scale);
            if (left >= 0) return Integer.toString(left);
        }
        if (style == HitpointsText.HITPOINTS && actor == client.getLocalPlayer())
            return Integer.toString(client.getBoostedSkillLevel(Skill.HITPOINTS));
        if (style == HitpointsText.HITPOINTS && stranger && actor == opponent)
        {
            int most = level(actor.getName());
            if (most > 0) return Integer.toString(estimate(ratio, scale, most));
        }
        // The maximum is not known.
        return (int) Math.ceil(100.0 * Math.min(ratio, scale) / scale) + "%";
    }

    // RuneLite keeps the results, and has none while a lookup is running. Only the opponent is looked up.
    private int level(String name)
    {
        if (name == null) return -1;
        HiscoreResult result = hiscores.lookupAsync(Text.removeTags(name), HiscoreEndpoint.fromWorldTypes(client.getWorldType()));
        return result == null || result.getSkill(HiscoreSkill.HITPOINTS) == null ? -1 : result.getSkill(HiscoreSkill.HITPOINTS).getLevel();
    }

    private int hitpoints(NPC npc, int ratio, int scale)
    {
        NPCComposition type = npc.getComposition();
        int boss = client.getVarpValue(VarPlayerID.HPBAR_HUD_NPC), most = client.getVarbitValue(VarbitID.HPBAR_HUD_BASEHP);
        if (type != null && boss > 0 && boss == type.getId() && most > 0)
        {
            // The game's boss bar has the exact value. Several monsters can share its type, so check that it fits this one.
            int exact = client.getVarbitValue(VarbitID.HPBAR_HUD_HP);
            return Math.abs(ratio(exact, most, scale) - ratio) <= 1 ? exact : estimate(ratio, scale, most);
        }
        Integer usual = npcs.getHealth(npc.getId());
        return usual == null || usual <= 0 ? -1 : estimate(ratio, scale, usual);
    }

    // The game rounds down, and keeps at least one step while anything is left.
    private static int ratio(int left, int most, int scale)
    {
        return left <= 0 ? 0 : 1 + (int) ((scale - 1L) * left / most);
    }

    /** The middle of the hitpoints that give this ratio. Exact while the maximum is below the scale. */
    static int estimate(int ratio, int scale, int most)
    {
        if (ratio <= 0) return 0;
        if (scale <= 1) return (most + 1) / 2;
        long steps = scale - 1;
        long low = Math.max(1, ((ratio - 1) * (long) most + steps - 1) / steps);
        long high = Math.min(most, (ratio * (long) most - 1) / steps);
        return (int) Math.max(1, (low + Math.max(low, high) + 1) / 2);
    }
}
