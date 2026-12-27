package com.immersiveui;

import com.google.inject.Guice;
import com.immersiveui.ImmersiveUIConfig.TabPreset;
import com.immersiveui.ImmersiveUIConfig.Visibility;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.Player;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.PostClientTick;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigDescriptor;
import net.runelite.client.config.ConfigItemDescriptor;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigSectionDescriptor;
import net.runelite.client.config.Keybind;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.input.KeyListener;
import net.runelite.client.game.NPCManager;
import net.runelite.client.input.KeyManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class PluginLifecycleTest
{
    @Test
    public void immersiveUIKeepsExistingProfileKeys()
    {
        ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
        assertEquals("Immersive UI", plugin.getName());
        assertEquals("MinimalOsPlugin", ImmersiveUIPlugin.class
            .getAnnotation(net.runelite.client.plugins.PluginDescriptor.class).configName());
        assertEquals("minimalos", ImmersiveUIConfig.GROUP);
        assertEquals("MinimalOSOrbGroup", new OrbGroupOverlay(plugin, null, mock(ConfigManager.class)).getName());
    }

    @Test
    public void configIsDiscoverableByRuneLite()
    {
        ConfigManager manager = mock(ConfigManager.class);
        when(manager.getConfigDescriptor(any())).thenCallRealMethod();
        ConfigDescriptor descriptor = manager.getConfigDescriptor(new ImmersiveUIConfig() {});
        Set<String> sections = new HashSet<>();
        Set<Integer> sectionOrder = new HashSet<>();
        for (ConfigSectionDescriptor section : descriptor.getSections())
        {
            assertTrue(sections.add(section.getKey()));
            assertTrue(sectionOrder.add(section.position()));
        }
        Set<String> positions = new HashSet<>();
        Map<String, String> groups = new HashMap<>();
        for (ConfigItemDescriptor item : descriptor.getItems())
        {
            String section = item.getItem().section();
            assertTrue(sections.contains(section));
            assertTrue(positions.add(section + "/" + item.getItem().position()));
            assertNull(groups.put(item.getItem().keyName(), section));
        }
        assertEquals(sections, new HashSet<>(groups.values()));
        assertEquals("general", groups.get("toggleMinimap"));
        assertEquals("general", groups.get("includeCompass"));
        assertEquals("general", groups.get("includeMinimapButtons"));
        assertEquals("map", groups.get("logoutX"));
        assertFalse(groups.containsKey("logout"));
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        for (String key : new String[]{"minimapStyle", "terrainBrightness", "terrainSaturation"}) assertFalse(groups.containsKey(key));
        assertEquals("map", groups.get("frame"));
        assertEquals(ImmersiveUIConfig.FrameStyle.NATIVE, defaults.frame());
        assertEquals(3, ImmersiveUIConfig.FrameStyle.values().length);
        assertFalse(defaults.includeMinimapButtons());
        for (String key : new String[]{"toggleHud", "includeBuffs"}) assertFalse(groups.containsKey(key));
        assertEquals(Visibility.NATIVE, defaults.logoutX());
        assertEquals(ImmersiveUIConfig.OrbSide.NATIVE, defaults.orbSide());
        assertEquals(ImmersiveUIConfig.OrbStyle.NATIVE, defaults.orbStyle());
        assertEquals(100, defaults.orbBrightness());
        assertEquals(20, defaults.orbTransparency());
        assertEquals("orbs", groups.get("orbTransparency"));
        assertEquals(ImmersiveUIConfig.Anchor.NATIVE, defaults.anchor());
        assertArrayEquals(new ImmersiveUIConfig.Anchor[]{ImmersiveUIConfig.Anchor.NATIVE,
            ImmersiveUIConfig.Anchor.SIDE_PANEL, ImmersiveUIConfig.Anchor.FREE_MOVEMENT},
            ImmersiveUIConfig.Anchor.values());
        assertEquals(3, ImmersiveUIConfig.OrbStyle.values().length);
        assertEquals("tabs", groups.get("tabPreset"));
        assertEquals("tabs", groups.get("closeTabGaps"));
        assertEquals("tabs", groups.get("hideTabsIdle"));
        assertEquals("tabs", groups.get("showTabsCombat"));
        assertEquals("tabs", groups.get("tabLayout"));
        assertFalse(defaults.hideTabsIdle() || defaults.showTabsCombat());
        assertEquals(ImmersiveUIConfig.TabLayout.NATIVE, defaults.tabLayout());
        assertEquals("tabs", groups.get("idleDelay"));
        for (String key : new String[]{"dim", "dimSidePanel", "shade", "idleShade", "brighten"})
            assertFalse(groups.containsKey(key));
        assertEquals(19, groups.values().stream().filter("tabs"::equals).count());
        assertFalse(sections.contains("individualTabs"));
        assertFalse(groups.containsKey("allTabs") || groups.containsKey("combatTabs") || groups.containsKey("socialTabs"));
        assertEquals(4, TabPreset.values().length);
        assertEquals(TabPreset.NATIVE, new ImmersiveUIConfig() {}.tabPreset());
        for (String meter : new String[]{"hp", "prayer", "run", "special"})
        {
            assertEquals("bars", groups.get(meter + "Edge"));
            assertEquals("colours", groups.get(meter + "Color"));
            assertEquals("effects", groups.get(meter + "GlowMode"));
            assertEquals("effects", groups.get(meter + "GlowValue"));
        }
        assertEquals("general", groups.get("orbInset"));
        assertEquals("overhead", groups.get("characterTransparency"));
        assertFalse(sections.contains("orbVisibility") || sections.contains("feed"));
        for (String key : new String[]{"orbVisibility", "orbStyle", "orbBrightness", "orbSide", "order", "gap",
            "anchor"})
            assertEquals("orbs", groups.get(key));
        for (String key : new String[]{"block", "hp", "prayer", "runOrb", "spec"}) assertFalse(groups.containsKey(key));
        for (String key : new String[]{"chatMode", "fadeChat", "onlyHidden", "showTypingInput", "game",
            "publicChat", "friends", "privateChat", "duration", "fadeTime", "lines", "feedWidth",
            "feedX", "feedY", "requests"})
            assertEquals("chat", groups.get(key));
        for (String key : new String[]{"feedColor", "backColor", "privateColor", "clanColor",
            "gameColor", "requestColor", "nameColor", "notificationColor", "friendsColor", "guestColor",
            "groupColor", "broadcastColor", "examineColor", "gameColours"})
            assertEquals("chatColours", groups.get(key));
        for (String key : new String[]{"xpTracker", "grave", "multi"}) assertEquals("map", groups.get(key));
        for (String key : new String[]{"mouseText", "actions", "combatSeconds"}) assertEquals("general", groups.get(key));
        for (String key : new String[]{"panelEffect", "overheadEffect", "glowStrength", "breathTicks"})
            assertEquals("effects", groups.get(key));
        String[] order = {"general", "map", "tabs", "bars", "overhead", "colours", "effects", "debuffs", "chat", "chatColours"};
        int[] sizes = {10, 12, 19, 10, 17, 6, 12, 6, 15, 14};
        assertEquals(11, sections.size());
        for (int i = 0; i < order.length; i++)
        {
            String section = order[i];
            assertEquals(section, sizes[i], groups.values().stream().filter(section::equals).count());
        }
        assertEquals("general", groups.get("includeOrbs"));
        assertEquals(ImmersiveUIConfig.MouseText.NATIVE, defaults.mouseText());
        assertFalse(defaults.characterRun() || defaults.characterSpecial() || defaults.playerText());
        assertFalse(defaults.characterBars() || defaults.debuffIcons());
        assertTrue(defaults.characterText());
        assertFalse(defaults.characterFixed());
        assertTrue(defaults.replaceBars());
        assertEquals(ImmersiveUIConfig.BarEffect.BREATHING, defaults.panelEffect());
        assertEquals(ImmersiveUIConfig.BarEffect.OFF, defaults.overheadEffect());
        assertEquals(50, defaults.characterWidth());
        assertEquals(12, defaults.characterBarHeight());
        assertEquals(ImmersiveUIConfig.PanelVisibility.ALWAYS, defaults.characterVisibility());
        assertEquals(ImmersiveUIConfig.BarVisibility.ALWAYS, defaults.barsVisibility());
        assertEquals(40, defaults.characterTransparency());
        assertEquals(5, defaults.characterHeight());
        assertEquals(MeterColours.HITPOINTS, defaults.hpColor());
        assertEquals(MeterColours.PRAYER, defaults.prayerColor());
        assertEquals(MeterColours.RUN, defaults.runColor());
        assertEquals(MeterColours.SPECIAL, defaults.specialColor());
        assertEquals(ImmersiveUIConfig.PrayerFlick.OFF, defaults.characterFlick());
        Set<String> keys = groups.keySet();
        assertTrue(keys.contains("pauseKey"));
        assertFalse(keys.contains("f12"));
        assertFalse(keys.contains("camera"));
        assertTrue(keys.contains("showTypingInput"));
        assertFalse(keys.contains("hideAfterCombatDelay") || keys.contains("characterCombat") || keys.contains("characterHpColor"));
    }

    @Test
    public void importsEveryLegacyTabCombinationAndRetainsIndividualHides()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (Visibility all : Visibility.values())
        for (Visibility combat : Visibility.values())
        for (Visibility social : Visibility.values())
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "allTabs", Visibility.class)).thenReturn(all);
            when(settings.getConfiguration(group, "combatTabs", Visibility.class)).thenReturn(combat);
            when(settings.getConfiguration(group, "socialTabs", Visibility.class)).thenReturn(social);
            when(settings.getConfiguration(group, "prayerTab", Visibility.class)).thenReturn(Visibility.HIDDEN);
            when(settings.getConfiguration(group, "tabPreset", TabPreset.class)).thenReturn(TabPreset.NATIVE);
            doAnswer(i -> {
                String key = i.getArgument(1);
                Object value = i.getArgument(2);
                doReturn(value).when(settings).getConfiguration(group, key, value.getClass());
                return null;
            }).when(settings).setConfiguration(eq(group), anyString(), any(Object.class));
            TabSettings.upgrade(settings);
            TabPreset preset = settings.getConfiguration(group, "tabPreset", TabPreset.class);
            Visibility inventory = settings.getConfiguration(group, "inventoryTab", Visibility.class);
            Visibility music = settings.getConfiguration(group, "musicTab", Visibility.class);
            for (boolean closed : new boolean[]{true, false})
            {
                assertEquals(all.hide(closed, true) || combat.hide(closed, true), preset == TabPreset.HIDE_ALL
                    || preset == TabPreset.HIDE_COMBAT || inventory != null && inventory.hide(closed, true));
                assertEquals(all.hide(closed, true) || social.hide(closed, true), preset == TabPreset.HIDE_ALL
                    || preset == TabPreset.HIDE_SOCIAL || music != null && music.hide(closed, true));
            }
            assertEquals(Visibility.HIDDEN, settings.getConfiguration(group, "prayerTab", Visibility.class));
            verify(settings).setConfiguration(group, "tabPresetImported", true);
            when(settings.getConfiguration(group, "tabPresetImported")).thenReturn("true");
            TabSettings.upgrade(settings);
            verify(settings, times(1)).setConfiguration(group, "tabPresetImported", true);
        }
    }

    @Test
    public void bothSetsOfBarsShareOneColourAfterUpgrading()
    {
        String group = ImmersiveUIConfig.GROUP;
        ConfigManager settings = mock(ConfigManager.class);
        // An old default follows the orb, an overhead colour wins and a side panel colour stays.
        when(settings.getConfiguration(group, "hpColor", Color.class)).thenReturn(new Color(143, 6, 2));
        when(settings.getConfiguration(group, "prayerColor", Color.class)).thenReturn(Color.PINK);
        when(settings.getConfiguration(group, "characterPrayerColor", Color.class)).thenReturn(Color.CYAN);
        when(settings.getConfiguration(group, "runColor", Color.class)).thenReturn(Color.PINK);
        when(settings.getConfiguration(group, "specialColor", Color.class)).thenReturn(new Color(237, 198, 54, 210));
        LayoutSettings.upgrade(settings);
        verify(settings).setConfiguration(group, "hpColor", MeterColours.HITPOINTS);
        verify(settings).setConfiguration(group, "prayerColor", Color.CYAN);
        verify(settings, never()).setConfiguration(eq(group), eq("runColor"), any(Color.class));
        verify(settings, never()).unsetConfiguration(group, "runColor");
        verify(settings).setConfiguration(group, "specialColor", MeterColours.SPECIAL);
        verify(settings).setConfiguration(group, "layoutImported", true);
    }

    @Test
    public void brightOrbColoursSoftenOnceAndOtherChoicesStay()
    {
        String group = ImmersiveUIConfig.GROUP;
        ConfigManager settings = mock(ConfigManager.class);
        when(settings.getConfiguration(group, "layoutImported")).thenReturn("true");
        when(settings.getConfiguration(group, "hpColor", Color.class)).thenReturn(new Color(0x980502));
        when(settings.getConfiguration(group, "prayerColor", Color.class)).thenReturn(new Color(0x3b2b58));
        when(settings.getConfiguration(group, "runColor", Color.class)).thenReturn(new Color(0x919185));
        when(settings.getConfiguration(group, "specialColor", Color.class)).thenReturn(Color.PINK);
        LayoutSettings.upgrade(settings);
        verify(settings).setConfiguration(group, "hpColor", MeterColours.HITPOINTS);
        verify(settings).setConfiguration(group, "prayerColor", MeterColours.PRAYER);
        verify(settings).setConfiguration(group, "runColor", MeterColours.RUN);
        verify(settings, never()).setConfiguration(eq(group), eq("specialColor"), any(Color.class));
        verify(settings).setConfiguration(group, "coloursImported", true);

        // Picking the old colour again keeps it.
        settings = mock(ConfigManager.class);
        when(settings.getConfiguration(group, "coloursImported")).thenReturn("true");
        when(settings.getConfiguration(group, "hpColor", Color.class)).thenReturn(new Color(0x980502));
        LayoutSettings.upgrade(settings);
        verify(settings, never()).setConfiguration(eq(group), eq("hpColor"), any(Color.class));
    }

    @Test
    public void aCellGapPickedByHandBecomesTheInset()
    {
        String group = ImmersiveUIConfig.GROUP;
        String[][] cases = {{"BLACK_CELLS", "3", null}, {"BLACK_CELLS", "14", "14"}, {"STRIP", "0", "0"}, {"NATIVE", "14", null}};
        for (String[] old : cases)
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "orbStyle")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "gap")).thenReturn(old[1]);
            LayoutSettings.upgrade(settings);
            if (old[2] == null) verify(settings, never()).setConfiguration(eq(group), eq("orbInset"), any(Integer.class));
            else verify(settings).setConfiguration(group, "orbInset", Integer.valueOf(old[2]));
            verify(settings).setConfiguration(group, "insetImported", true);
        }
        assertEquals(10, new ImmersiveUIConfig() {}.orbInset());
    }

    @Test
    public void theOldInsetDefaultRisesOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"8", null}, {"6", null}, {"8", "true"}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "insetImported")).thenReturn("true");
            when(settings.getConfiguration(group, "orbInset")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "insetRaised")).thenReturn(old[1]);
            LayoutSettings.upgrade(settings);
            verify(settings, times("8".equals(old[0]) && old[1] == null ? 1 : 0)).setConfiguration(group, "orbInset", 10);
        }
    }

    @Test
    public void theOldOrbBackgroundDarkensOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"60", null}, {"40", null}, {"60", "true"}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "orbTransparency")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "orbBackgroundImported")).thenReturn(old[1]);
            LayoutSettings.upgrade(settings);
            verify(settings, times("60".equals(old[0]) && old[1] == null ? 1 : 0)).setConfiguration(group, "orbTransparency", 20);
        }
    }

    @Test
    public void theOldOverheadBackgroundDarkensOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"60", null}, {"40", null}, {"60", "true"}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "characterTransparency")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "overheadBackgroundImported")).thenReturn(old[1]);
            LayoutSettings.upgrade(settings);
            verify(settings, times("60".equals(old[0]) && old[1] == null ? 1 : 0))
                .setConfiguration(group, "characterTransparency", 40);
        }
    }

    @Test
    public void menusUseSentenceCaseAndUnitsStayOutOfNames()
    {
        for (java.lang.reflect.Method method : ImmersiveUIConfig.class.getDeclaredMethods())
        {
            net.runelite.client.config.ConfigItem item = method.getAnnotation(net.runelite.client.config.ConfigItem.class);
            if (item == null) continue;
            assertFalse(item.name(), item.name().matches(".*\\((px|s|%)\\)"));
            if (!method.getReturnType().isEnum()) continue;
            for (Object choice : method.getReturnType().getEnumConstants())
            {
                // This is the text RuneLite puts in the menu.
                String text = net.runelite.client.util.Text.titleCase((Enum<?>) choice);
                assertEquals(text.charAt(0) + text.substring(1).toLowerCase(java.util.Locale.ROOT), text);
            }
        }
    }

    @Test
    public void theCombatDelayCarriesOverToSeconds()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"5", null}, {"0", "10"}, {"10", "10"}, {"18", "11"}, {"100", "60"}, {null, null}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "combatLinger")).thenReturn(old[0]);
            LayoutSettings.upgrade(settings);
            if (old[1] == null) verify(settings, never()).setConfiguration(eq(group), eq("combatSeconds"), any(Integer.class));
            else verify(settings).setConfiguration(group, "combatSeconds", Integer.valueOf(old[1]));
            verify(settings, times(old[0] == null ? 0 : 1)).unsetConfiguration(group, "combatLinger");
        }
        assertEquals(20, new ImmersiveUIConfig() {}.combatSeconds());
    }

    @Test
    public void orbArrangementsCarryOverToSides()
    {
        String group = ImmersiveUIConfig.GROUP;
        Object[][] cases = {
            {"ROW", "SIDE_PANEL", ImmersiveUIConfig.OrbSide.ABOVE}, {"ROW", "NATIVE", ImmersiveUIConfig.OrbSide.BELOW},
            {"COLUMN", "SIDE_PANEL", ImmersiveUIConfig.OrbSide.LEFT}, {"COLUMN", "FREE_MOVEMENT", ImmersiveUIConfig.OrbSide.LEFT},
            {"TWO_ROWS", "SIDE_PANEL", ImmersiveUIConfig.OrbSide.TWO_ROWS}, {"NATIVE", null, ImmersiveUIConfig.OrbSide.NATIVE}};
        for (Object[] old : cases)
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "layout")).thenReturn((String) old[0]);
            when(settings.getConfiguration(group, "anchor")).thenReturn((String) old[1]);
            LayoutSettings.upgrade(settings);
            verify(settings).setConfiguration(group, "orbSide", (ImmersiveUIConfig.OrbSide) old[2]);
            verify(settings).unsetConfiguration(group, "layout");
        }
        ConfigManager fresh = mock(ConfigManager.class);
        LayoutSettings.upgrade(fresh);
        verify(fresh, never()).setConfiguration(eq(group), eq("orbSide"), any(Object.class));
    }

    @Test
    public void combatChoicesAndOldDefaultsCarryOverOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        ConfigManager settings = mock(ConfigManager.class);
        when(settings.getConfiguration(group, "hideAfterCombatDelay")).thenReturn("10");
        when(settings.getConfiguration(group, "characterCombat")).thenReturn("true");
        when(settings.getConfiguration(group, "characterBarHeight")).thenReturn("14");
        when(settings.getConfiguration(group, "characterWidth")).thenReturn("54");
        when(settings.getConfiguration(group, "glowEnabled")).thenReturn("false");
        when(settings.getConfiguration(group, "characterFixed")).thenReturn("true");
        LayoutSettings.upgrade(settings);
        when(settings.getConfiguration(group, "layoutImported")).thenReturn("true");
        when(settings.getConfiguration(group, "effectsImported")).thenReturn("true");
        when(settings.getConfiguration(group, "positionImported")).thenReturn("true");
        when(settings.getConfiguration(group, "overheadCompacted")).thenReturn("true");
        LayoutSettings.upgrade(settings);
        verify(settings, times(1)).setConfiguration(group, "barsVisibility", ImmersiveUIConfig.BarVisibility.IN_COMBAT);
        verify(settings, times(1)).setConfiguration(group, "characterVisibility", ImmersiveUIConfig.PanelVisibility.IN_COMBAT);
        verify(settings, times(1)).setConfiguration(group, "characterBarHeight", 12);
        verify(settings, times(1)).setConfiguration(group, "characterWidth", 50);
        verify(settings, times(1)).setConfiguration(group, "panelEffect", ImmersiveUIConfig.BarEffect.OFF);
        verify(settings, times(1)).unsetConfiguration(group, "characterGlow");
        verify(settings, times(1)).setConfiguration(group, "characterFixed", false);

        ConfigManager chosen = mock(ConfigManager.class);
        when(chosen.getConfiguration(group, "hideAfterCombatDelay")).thenReturn("0");
        when(chosen.getConfiguration(group, "characterBarHeight")).thenReturn("20");
        when(chosen.getConfiguration(group, "characterWidth")).thenReturn("60");
        when(chosen.getConfiguration(group, "glowEnabled")).thenReturn("true");
        LayoutSettings.upgrade(chosen);
        // Only the eleven markers.
        verify(chosen, times(11)).setConfiguration(eq(group), anyString(), any(Object.class));
    }

    @Test
    public void theDebuffPanelAndTheFirstIconSwitchesBecomeAPlace()
    {
        String group = ImmersiveUIConfig.GROUP;
        ImmersiveUIConfig.IconAnchor side = ImmersiveUIConfig.IconAnchor.SIDE_PANEL,
            overhead = ImmersiveUIConfig.IconAnchor.OVERHEAD_BARS;
        // The panel and where it was attached, then the switches beside the bars and around the side panel.
        for (Object[] old : new Object[][]{{"true", "CHARACTER", null, null, overhead}, {"true", "SIDE_PANEL", null, null, side},
            {"true", null, null, null, side}, {"false", "CHARACTER", null, null, null}, {null, null, null, null, null},
            {null, null, "true", "false", overhead}, {null, null, "false", "true", side}, {null, null, "true", "true", side},
            {null, null, "false", "false", null}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            String[] keys = {"debuffPanel", "debuffAnchor", "overheadIcons", "sideIcons"};
            for (int i = 0; i < keys.length; i++) when(settings.getConfiguration(group, keys[i])).thenReturn((String) old[i]);
            when(settings.getConfiguration(group, "buffPanel")).thenReturn("true");
            when(settings.getConfiguration(group, "iconSide")).thenReturn("LEFT");
            when(settings.getConfiguration(group, "panelTimer")).thenReturn("TICKS");
            LayoutSettings.upgrade(settings);
            verify(settings, times(old[4] == null ? 0 : 1)).setConfiguration(group, "debuffIcons", true);
            // The side panel is the default place and keeps its side.
            verify(settings, times(old[4] == overhead ? 1 : 0)).setConfiguration(group, "iconAnchor", overhead);
            verify(settings, times(old[4] == overhead ? 1 : 0)).setConfiguration(group, "iconSide",
                ImmersiveUIConfig.PanelSide.RIGHT);
            verify(settings).unsetConfiguration(group, "buffPanel");
            for (int i = 0; i < keys.length; i++)
                verify(settings, times(old[i] == null ? 0 : 1)).unsetConfiguration(group, keys[i]);
            verify(settings, never()).unsetConfiguration(group, "iconSide");
            verify(settings, never()).unsetConfiguration(group, "panelTimer");
        }
    }

    @Test
    public void orbsThatWereLightenedGoBack()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"40", "true"}, {"35", "true"}, {"40", null}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "orbTransparency")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "orbsLightened")).thenReturn(old[1]);
            LayoutSettings.upgrade(settings);
            verify(settings, times("40".equals(old[0]) && old[1] != null ? 1 : 0)).setConfiguration(group, "orbTransparency", 20);
            verify(settings, times(old[1] == null ? 0 : 1)).unsetConfiguration(group, "orbsLightened");
        }
    }

    @Test
    public void overheadBarsRiseOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"0", null}, {"-10", null}, {"0", "true"}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "characterHeight")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "overheadRaised")).thenReturn(old[1]);
            LayoutSettings.upgrade(settings);
            verify(settings, times("0".equals(old[0]) && old[1] == null ? 1 : 0)).setConfiguration(group, "characterHeight", 5);
        }
    }

    @Test
    public void oldOverheadSizesAndBackgroundCarryOverOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        String[][] cases = {{"54", "14", "20", null}, {"48", "12", "20", null}, {"60", "16", "35", null}, {"54", "14", "20", "true"}};
        for (String[] old : cases)
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "characterWidth")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "characterBarHeight")).thenReturn(old[1]);
            when(settings.getConfiguration(group, "characterTransparency")).thenReturn(old[2]);
            when(settings.getConfiguration(group, "overheadCompacted")).thenReturn(old[3]);
            LayoutSettings.upgrade(settings);
            boolean first = old[3] == null;
            verify(settings, times(first && "54".equals(old[0]) ? 1 : 0)).setConfiguration(group, "characterWidth", 50);
            verify(settings, times(first && !"16".equals(old[1]) ? 1 : 0)).setConfiguration(group, "characterBarHeight", 12);
            verify(settings, times(first && "20".equals(old[2]) ? 1 : 0)).setConfiguration(group, "characterTransparency", 40);
        }
    }

    @Test
    public void theSmallerOverheadBarsGrowOnce()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String[] old : new String[][]{{"40", "10", null}, {"60", "20", null}, {"40", "10", "true"}})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "overheadCompacted")).thenReturn("true");
            when(settings.getConfiguration(group, "characterWidth")).thenReturn(old[0]);
            when(settings.getConfiguration(group, "characterBarHeight")).thenReturn(old[1]);
            when(settings.getConfiguration(group, "overheadEnlarged")).thenReturn(old[2]);
            LayoutSettings.upgrade(settings);
            int times = "40".equals(old[0]) && old[2] == null ? 1 : 0;
            verify(settings, times(times)).setConfiguration(group, "characterWidth", 50);
            verify(settings, times(times)).setConfiguration(group, "characterBarHeight", 12);
        }
    }

    @Test
    public void importsPreviousBarPositionsAndCustomColoursOnce()
    {
        ConfigManager settings = mock(ConfigManager.class);
        String group = ImmersiveUIConfig.GROUP;
        when(settings.getConfiguration(group, "left", ImmersiveUIConfig.Meter.class)).thenReturn(ImmersiveUIConfig.Meter.RUN);
        when(settings.getConfiguration(group, "right", ImmersiveUIConfig.Meter.class)).thenReturn(ImmersiveUIConfig.Meter.HITPOINTS);
        when(settings.getConfiguration(group, "leftColor", java.awt.Color.class)).thenReturn(java.awt.Color.PINK);
        when(settings.getConfiguration(group, "glowStrength")).thenReturn("80");
        BarSettings.upgrade(settings);
        when(settings.getConfiguration(group, "barPositionsImported")).thenReturn("true");
        BarSettings.upgrade(settings);
        verify(settings).setConfiguration(group, "hpEdge", ImmersiveUIConfig.Edge.RIGHT);
        verify(settings).setConfiguration(group, "runEdge", ImmersiveUIConfig.Edge.LEFT);
        verify(settings).setConfiguration(group, "prayerEdge", ImmersiveUIConfig.Edge.OFF);
        verify(settings).setConfiguration(group, "specialEdge", ImmersiveUIConfig.Edge.OFF);
        verify(settings).setConfiguration(group, "runColor", java.awt.Color.PINK);
        verify(settings).setConfiguration(group, "glowStrength", 35);
    }

    @Test
    public void savedGlowBecomesBreathingAndItsOtherSettingsGo()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (boolean imported : new boolean[]{false, true})
        {
            ConfigManager settings = mock(ConfigManager.class);
            if (imported) when(settings.getConfiguration(group, "barPositionsImported")).thenReturn("true");
            when(settings.getConfiguration(group, "panelEffect")).thenReturn("GLOW");
            when(settings.getConfiguration(group, "overheadEffect")).thenReturn("OFF");
            when(settings.getConfiguration(group, "glowRadius")).thenReturn("4");
            BarSettings.upgrade(settings);
            verify(settings).setConfiguration(group, "panelEffect", ImmersiveUIConfig.BarEffect.BREATHING);
            verify(settings, never()).setConfiguration(eq(group), eq("overheadEffect"), any(Object.class));
            verify(settings).unsetConfiguration(group, "glowRadius");
            verify(settings, never()).unsetConfiguration(group, "glowStrength");
        }
    }

    @Test
    @SuppressWarnings("deprecation")
    public void injectionEventRegistrationAndShutdown()
    {
        ImmersiveUIPlugin plugin = new ImmersiveUIPlugin();
        Client client = mock(Client.class);
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_PRE_EOC);
        when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
        when(client.isMouseoverTextEnabled()).thenReturn(true);
        Widget map = mock(Widget.class);
        when(client.getWidget(InterfaceID.ToplevelPreEoc.MINIMAP)).thenReturn(map);
        KeyManager keys = mock(KeyManager.class);
        ConfigManager config = mock(ConfigManager.class);
        when(config.getConfiguration(ImmersiveUIConfig.GROUP, "frame")).thenReturn("WITH_PANEL");
        when(config.getConfiguration(ImmersiveUIConfig.GROUP, "anchor")).thenReturn("TOP_CENTER");
        when(config.getConfiguration(ImmersiveUIConfig.GROUP, "panelPreview")).thenReturn("true");
        boolean[] icons = {false};
        when(client.isResized()).thenReturn(true);
        when(config.getConfig(ImmersiveUIConfig.class)).thenReturn(new ImmersiveUIConfig()
        {
            public MouseText mouseText() { return MouseText.HIDE_ALL; }
            public boolean debuffIcons() { return icons[0]; }
            public boolean panelPreview() { return true; }
        });
        OverlayManager overlays = mock(OverlayManager.class);
        ClientThread thread = mock(ClientThread.class);
        doAnswer(i -> { ((Runnable) i.getArgument(0)).run(); return null; }).when(thread).invoke(any(Runnable.class));
        doAnswer(i -> { ((Runnable) i.getArgument(0)).run(); return null; }).when(thread).invokeLater(any(Runnable.class));
        Guice.createInjector(binder ->
        {
            binder.bind(Client.class).toInstance(client);
            binder.bind(ClientThread.class).toInstance(thread);
            binder.bind(KeyManager.class).toInstance(keys);
            binder.bind(ConfigManager.class).toInstance(config);
            binder.bind(NPCManager.class).toInstance(mock(NPCManager.class));
            binder.bind(RenderCallbackManager.class).toInstance(mock(RenderCallbackManager.class));
            binder.bind(OverlayManager.class).toInstance(overlays);
            binder.bind(ImmersiveUIPlugin.class).toInstance(plugin);
            binder.install(plugin);
        });
        EventBus bus = new EventBus();
        bus.register(plugin);
        plugin.startUp();
        verify(config).setConfiguration(ImmersiveUIConfig.GROUP, "frame", ImmersiveUIConfig.FrameStyle.NATIVE);
        verify(config).setConfiguration(ImmersiveUIConfig.GROUP, "anchor", ImmersiveUIConfig.Anchor.NATIVE);
        ArgumentCaptor<KeyListener> listener = ArgumentCaptor.forClass(KeyListener.class);
        verify(keys, times(3)).registerKeyListener(listener.capture());
        ArgumentCaptor<Overlay> overlay = ArgumentCaptor.forClass(Overlay.class);
        verify(overlays, times(10)).add(overlay.capture());
        verify(overlays, times(3)).add(any(FreeGroupOverlay.class));
        verify(overlays).add(any(HudOverlay.class));
        verify(overlays).add(any(CharacterBars.class));
        verify(overlays).add(any(DebuffIcons.class));
        verify(config).setConfiguration(ImmersiveUIConfig.GROUP, "panelPreview", false);
        verify(overlays).add(any(HitpointsBars.class));
        assertTrue(overlay.getAllValues().stream().anyMatch(o -> o instanceof OrbGroupOverlay && o.isMovable()));
        verify(overlays, times(2)).add(any(MapBoundsPass.class));
        bus.post(new PostClientTick());
        verify(client).setMouseoverTextEnabled(false);
        KeyEvent press = new KeyEvent(new Canvas(), KeyEvent.KEY_PRESSED, 0,
            InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, KeyEvent.VK_M, 'm')
        {
            @Override public int getExtendedKeyCode() { return KeyEvent.VK_M; }
        };
        assertEquals(new Keybind(KeyEvent.VK_M, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
            new ImmersiveUIConfig() {}.toggleMinimap());
        for (KeyListener registered : listener.getAllValues()) registered.keyPressed(press);
        assertTrue(press.isConsumed());
        bus.post(new PostClientTick());
        verify(map).setRelativeX(intThat(x -> x < -900));
        verify(map, never()).setHidden(anyBoolean());
        Player me = mock(Player.class);
        when(client.getLocalPlayer()).thenReturn(me);
        Hitsplat hitsplat = mock(Hitsplat.class);
        when(hitsplat.isMine()).thenReturn(true);
        HitsplatApplied hit = new HitsplatApplied();
        hit.setHitsplat(hitsplat);
        hit.setActor(mock(Player.class));
        bus.post(hit);
        plugin.hud.combat.sample(client);
        assertFalse(plugin.hud.fighting());
        hit.setActor(me);
        bus.post(hit);
        plugin.hud.combat.sample(client);
        assertTrue(plugin.hud.fighting());
        // The preview needs the icons.
        for (boolean shown : new boolean[]{false, true, false})
        {
            icons[0] = shown;
            bus.post(new GameTick());
            assertEquals(shown, plugin.effects.preview());
        }
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
        when(client.isResized()).thenReturn(false);
        bus.post(new PostClientTick());
        verify(client).setMouseoverTextEnabled(true);
        for (int code : new int[]{KeyEvent.VK_C, KeyEvent.VK_M, KeyEvent.VK_R})
        {
            KeyEvent fixedPress = new KeyEvent(new Canvas(), KeyEvent.KEY_PRESSED, 0,
                InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, code, (char) code)
            {
                @Override public int getExtendedKeyCode() { return code; }
            };
            for (KeyListener registered : listener.getAllValues()) registered.keyPressed(fixedPress);
            assertFalse(fixedPress.isConsumed());
        }
        when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL_OSRS_STRETCH);
        when(client.isResized()).thenReturn(true);
        bus.post(new PostClientTick());
        plugin.shutDown();
        bus.unregister(plugin);
        verify(client, times(2)).setMouseoverTextEnabled(true);
        for (Overlay registered : overlay.getAllValues()) verify(overlays).remove(registered);
        for (KeyListener registered : listener.getAllValues()) verify(keys).unregisterKeyListener(registered);
    }

    @Test
    public void minimalOrbProfilesMoveToBlackCells()
    {
        String group = ImmersiveUIConfig.GROUP;
        for (String style : new String[]{"NATIVE", "STRIP", "MINIMAL", "MINIMAL_HOVER", "MINIMAL_ICON"})
        {
            ConfigManager settings = mock(ConfigManager.class);
            when(settings.getConfiguration(group, "orbStyle")).thenReturn(style);
            when(settings.getConfiguration(group, "orbValues")).thenReturn("NEVER");
            ImmersiveUIPlugin.upgradeOrbStyle(settings);
            if (style.startsWith("MINIMAL"))
                verify(settings).setConfiguration(group, "orbStyle", ImmersiveUIConfig.OrbStyle.BLACK_CELLS);
            else verify(settings, never()).setConfiguration(eq(group), eq("orbStyle"), any(Object.class));
            verify(settings).unsetConfiguration(group, "orbValues");
        }
        ConfigManager fresh = mock(ConfigManager.class);
        ImmersiveUIPlugin.upgradeOrbStyle(fresh);
        verify(fresh, never()).unsetConfiguration(any(), any());
    }

    @Test
    public void sharedOrbVisibilityCarriesOverAndMixedChoicesShowTheGroup()
    {
        String group = ImmersiveUIConfig.GROUP;
        String[] keys = {"hp", "prayer", "runOrb", "spec"};
        for (String choice : new String[]{"NATIVE", "HIDDEN", "WITH_PANEL", "IN_COMBAT"})
        for (boolean mixed : new boolean[]{false, true})
        {
            ConfigManager settings = mock(ConfigManager.class);
            for (String key : keys) when(settings.getConfiguration(group, key)).thenReturn(choice);
            // A missing value was shown natively.
            if (mixed) when(settings.getConfiguration(group, "spec")).thenReturn(null);
            ImmersiveUIPlugin.upgradeOrbVisibility(settings);
            verify(settings, times(mixed || choice.equals("NATIVE") ? 0 : 1)).setConfiguration(group, "orbVisibility", choice);
            for (String key : keys)
                verify(settings, times(mixed && key.equals("spec") ? 0 : 1)).unsetConfiguration(group, key);
        }
        ConfigManager fresh = mock(ConfigManager.class);
        ImmersiveUIPlugin.upgradeOrbVisibility(fresh);
        verify(fresh, never()).unsetConfiguration(any(), any());
        verify(fresh, never()).setConfiguration(any(), any(), any(String.class));
    }

    private static java.util.Map<String, Object> upgradeChat(Object... saved)
    {
        java.util.Map<String, Object> stored = new HashMap<>();
        for (int i = 0; i < saved.length; i += 2) stored.put((String) saved[i], saved[i + 1]);
        ConfigManager settings = mock(ConfigManager.class);
        when(settings.getConfiguration(anyString(), anyString())).thenAnswer(i ->
            stored.containsKey(i.getArgument(1)) ? stored.get(i.getArgument(1)).toString() : null);
        when(settings.getConfiguration(anyString(), anyString(), eq((java.lang.reflect.Type) java.awt.Color.class)))
            .thenAnswer(i -> stored.get(i.getArgument(1)));
        doAnswer(i -> stored.put(i.getArgument(1), i.getArgument(2)))
            .when(settings).setConfiguration(anyString(), anyString(), any(Object.class));
        ChatSettings.upgrade(settings);
        assertEquals(true, stored.remove("chatPaletteImported"));
        assertEquals(true, stored.remove("chatTimingImported"));
        return stored;
    }

    @Test
    public void chatStaysLongerUnlessChosenOtherwise()
    {
        assertEquals(java.util.Map.of("duration", 20, "fadeTime", 5, "lines", 10),
            upgradeChat("duration", 7, "fadeTime", 3, "lines", 6));
        assertEquals(java.util.Map.of("duration", 12, "fadeTime", 2, "lines", 10),
            upgradeChat("duration", 12, "fadeTime", 2, "lines", 6));
        ConfigManager settings = mock(ConfigManager.class);
        when(settings.getConfiguration(ImmersiveUIConfig.GROUP, "chatTimingImported")).thenReturn("true");
        when(settings.getConfiguration(ImmersiveUIConfig.GROUP, "duration")).thenReturn("7");
        ChatSettings.upgrade(settings);
        verify(settings, never()).setConfiguration(eq(ImmersiveUIConfig.GROUP), eq("duration"), any(Integer.class));
    }

    @Test
    public void chatPaletteReplacesOldDefaultsAndKeepsCustomColours()
    {
        java.awt.Color old = new java.awt.Color(225, 229, 222), pink = java.awt.Color.PINK;
        ImmersiveUIConfig defaults = new ImmersiveUIConfig() {};
        assertTrue(upgradeChat().isEmpty());
        assertEquals(java.util.Map.of("feedColor", java.awt.Color.WHITE), upgradeChat("feedColor", old));
        java.util.Map<String, Object> single = upgradeChat("feedColor", pink);
        assertEquals(12, single.size());
        for (Object colour : single.values()) assertEquals(pink, colour);
        java.util.Map<String, Object> split = upgradeChat("feedColoursImported", true, "feedColor", old,
            "privateColor", new java.awt.Color(112, 214, 235), "clanColor", pink,
            "gameColor", new java.awt.Color(233, 212, 150), "requestColor", new java.awt.Color(226, 150, 240));
        assertEquals(defaults.privateColor(), split.get("privateColor"));
        assertEquals(defaults.gameColor(), split.get("gameColor"));
        assertEquals(defaults.requestColor(), split.get("requestColor"));
        for (String key : new String[]{"clanColor", "friendsColor", "guestColor", "groupColor"}) assertEquals(pink, split.get(key));
        assertFalse(split.containsKey("examineColor") || split.containsKey("notificationColor"));
    }
}
