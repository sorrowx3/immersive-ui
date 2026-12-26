package com.immersiveui;

import com.immersiveui.StatusEffects.Effect;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.HeadIcon;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.SkullIcon;
import net.runelite.api.SpritePixels;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

public class CharacterBarsTest
{
    private static final int BLACK = Color.BLACK.getRGB();
    private final Client client = mock(Client.class);
    private final Player player = mock(Player.class);
    private final StatusEffects effects = new StatusEffects();
    private final Settings config = new Settings();
    private final ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
    private GameHud hud;
    private CharacterBars bars;
    private BufferedImage image;

    private static final class Settings implements ImmersiveUIConfig
    {
        boolean show = true, hp = true, others = true, states = true, fixed = true, combat, icons, teleblock = true;
        int gap, height;
        EffectPosition position = EffectPosition.BARS;
        EffectTimer timer = EffectTimer.OFF;
        EffectLayout layout = EffectLayout.COLUMN;
        int scale = 1;

        @Override public boolean characterBars() { return show; }
        @Override public boolean characterHp() { return hp; }
        @Override public boolean characterPrayer() { return others; }
        @Override public boolean characterRun() { return others; }
        @Override public boolean characterSpecial() { return others; }
        @Override public boolean characterStates() { return states; }
        @Override public boolean characterFixed() { return fixed; }
        @Override public boolean characterCombat() { return combat; }
        @Override public int characterGap() { return gap; }
        @Override public int characterHeight() { return height; }
        @Override public boolean effectIcons() { return icons; }
        @Override public EffectTimer effectTimer() { return timer; }
        @Override public EffectLayout effectLayout() { return layout; }
        @Override public int effectScale() { return scale; }
        @Override public boolean effectTeleblock() { return teleblock; }
        @Override public EffectPosition effectPosition() { return position; }
    }

    @Before
    public void setup()
    {
        when(client.isResized()).thenReturn(true);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.getSpriteOverrides()).thenReturn(new HashMap<>());
        when(client.getCanvasWidth()).thenReturn(800);
        when(client.getCanvasHeight()).thenReturn(600);
        // Look straight north at the player from a level camera 1,000 units away.
        when(client.getViewportWidth()).thenReturn(800);
        when(client.getViewportHeight()).thenReturn(600);
        when(client.getScale()).thenReturn(1000);
        when(client.getCameraX()).thenReturn(6464);
        when(client.getCameraY()).thenReturn(5464);
        when(client.getCameraZ()).thenReturn(-150);
        when(client.getCameraFpZ()).thenReturn(-150f);
        when(client.getCameraFpX()).thenReturn(6464f);
        when(client.getCameraFpY()).thenReturn(5464f);

        WorldView world = mock(WorldView.class);
        when(world.getId()).thenReturn(WorldView.TOPLEVEL);
        when(world.getSizeX()).thenReturn(104);
        when(world.getSizeY()).thenReturn(104);
        when(world.getTileHeights()).thenReturn(new int[4][105][105]);
        when(world.getTileSettings()).thenReturn(new byte[4][105][105]);
        when(client.getWorldView(anyInt())).thenReturn(world);
        when(client.getTopLevelWorldView()).thenReturn(world);
        when(player.getWorldView()).thenReturn(world);
        when(player.getFootprintSize()).thenReturn(1);
        LocalPoint location = new LocalPoint(6464, 6464, world);
        when(player.getLocalLocation()).thenReturn(location);
        when(player.getLogicalHeight()).thenReturn(200);
        when(player.getHealthRatio()).thenReturn(-1);
        when(player.getSkullIcon()).thenReturn(SkullIcon.NONE);
        when(client.getLocalPlayer()).thenReturn(player);
        for (Skill skill : new Skill[]{Skill.HITPOINTS, Skill.PRAYER})
        {
            when(client.getRealSkillLevel(skill)).thenReturn(60);
            when(client.getBoostedSkillLevel(skill)).thenReturn(60);
        }
        when(client.getEnergy()).thenReturn(10000);
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(1000);
        hud = new GameHud(client, config);
        bars = new CharacterBars(plugin, client, config, hud, effects);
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

    private void tick(int tick)
    {
        when(client.getTickCount()).thenReturn(tick);
        effects.sample(client);
    }

