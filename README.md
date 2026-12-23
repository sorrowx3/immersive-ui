# Immersive UI

**Less interface. More immersion.**

**Immersive UI** is a highly customisable RuneLite plugin designed to minimise interface clutter and keep your focus on the game.

Take control of what you see, when you see it and where it appears. Hide unnecessary interface elements, detach and reposition status orbs, rearrange menu tabs and replace the traditional chat box with fading messages. Choose between Dark and OLED minimap styles, customise your status bars and automatically adjust interface visibility during combat or inactivity.

Built with minimalism and OLED protection in mind, Immersive UI brings interface customisation, dynamic visibility and display-conscious design together in one cohesive plugin.

> **Recommended setup**
>
> Immersive UI is designed for **Resizable Modern** and **Resizable Classic**. For keyboard camera control, pair it with RuneLite’s optional [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and enable **Remap Camera**. Use **WASD** or choose your own keys.

[Getting started](#getting-started) · [Shortcuts](#shortcuts) · [Moving controls](#moving-controls) · [Compatibility](#layout-compatibility) · [Full settings guide](docs/guide.md)

## What you can do

- **Reduce idle brightness.** Dim the HUD or the whole game view, keep the inventory bright and filter mouseover labels such as `Walk here`.
- **Simplify the map.** Darken the terrain, hide individual buttons and give the map and compass thin black rims.
- **Move orbs and tabs.** Dock the orbs, stack tabs vertically or show selected tabs only during combat.
- **Track resources.** Place four status bars around the inventory and give each its own glow threshold.
- **Fade chat.** Choose the channels, message timing and whether your draft appears as you type.

## Getting started

[Run the development build locally](#build-and-run), then try this compact layout.

1. Choose a resizable layout in the game settings. In RuneLite, open the settings cog beside **Immersive UI**.
2. Under **Status orbs**, set **Arrangement** to **Row** and **Anchor** to **Side panel**. Open your inventory to see the orbs above it.
3. Press **Ctrl + Shift + M** to hide the minimap and compass. The orbs stay visible.
4. Press **Ctrl + Shift + C** to hide chat. New messages stay for seven seconds and fade over three.

> **Need a control back?** Press **Ctrl + Shift + R** to restore the native interface. Press it again to resume Immersive UI with your saved settings.

By default, **OLED protection** leaves brightness unchanged during play and dims the HUD by 55% after five minutes of inactivity. Dimming cannot guarantee protection against burn-in.

## Shortcuts

| Default | Action |
| --- | --- |
| **Ctrl + Shift + M** | Toggle the minimap. Choose whether the compass, orbs and minimap buttons follow it. |
| **Ctrl + Shift + C** | Toggle the chat box. Game prompts take priority. |
| **Ctrl + Shift + H** | Hide or restore HUD controls. The side panel, tabs and attached bars keep their usual visibility. |
| **Ctrl + Shift + R** | Suspend or resume Immersive UI. |

Change or clear any binding under **Shortcuts**. Logging out clears temporary visibility changes.

> **Before streaming**, check **Chat → Private chat** and **Show typing input**. Both start enabled. Private messages and unsent drafts can appear even with the chat box hidden.

## Moving controls

| Goal | How |
| --- | --- |
| Detach the orbs | Choose **Status orbs → Anchor → Free Movement** and Alt-drag the group from its current position. **Native** keeps the group with the minimap. |
| Dock or reset the orbs | Drop them in a highlighted RuneLite snap zone to dock. Alt-right-click to reset. |
| Follow the inventory | Choose **Side Panel** as the anchor with any arrangement. Drag outside snap zones to adjust the offset. |
| Move tab groups | Choose **Menu tabs → Arrangement → Free movement**. Alt-drag each group separately. Alt-right-click a group to reset it. |

If you changed RuneLite’s overlay movement hotkey, use that modifier in place of Alt.

## Orbs and minimap

**Status orbs → Orb style** defaults to **Native**. Choose **Minimal** to give Hitpoints, Prayer, Run Energy and Special Attack black backgrounds with coloured fills that drain as you use each resource. The original icons stay visible. **OLED protection → Orb fill brightness (%)** starts at 100% and affects only the coloured fills.

![Orb value modes with numbers on every orb, only on the hovered prayer orb, or on none](docs/media/orb-values.png)

*The three **Show values** options, illustrated. **Always** is the default.*

**Minimap & buttons → Minimap style** starts on **Native**. Choose **Dark** to keep terrain detail or **OLED** for black ground and muted paths. Adjust terrain brightness and saturation independently of the icons. **HD Minimap** takes priority when enabled.

### Minimap comparison

![Varrock shown with HUD dimming, Dark terrain and OLED terrain, from left to right](docs/media/minimap-styles.png)

**Dimmed** shows the native map with HUD dimming applied to both terrain and markers. **Dark** and **OLED** change only the terrain, keeping markers bright. OLED identifies paths by colour, so some details can disappear.

[Open the full-size comparison](docs/media/minimap-styles.png) · [Minimap settings](docs/guide.md#minimap-terrain)

## Layouts to try

- **Hide idle tabs.** Enable **Menu tabs → Hide when idle**. It uses **OLED protection → Idle after (s)** even with dimming off.
- **Show tabs only in combat.** Choose **Menu tabs → Preset → Hide all tabs** and enable **Show in combat**. Individually hidden tabs stay hidden.
- **Frame the inventory.** Enable **Status bars → Show status bars**. Keep hitpoints on the left and prayer on the right. Set run energy to **Top** and special attack to **Bottom**. For a slower glow, set [Breathing cycle](docs/guide.md#bar-glow) to four game ticks.

## Layout compatibility

| Feature | Resizable Modern | Resizable Classic |
| --- | --- | --- |
| Dimming, chat, minimap styles, orbs and shortcuts | Supported | Supported |
| Vertical and movable tabs | Supported | Available when the inventory blocks clicks independently |
| Status bars | Follow the panel edges | Vertical bars fit the side fillers between tab rows |
| **With panel** visibility | Follows the open panel | No effect |
| Logout control | **Minimap & buttons → Logout X (Modern)** | Part of the **Clan to music** tab group |

**Fixed Classic** restores the native interface and releases the shortcuts. Your settings stay saved.

Classic keeps the original tab rows if moving them could let clicks through the inventory. In either layout, the orbs stay on the map if detaching them would block clicks in the gap. Your saved placement resumes automatically.

## Build and run

Run these commands from the repository root with **JDK 17** and the included Gradle wrapper. The first build downloads dependencies. The local build targets RuneLite **1.13.10** and compiles the plugin for Java 11.

| Platform | Build and test | Start the developer client |
| --- | --- | --- |
| Windows PowerShell | `.\gradlew.bat build` | `.\gradlew.bat --no-daemon run` |
| macOS or Linux | `sh ./gradlew build` | `sh ./gradlew --no-daemon run` |

Keep the terminal open while the developer client is running. For Jagex accounts, see [RuneLite’s login guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

## Guide and support

See the [settings guide](docs/guide.md) for individual visibility controls, [menu presets](docs/guide.md#menu-tabs), [bar placement](docs/guide.md#status-bars) and [chat filters](docs/guide.md#display-and-input).

If another plugin moves the same control, try disabling that feature in one plugin. When reporting an issue, include your RuneLite version, game layout, Stretched Mode setting and steps to reproduce it. Crop account details and private messages from screenshots.

## Licence and credits

Copyright © 2026 [@sorrowx3](https://github.com/sorrowx3). Released under the [BSD 2-Clause licence](LICENSE).

[Interface Layout](https://github.com/wukuna/interface-layout) inspired the orb placement and menu layouts. The illustrations use Old School RuneScape artwork © Jagex. See [third-party notices](THIRD_PARTY_NOTICES.md) for details about the artwork, dependencies and Gradle wrapper.
