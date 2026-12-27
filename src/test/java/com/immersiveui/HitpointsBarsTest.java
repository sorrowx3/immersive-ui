package com.immersiveui;

import com.immersiveui.ImmersiveUIConfig.HitpointsText;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import net.runelite.api.Client;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.HeadIcon;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.SkullIcon;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.game.NPCManager;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class HitpointsBarsTest
{
    private final Client client = mock(Client.class);
    private final Player player = mock(Player.class), other = mock(Player.class);
    private final NPC npc = mock(NPC.class);
    private final NPCManager npcs = mock(NPCManager.class);
    private final RenderCallbackManager visibility = mock(RenderCallbackManager.class);
    private final Settings config = new Settings();
    private final ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
    private HitpointsBars bars;
    private CharacterBars own;
    private GameHud hud;
    private BufferedImage image;

    private static final class Settings implements ImmersiveUIConfig
    {
        boolean show = true, restyle = true, own = true, players = true;
        HitpointsText text = HitpointsText.HITPOINTS;

        @Override public boolean characterBars() { return show; }
        @Override public boolean characterHp() { return own; }
        @Override public boolean replaceBars() { return restyle; }
        @Override public HitpointsText replaceText() { return text; }
        @Override public boolean playerText() { return players; }
    }

    @Before
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void setup()
    {
        CharacterBarsTest.scene(client, player);
        WorldView world = client.getTopLevelWorldView();
        IndexedObjectSet players = set(List.of(player, other)), monsters = set(List.of(npc)), none = set(List.of());
        when(world.players()).thenReturn(players);
        when(world.npcs()).thenReturn(monsters);
        when(world.worldEntities()).thenReturn(none);
        when(visibility.addEntity(any(), eq(true))).thenReturn(true);
        LocalPoint west = new LocalPoint(6264, 6464, world), east = new LocalPoint(6664, 6464, world);
        when(npc.getLocalLocation()).thenReturn(west);
        when(other.getLocalLocation()).thenReturn(east);
        for (net.runelite.api.Actor actor : List.of(npc, other))
        {
            when(actor.getWorldView()).thenReturn(world);
            when(actor.getFootprintSize()).thenReturn(1);
            when(actor.getLogicalHeight()).thenReturn(200);
            when(actor.getHealthRatio()).thenReturn(-1);
        }
        when(other.getSkullIcon()).thenReturn(SkullIcon.NONE);
        when(npc.getId()).thenReturn(7);
        hud = new GameHud(client, config);
        StatusEffects effects = new StatusEffects();
        GameSprites sprites = new GameSprites(client);
        own = new CharacterBars(plugin, client, config, hud, new MeterColours(client, config, effects, sprites),
            new DebuffIcons(plugin, client, config, hud, effects, sprites));
        bars = new HitpointsBars(plugin, client, config, own, npcs, visibility);
    }

    private static <T> IndexedObjectSet<T> set(List<T> items)
    {
        IndexedObjectSet<T> set = mock(IndexedObjectSet.class);
        when(set.iterator()).thenAnswer(i -> items.iterator());
        return set;
    }

    private static void health(net.runelite.api.Actor actor, int ratio, int scale)
    {
        when(actor.getHealthRatio()).thenReturn(ratio);
        when(actor.getHealthScale()).thenReturn(scale);
    }

    private Rectangle draw()
    {
        image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        bars.render(g);
        g.dispose();
        Rectangle area = null;
        for (int y = 0; y < 600; y++)
        {
            for (int x = 0; x < 800; x++)
            {
                if (image.getRGB(x, y) == 0) continue;
                if (area == null) area = new Rectangle(x, y, 1, 1);
                else area.add(new Rectangle(x, y, 1, 1));
            }
        }
        return area;
    }

    @Test
    public void barsShowOnlyWhileTheGameSendsHealth()
    {
        assertNull(draw());
        health(npc, 30, 30);
        Rectangle monster = draw();
        assertEquals(CharacterBars.HEIGHT, monster.height);
        assertEquals(CharacterBars.WIDTH, monster.width);
        assertEquals(200, monster.x + monster.width / 2);
        health(npc, 50, 100);
        assertEquals(110, draw().width);
        health(npc, 500, 1000);
        assertEquals(170, draw().width);
        health(npc, -1, 30);
        health(other, 15, 30);
        Rectangle person = draw();
        assertEquals(600, person.x + person.width / 2);
        when(visibility.addEntity(other, true)).thenReturn(false);
        assertNull(draw());
        when(visibility.addEntity(other, true)).thenReturn(true);
        plugin.paused = true;
        assertNull(draw());
        plugin.paused = false;
        config.restyle = false;
        assertNull(draw());
        config.restyle = true;
        assertNotNull(draw());
        config.show = false;
        assertNull(draw());
    }

    @Test
    public void barsOnOneTileStackAboveEachOther()
    {
        LocalPoint east = other.getLocalLocation();
        health(other, 15, 30);
        Rectangle person = draw();
        when(npc.getLocalLocation()).thenReturn(east);
        health(npc, 15, 30);
        Rectangle both = draw();
        assertEquals(person.y + person.height, both.y + both.height);
        assertEquals(2 * CharacterBars.HEIGHT, both.height);
        // The game's overhead prayer stays between them.
        when(other.getOverheadIcon()).thenReturn(HeadIcon.MELEE);
        assertEquals(2 * CharacterBars.HEIGHT + CharacterBars.NATIVE_ICON, draw().height);
        // A monster under you goes above your own stack.
        health(other, -1, 30);
        LocalPoint mine = player.getLocalLocation();
        when(npc.getLocalLocation()).thenReturn(mine);
        own.render(new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB).createGraphics());
        Rectangle monster = draw();
        assertEquals((int) own.top(), monster.y + monster.height);
        // A stack without hitpoints does not move your own bar.
        health(npc, -1, 30);
        health(player, 15, 30);
        config.own = false;
        own.render(new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB).createGraphics());
        assertNotNull(own.top());
        Rectangle beside = draw();
        config.show = false;
        own.render(new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB).createGraphics());
        assertNull(own.top());
        config.show = true;
        assertEquals(draw(), beside);
    }

    @Test
    public void yourBarIsDrawnOnceWithOrWithoutHitpointsInYourStack()
    {
        health(player, 20, 30);
        assertNull(draw());
        config.own = false;
        Rectangle mine = draw();
        assertEquals(400, mine.x + mine.width / 2);
        BufferedImage number = image;
        assertFalse(same(number, shown(HitpointsText.PERCENT)));
    }

    @Test
    public void numbersUseKnownMaximumsAndPercentOtherwise()
    {
        health(npc, 15, 30);
        BufferedImage percent = shown(HitpointsText.PERCENT);
        assertTrue(same(percent, shown(HitpointsText.HITPOINTS)));
        BufferedImage off = shown(HitpointsText.OFF);
        assertFalse(same(percent, off));
        when(npcs.getHealth(7)).thenReturn(200);
        BufferedImage usual = shown(HitpointsText.HITPOINTS);
        assertFalse(same(percent, usual));
        // The boss bar knows the scaled maximum and the exact value.
        NPCComposition type = mock(NPCComposition.class);
        when(type.getId()).thenReturn(70);
        when(npc.getComposition()).thenReturn(type);
        when(client.getVarpValue(VarPlayerID.HPBAR_HUD_NPC)).thenReturn(70);
        when(client.getVarbitValue(VarbitID.HPBAR_HUD_BASEHP)).thenReturn(800);
        when(client.getVarbitValue(VarbitID.HPBAR_HUD_HP)).thenReturn(390);
        BufferedImage exact = shown(HitpointsText.HITPOINTS);
        assertFalse(same(usual, exact));
        // Another monster of the same type.
        when(client.getVarbitValue(VarbitID.HPBAR_HUD_HP)).thenReturn(100);
        assertFalse(same(exact, shown(HitpointsText.HITPOINTS)));
    }

    @Test
    public void onlyYourOpponentShowsAPercentage()
    {
        health(other, 15, 30);
        BufferedImage none = shown(HitpointsText.PERCENT);
        BufferedImage bar = shown(HitpointsText.OFF);
        assertTrue(same(none, bar));
        when(client.getTickCount()).thenReturn(10);
        when(player.getInteracting()).thenReturn(other);
        hud.combat.sample(client);
        when(player.getInteracting()).thenReturn(null);
        when(client.getTickCount()).thenReturn(17);
        hud.combat.sample(client);
        assertFalse(same(none, shown(HitpointsText.PERCENT)));
        when(client.getTickCount()).thenReturn(18);
        hud.combat.sample(client);
        assertTrue(same(none, shown(HitpointsText.PERCENT)));
        when(player.getInteracting()).thenReturn(other);
        hud.combat.sample(client);
        BufferedImage percent = shown(HitpointsText.PERCENT);
        assertTrue(same(percent, shown(HitpointsText.HITPOINTS)));
        // The number does not depend on the choice for monsters.
        assertTrue(same(percent, shown(HitpointsText.OFF)));
        config.players = false;
        assertTrue(same(bar, shown(HitpointsText.HITPOINTS)));
        // Monsters keep theirs.
        health(other, -1, 30);
        health(npc, 15, 30);
        assertFalse(same(shown(HitpointsText.OFF), shown(HitpointsText.HITPOINTS)));
    }

    private BufferedImage shown(HitpointsText text)
    {
        config.text = text;
        draw();
        return image;
    }

    private static boolean same(BufferedImage a, BufferedImage b)
    {
        for (int y = 0; y < a.getHeight(); y++)
            for (int x = 0; x < a.getWidth(); x++) if (a.getRGB(x, y) != b.getRGB(x, y)) return false;
        return true;
    }

    @Test
    public void estimatesReverseTheGamesRounding()
    {
        for (int most : new int[]{1, 7, 10, 29, 99, 250, 5000})
        {
            for (int scale : new int[]{30, 100, 160})
            {
                for (int left = 0; left <= most; left++)
                {
                    int ratio = left == 0 ? 0 : 1 + (scale - 1) * left / most;
                    int guess = HitpointsBars.estimate(ratio, scale, most);
                    if (most < scale) assertEquals(left, guess);
                    else assertTrue(Math.abs(left - guess) <= most / (scale - 1) / 2 + 1);
                }
            }
        }
    }
}