    @Test
    public void stacksSelectedBarsWithTheChosenGap()
    {
        Rectangle all = draw();
        assertEquals(CharacterBars.WIDTH, all.width);
        assertEquals(45, all.height);
        assertEquals(400, all.x + all.width / 2);
        config.gap = 4;
        Rectangle spaced = draw();
        assertEquals(4 * CharacterBars.HEIGHT + 3 * 3, spaced.height);
        assertEquals(all.y + all.height, spaced.y + spaced.height);
        assertEquals(0, image.getRGB(400, spaced.y + CharacterBars.HEIGHT + 1));
        config.others = false;
        assertEquals(CharacterBars.HEIGHT, draw().height);
        config.show = false;
        assertNull(draw());
    }

    @Test
    public void fixedBarsIgnoreTheModelAndMovingBarsFollowIt()
    {
        Rectangle fixed = draw();
        when(player.getLogicalHeight()).thenReturn(300);
        when(player.getAnimationHeightOffset()).thenReturn(20);
        assertEquals(fixed, draw());
        config.fixed = false;
        Rectangle moving = draw();
        assertTrue(moving.y < fixed.y - 50);
        config.height = 12;
        assertEquals(moving.y - 12, draw().y);
        config.fixed = true;
        assertEquals(fixed.y - 12, draw().y);
    }

    @Test
    public void overheadIconsStayVisibleWithoutMovingFixedBarsDuringAnimations()
    {
        Rectangle usual = draw();
        when(player.getOverheadIcon()).thenReturn(HeadIcon.MELEE);
        Rectangle raised = draw();
        assertTrue(raised.y + raised.height <= usual.y + usual.height - 25);
        for (int height : new int[]{190, 180, 200})
        {
            when(player.getLogicalHeight()).thenReturn(height);
            assertEquals(raised, draw());
        }
        when(player.getOverheadIcon()).thenReturn(null);
        assertEquals(usual, draw());
        // Icons above a tall weapon already clear the bars.
        when(player.getLogicalHeight()).thenReturn(320);
        when(player.getOverheadIcon()).thenReturn(HeadIcon.MELEE);
        assertEquals(usual, draw());
    }

    @Test
    public void barsHideOutsideCombatWhenSuspendedAndInFixedClassic()
    {
        config.combat = true;
        assertNull(draw());
        config.combat = false;
        assertNotNull(draw());
        plugin.paused = true;
        assertNull(draw());
        plugin.paused = false;
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
        when(client.isResized()).thenReturn(false);
        assertNull(draw());
    }

