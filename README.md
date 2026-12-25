# Immersive UI

**Less interface. More immersion.**

A RuneLite plugin that hides, moves and dims the game interface, so you see each part only when you need it. Made for **Resizable Modern** and **Resizable Classic**.

![Varrock shown with HUD dimming, Dark terrain and OLED terrain, from left to right](docs/media/minimap-styles.png)

[Getting started](#getting-started) · [Shortcuts](#shortcuts) · [Moving controls](#moving-controls) · [Compatibility](#layout-compatibility) · [Full settings guide](docs/guide.md) · [Build and run](#build-and-run)

> **Need a control back?** Press **Ctrl + Shift + R** to restore the native interface. Press it again to resume Immersive UI with your saved settings.

> **Before streaming**, turn off **Chat → Private chat** and **Show typing input**. Both start enabled, so private messages and unsent drafts can appear even with the chat box hidden. Hiding only the chat box also leaves the game's split private chat on screen. Turn that off in the game settings, or press **Ctrl + Shift + H** to hide it with the rest of the HUD.

## What you can do

- **Reduce idle brightness.** Fade the HUD or the whole game view when you step away, keep the inventory bright and filter mouseover labels such as `Walk here`.
- **Show controls only in combat.** Bring back the orbs, minimap, chat box, tabs or buttons when a fight starts.
- **Simplify the map.** Darken the terrain, hide individual buttons and give the map and compass thin black rims.
- **Move orbs and tabs.** Dock the orbs or stack tabs vertically.
- **Track resources.** Place four status bars around the inventory and give each its own glow threshold.
- **Fade chat.** Choose the channels, give each its own colour, keep the colours the game uses inside messages and set how long they stay.

## Getting started

[Run the development build locally](#build-and-run), then try this compact layout.

1. Choose a resizable layout in the game settings. In RuneLite, open the settings cog beside **Immersive UI**.
2. Under **Status orbs**, set **Arrangement** to **Row** and **Anchor** to **Side panel**. Open your inventory to see the orbs above it.
3. Press **Ctrl + Shift + M** to hide the minimap and compass. The orbs stay visible.
4. Press **Ctrl + Shift + C** to hide chat. New messages stay for seven seconds and fade over three.

By default, **OLED protection** leaves brightness unchanged during play and fades the HUD to 55% dimmer after five minutes of inactivity. Dimming cannot guarantee protection against burn-in.

For keyboard camera control, pair the plugin with RuneLite’s optional [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and enable **Remap Camera**.

## Shortcuts

| Default | Action |
| --- | --- |
| **Ctrl + Shift + M** | Toggle the minimap. Choose whether the compass, orbs and minimap buttons follow it. |
| **Ctrl + Shift + C** | Toggle the chat box. Game prompts take priority. |
| **Ctrl + Shift + H** | Hide or restore HUD controls. The side panel, tabs and attached bars keep their usual visibility. |
| **Ctrl + Shift + R** | Suspend or resume Immersive UI. |

Change or clear any binding under **Shortcuts**. Logging out or hopping worlds clears temporary visibility changes.

## Moving controls

| Goal | How |
| --- | --- |
| Detach the orbs | Choose **Status orbs → Anchor → Free Movement** and Alt-drag the group from its current position. **Native** keeps the group with the minimap. |
| Dock or reset the orbs | Drop them in a highlighted RuneLite snap zone to dock. Alt-right-click to reset. |
| Follow the inventory | Choose **Side Panel** as the anchor with any arrangement. Drag outside snap zones to adjust the offset. |
| Move tab groups | Choose **Menu tabs → Arrangement → Free movement**. Alt-drag each group separately. Alt-right-click a group to reset it. |

If you changed RuneLite’s overlay movement hotkey, use that modifier in place of Alt.

## Orbs and minimap

**Status orbs → Orb style** defaults to **Native**. Choose **Minimal** to give Hitpoints, Prayer, Run Energy and Special Attack black backgrounds with coloured fills that drain as you use each resource. The icons stay visible and follow your resource pack. **OLED protection → Orb fill brightness (%)** starts at 100% and affects only the coloured fills.

![Orb value modes with numbers on every orb, only on the hovered prayer orb, or on none](docs/media/orb-values.png)

*The three **Show values** options, illustrated. **Always** is the default.*

**Minimap & buttons → Minimap style** starts on **Native**. Choose **Dark** to keep terrain detail or **OLED** for black ground and muted paths. Adjust terrain brightness and saturation independently of the icons. **HD Minimap** takes priority when enabled.

In the [comparison above](docs/media/minimap-styles.png), **Dimmed** shows the native map with HUD dimming applied to both terrain and markers. **Dark** and **OLED** change only the terrain, keeping markers bright. OLED identifies paths by colour, so some details can disappear.

See [Minimap terrain](docs/guide.md#minimap-terrain) for every setting.

## Layouts to try

- **Hide idle tabs.** Enable **Menu tabs → Hide when idle**. It uses **OLED protection → Idle after (s)** even with dimming off.
- **Show controls only in combat.** Set the minimap, chat box or any orb, tab or button to **In combat**. It appears when you start fighting and stays for five game ticks afterwards. Change the delay under **OLED protection → Combat ends after**.
- **Frame the inventory.** Enable **Status bars → Show status bars**. Keep hitpoints on the left and prayer on the right. Set run energy to **Top** and special attack to **Bottom**. For a slower glow, set [Breathing cycle](docs/guide.md#bar-glow) to four game ticks.

## Layout compatibility

Everything works in **Resizable Modern**. **Resizable Classic** has a few differences. It can't use **With panel** visibility, its logout button is a normal tab, and its tabs return to their original rows whenever moving them could let clicks through the inventory. **Fixed Classic** restores the native interface and keeps your settings saved.

See [Compatibility](docs/guide.md#compatibility) for the full table.

## Guide and support

See the [settings guide](docs/guide.md) for individual visibility controls, [menu presets](docs/guide.md#menu-tabs), [bar placement](docs/guide.md#status-bars) and [chat filters](docs/guide.md#display-and-input).

If another plugin moves the same control, try disabling that feature in one plugin. When reporting an issue, include your RuneLite version, game layout, Stretched Mode setting and steps to reproduce it. Crop account details and private messages from screenshots.

## Build and run

Run these commands from the repository root with **JDK 17** and the included Gradle wrapper. The first build downloads dependencies. The local build targets RuneLite **1.13.10** and compiles the plugin for Java 11.

| Platform | Build and test | Start the developer client |
| --- | --- | --- |
| Windows PowerShell | `.\gradlew.bat build` | `.\gradlew.bat --no-daemon run` |
| macOS or Linux | `sh ./gradlew build` | `sh ./gradlew --no-daemon run` |

Keep the terminal open while the developer client is running. For Jagex accounts, see [RuneLite’s login guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

## Licence and credits

Copyright © 2026 [@sorrowx3](https://github.com/sorrowx3). Released under the [BSD 2-Clause licence](LICENSE).

[Interface Layout](https://github.com/wukuna/interface-layout) inspired the orb placement and menu layouts. The chat feed follows the default colours of [Chat Fade](https://github.com/internetter/chat-fade). The illustrations use Old School RuneScape artwork © Jagex. See [third-party notices](THIRD_PARTY_NOTICES.md) for details about the artwork, dependencies and Gradle wrapper.