    @Test
    public void coloursFollowEachState()
    {
        Rectangle area = draw();
        int[] rows = {area.y + 2, area.y + 13, area.y + 24, area.y + 35};
        int[] usual = new int[4];
        for (int i = 0; i < 4; i++) usual[i] = image.getRGB(area.x + 3, rows[i]);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(20);
        when(client.getVarbitValue(VarbitID.PRAYER_ALLACTIVE)).thenReturn(1);
        when(client.getVarpValue(VarPlayerID.OPTION_RUN)).thenReturn(1);
        when(client.getVarpValue(VarPlayerID.SA_ATTACK)).thenReturn(1);
        tick(1);
        draw();
        int[] active = new int[4];
        for (int i = 0; i < 4; i++)
        {
            active[i] = image.getRGB(area.x + 3, rows[i]);
            assertNotEquals(BLACK, active[i]);
            assertNotEquals(usual[i], active[i]);
        }
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1_000_002);
        when(client.getVarbitValue(VarbitID.STAMINA_ACTIVE)).thenReturn(1);
        tick(2);
        draw();
        assertNotEquals(active[0], image.getRGB(area.x + 3, rows[0]));
        assertNotEquals(active[2], image.getRGB(area.x + 3, rows[2]));
        config.states = false;
        draw();
        for (int i = 0; i < 4; i++) assertEquals(usual[i], image.getRGB(area.x + 3, rows[i]));
    }

    @Test
    public void effectsSitBesideTheBarsOrTheCharacter()
    {
        sprite(SpriteID.PvpwIcons._3, Color.BLUE);
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(220);
        tick(1);
        Rectangle stack = draw();
        config.timer = ImmersiveUIConfig.EffectTimer.SECONDS;
        Rectangle beside = draw();
        assertEquals(stack.x, beside.x);
        assertEquals(stack.y, beside.y);
        assertTrue(beside.width > stack.width + 15);
        config.position = ImmersiveUIConfig.EffectPosition.BARS_LEFT;
        assertEquals(new Rectangle(stack.x + stack.width - beside.width, stack.y, beside.width, stack.height), draw());
        config.show = false;
        config.position = ImmersiveUIConfig.EffectPosition.LEFT;
        Rectangle left = draw();
        assertTrue(left.x + left.width <= 360 && left.y > stack.y + stack.height);
        config.position = ImmersiveUIConfig.EffectPosition.RIGHT;
        config.icons = true;
        Rectangle right = draw();
        assertTrue(right.x >= 440);
        assertEquals(27, right.height);
        config.scale = 2;
        assertEquals(52, draw().height);
        config.scale = 1;
        when(player.getLogicalHeight()).thenReturn(320);
        assertEquals(right, draw());
        config.teleblock = false;
        assertNull(draw());
        config.teleblock = true;
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(0);
        tick(2);
        assertNull(draw());
    }

    @Test
    public void effectsFixedBesideTheCharacterStackEvenWhenRowsAreChosen()
    {
        config.show = false;
        config.icons = true;
        sprite(SpriteID.PvpwIcons._3, Color.BLUE);
        sprite(SpriteID.Hitmark.BURN_DAMAGE, Color.ORANGE);
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(130);
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL)).thenReturn(8);
        tick(1);
        config.layout = ImmersiveUIConfig.EffectLayout.ROW;
        assertEquals(new Dimension(53, 27), draw().getSize());
        for (ImmersiveUIConfig.EffectPosition side : new ImmersiveUIConfig.EffectPosition[]{
            ImmersiveUIConfig.EffectPosition.LEFT, ImmersiveUIConfig.EffectPosition.RIGHT})
        {
            config.position = side;
            assertEquals(new Dimension(27, 53), draw().getSize());
        }
    }

    @Test
    public void backgroundsMatchTheOrbsAndHideTheNativeHitpointsBar()
    {
        when(client.getVarpValue(VarPlayerID.SA_ENERGY)).thenReturn(0);
        Rectangle area = draw();
        // Shared lines look like the rest.
        for (int y = 0; y < 4; y++)
            assertEquals(StatusCells.EDGE.getRGB(), image.getRGB(area.x, area.y + y * (CharacterBars.HEIGHT - 1)));
        assertFalse(solid(area, 12));
        when(player.getHealthRatio()).thenReturn(20);
        config.fixed = false;
        area = draw();
        assertTrue(solid(area, 12));
        assertFalse(solid(area, 10));
        config.hp = false;
        area = draw();
        assertFalse(solid(area, 12));
    }

    // Whether the empty special attack bar at the bottom has an opaque pixel in this column.
    private boolean solid(Rectangle area, int x)
    {
        for (int y = 1; y < CharacterBars.HEIGHT; y++)
            if (image.getRGB(area.x + x, area.y + area.height - y) >>> 24 == 255) return true;
        return false;
    }

    @Test
    public void rowsPlaceTimersUnderIconsAndTurnYellowNearTheEnd()
    {
        config.show = false;
        config.icons = true;
        config.timer = ImmersiveUIConfig.EffectTimer.TICKS;
        config.layout = ImmersiveUIConfig.EffectLayout.ROW;
        sprite(SpriteID.PvpwIcons._3, Color.BLUE);
        sprite(SpriteID.Hitmark.BURN_DAMAGE, Color.ORANGE);
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(130);
        tick(0);
        Rectangle one = draw();
        assertEquals(38, one.height);
        assertFalse(contains(new Color(0xffdd00)));
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL)).thenReturn(8);
        tick(25);
        Rectangle two = draw();
        assertEquals(38, two.height);
        assertEquals(53, two.width);
        assertTrue(contains(new Color(0xffdd00)));
    }

    @Test
    public void harmCountsInRedAndImmunityInGreenWithTheSameIcon()
    {
        config.show = false;
        config.icons = true;
        config.timer = ImmersiveUIConfig.EffectTimer.TICKS;
        sprite(SpriteID.PvpwIcons._3, Color.BLUE);
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(150);
        tick(1);
        draw();
        assertTrue(contains(Color.BLUE) && contains(new Color(0xdd0000)));
        assertFalse(contains(new Color(0x00bb00)));
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(80);
        tick(2);
        draw();
        assertTrue(contains(Color.BLUE) && contains(new Color(0x00bb00)));
        assertFalse(contains(new Color(0xdd0000)));
        tick(79);
        draw();
        assertTrue(contains(new Color(0x00bb00)));
        assertFalse(contains(new Color(0xffdd00)));
        config.timer = ImmersiveUIConfig.EffectTimer.OFF;
        assertNull(draw());
    }

    private void sprite(int id, Color colour)
    {
        BufferedImage picture = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.setColor(colour);
        g.fillRect(0, 0, 24, 24);
        g.dispose();
        SpritePixels pixels = mock(SpritePixels.class);
        when(pixels.toBufferedImage()).thenReturn(picture);
        when(client.getSprites(any(), eq(id), eq(0))).thenReturn(new SpritePixels[]{pixels});
    }

    private boolean contains(Color colour)
    {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) if (image.getRGB(x, y) == colour.getRGB()) return true;
        return false;
    }

    @Test
    public void teleblockImmunityAndPrayerLockExpire()
    {
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(60);
        tick(1);
        assertFalse(effects.active(Effect.TELEBLOCK));
        assertEquals(60, effects.remaining(Effect.TELEBLOCK_IMMUNITY));

        ChatMessage message = new ChatMessage();
        message.setType(ChatMessageType.GAMEMESSAGE);
        message.setMessage("Your protection prayers have been disabled!");
        effects.message(client, message);
        assertEquals(8, effects.remaining(Effect.PRAYER_LOCK));
        tick(9);
        assertFalse(effects.active(Effect.PRAYER_LOCK));
    }

    @Test
    public void countersBecomeRemainingTicks()
    {
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(150);
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(-40);
        tick(10);
        assertEquals(50, effects.remaining(Effect.TELEBLOCK));
        assertFalse(effects.active(Effect.POISON) || effects.active(Effect.VENOM) || effects.active(Effect.DISEASE));
        tick(14);
        assertEquals(46, effects.remaining(Effect.TELEBLOCK));
        when(client.getVarbitValue(VarbitID.TELEBLOCK_CYCLES)).thenReturn(100);
        tick(20);
        assertFalse(effects.active(Effect.TELEBLOCK));
        effects.reset();
        for (Effect effect : Effect.values()) assertFalse(effects.active(effect));
        assertEquals("1:12", CharacterBars.time(120, ImmersiveUIConfig.EffectTimer.SECONDS));
        assertEquals("6", CharacterBars.time(10, ImmersiveUIConfig.EffectTimer.SECONDS));
        assertEquals("10", CharacterBars.time(10, ImmersiveUIConfig.EffectTimer.TICKS));
        assertNull(CharacterBars.time(10, ImmersiveUIConfig.EffectTimer.OFF));
    }

    @Test
    public void poisonTimerWaitsForAHitAfterLogin()
    {
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(20);
        when(client.getVarpValue(VarPlayerID.DISEASE)).thenReturn(5);
        tick(5);
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.POISON));
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.DISEASE));
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(19);
        tick(9);
        assertEquals(30, effects.remaining(Effect.POISON));
        tick(19);
        assertEquals(20, effects.remaining(Effect.POISON));
        when(client.getVarpValue(VarPlayerID.POISON)).thenReturn(1_000_001);
        tick(39);
        assertEquals(30, effects.remaining(Effect.VENOM));
        assertFalse(effects.active(Effect.POISON));
    }

    @Test
    public void corruptionLearnsItsDrainIntervalAndBurnShowsDamage()
    {
        when(client.getVarbitValue(VarbitID.CORRUPTION_TARGET_ITERATIONS)).thenReturn(3);
        when(client.getVarbitValue(VarbitID.CORRUPTION_BASE_DAMAGE)).thenReturn(2);
        tick(1);
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.CORRUPTION));
        when(client.getVarbitValue(VarbitID.CORRUPTION_CURRENT_ITERATIONS)).thenReturn(3);
        tick(2);
        assertFalse(effects.active(Effect.CORRUPTION));

        when(client.getVarbitValue(VarbitID.CORRUPTION_CURRENT_ITERATIONS)).thenReturn(0);
        tick(10);
        assertEquals(30, effects.remaining(Effect.CORRUPTION));
        assertEquals(2, effects.drain());
        tick(14);
        assertEquals(26, effects.remaining(Effect.CORRUPTION));
        assertEquals(6, effects.nextDrain());
        when(client.getVarbitValue(VarbitID.CORRUPTION_CURRENT_ITERATIONS)).thenReturn(1);
        tick(15);
        assertEquals(10, effects.remaining(Effect.CORRUPTION));
        assertEquals(5, effects.nextDrain());
        assertEquals(4, effects.drain());

        when(client.getVarbitValue(VarbitID.CORRUPTION_TARGET_ITERATIONS)).thenReturn(0);
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_TOTAL)).thenReturn(8);
        when(client.getVarbitValue(VarbitID.PLAYER_OWN_BURN_DAMAGE_HITSPLAT_SIZE)).thenReturn(2);
        tick(16);
        assertFalse(effects.active(Effect.CORRUPTION));
        assertEquals(StatusEffects.UNTIMED, effects.remaining(Effect.BURN));
        assertEquals(8, effects.burnTotal());
        assertEquals(2, effects.burnHit());
        config.show = false;
        assertNull(draw());
        config.timer = ImmersiveUIConfig.EffectTimer.SECONDS;
        assertEquals(12, draw().height);
        assertFalse(contains(new Color(0xffdd00)));
    }

    private void frozenMessage(ChatMessageType type)
    {
        ChatMessage message = new ChatMessage();
        message.setType(type);
        message.setMessage("<col=ef1020>You have been frozen!</col>");
        effects.message(client, message);
    }

    @Test
    public void freezeNeedsTheMessageForIceSpellsAndEndsOnMovement()
    {
        when(player.getWorldLocation()).thenReturn(new WorldPoint(3200, 3200, 0));
        tick(1);
        when(player.hasSpotAnim(361)).thenReturn(true);
        effects.graphic(client, player);
        assertFalse(effects.active(Effect.FREEZE));
        frozenMessage(ChatMessageType.PUBLICCHAT);
        assertFalse(effects.active(Effect.FREEZE));
        frozenMessage(ChatMessageType.GAMEMESSAGE);
        assertEquals(8, effects.remaining(Effect.FREEZE));
        tick(4);
        assertEquals(5, effects.remaining(Effect.FREEZE));
        assertFalse(effects.active(Effect.FREEZE_IMMUNITY));
        when(player.getWorldLocation()).thenReturn(new WorldPoint(3201, 3200, 0));
        tick(5);
        assertFalse(effects.active(Effect.FREEZE) || effects.active(Effect.FREEZE_IMMUNITY));

        when(player.hasSpotAnim(361)).thenReturn(false);
        when(client.getTickCount()).thenReturn(6);
        frozenMessage(ChatMessageType.GAMEMESSAGE);
        assertEquals(32, effects.remaining(Effect.FREEZE));
        when(player.hasSpotAnim(367)).thenReturn(true);
        effects.graphic(client, player);
        assertEquals(24, effects.remaining(Effect.FREEZE));
        tick(30);
        assertFalse(effects.active(Effect.FREEZE));
        assertEquals(5, effects.remaining(Effect.FREEZE_IMMUNITY));

        when(player.hasSpotAnim(367)).thenReturn(false);
        when(player.hasSpotAnim(179)).thenReturn(true);
        effects.graphic(client, player);
        assertFalse(effects.active(Effect.FREEZE));
        tick(35);
        assertFalse(effects.active(Effect.FREEZE_IMMUNITY));
        effects.graphic(client, player);
        tick(45);
        effects.graphic(client, player);
        assertEquals(14, effects.remaining(Effect.FREEZE));
        frozenMessage(ChatMessageType.GAMEMESSAGE);
        assertEquals(14, effects.remaining(Effect.FREEZE));
        effects.death();
        tick(46);
        assertFalse(effects.active(Effect.FREEZE) || effects.active(Effect.FREEZE_IMMUNITY));
    }
}
