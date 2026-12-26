# Immersive UI

**Less interface. More immersion.**

A minimalist, utilitarian RuneLite interface for PvM, how and when you want it. Keep your hitpoints, prayer, buffs and debuffs in view during a fight, and hide the rest until you need it. It's made to be used with hotkeys, and you can customise it to your liking.

Works in **Resizable Modern** and **Resizable Classic**.

[Features](#features) · [Getting started](#getting-started) · [Shortcuts](#shortcuts) · [Moving controls](#moving-controls) · [Compatibility](#layout-compatibility) · [Full settings guide](docs/guide.md) · [Build and run](#build-and-run)

> **Need a control back?** Press **Ctrl + Shift + R** to restore the native interface. Press it again to resume Immersive UI with your saved settings.

> **Before streaming**, turn off **Chat → Private chat** and **Show typing input**. Both start enabled, so private messages and unsent drafts can appear even with the chat box hidden. Hiding only the chat box also leaves the game's split private chat on screen. Turn that off in the game settings, or press **Ctrl + Shift + H** to hide it with the rest of the HUD.

## Features

<img src="docs/media/in-game.png" width="692" alt="Recoloured screenshot of a character with overhead bars, buffs and debuffs, next to a side panel with Black cells above it and bars on its left and right">

*Recoloured: overhead bars with buffs and debuffs beside the character, and Black cells above a side panel with two bars. **Preview** is on, so the effects are examples.*

Pictures marked *In game* are screenshots. Those marked *Recoloured* are screenshots with the orbs and bars changed to the current default colours. Those marked *Illustration* are screenshots with the bars, orbs or messages drawn on top by the plugin's own code. The bars, panels and cells need a resizable layout and are off until you turn them on.

### Hide, show and move the interface

<img src="docs/media/views.jpg" width="618" alt="Three recoloured screenshots: the minimap and side panel showing, the minimap hidden, and the side panel closed with the orbs hidden too">

*Recoloured: the minimap and side panel, then with the minimap hidden, then with the side panel closed. The orbs are on **With panel**, so they hide with it.*

- **Shortcuts** hide the minimap, the chat box or the whole HUD, or restore the native interface. See [Shortcuts](#shortcuts).
- **Separate visibility settings** for the minimap, compass, chat box, 13 tabs, XP drops, world map, store, Wiki and other buttons. Choose **Native**, **Hidden**, **With panel** or **In combat** for each. The four status orbs share one.
- **Combat controls** appear when a fight starts and stay for five game ticks after it ends. Change the delay under **General → Combat ends after**.
- **Side panel tabs** can hide as a group or when you are idle, stack on the left or right, or split into two groups that you can drag.
- **Map and compass frame** can keep the game's artwork, change to thin black rims or disappear.
- **Mouseover text** in the top left can hide the actions you list, such as `Walk here`, or all of them.

<img src="docs/media/minimap-rims.png" width="184" alt="In-game screenshot of the minimap and compass with thin black rims">

*In game, with **Map & compass frame** on **Minimal** and the buttons around the map hidden.*

### Status orbs

<img src="docs/media/orb-cells.png" width="574" alt="Stone strip and Black cells above the side panel and on its left, each showing hitpoints, prayer, run energy and special attack">

*Illustration: both styles above the side panel and on its left.*

- Keep the game's orbs, or replace them with **Stone strip** or **Black cells** under **Status orbs → Style**. The cells keep the game's own buttons and menus.
- A gold outline marks run, quick prayers or special attack while it is on.
- Attach the orbs to the minimap or the side panel, on the left, right, above or below, or move them freely.
- Set their order, fill brightness and the transparency of **Black cells**. **General → Side panel spacing (px)** sets the space between the side panel and the orbs, buffs and debuffs attached to it.

### Side panel bars

<img src="docs/media/side-panel-bars.png" width="324" alt="Recoloured screenshot of the prayer tab with hitpoints on the left, prayer on the right, run energy at the top, special attack at the bottom and Black cells above">

*Recoloured, with all four bars and Black cells above the panel.*

- Show hitpoints, prayer, run energy and special attack on any edge of the side panel. Turn on **Side panel bars → Show bars** to start with hitpoints on the left and prayer on the right.
- Show them always or only in combat, add numbers, or hide the bars that are full.

### Overhead bars

<img src="docs/media/overhead.png" width="412" alt="Four bars above a character, next to hitpoints bars over a monster, a large monster, a monster without a known maximum and another player">

*Illustration: all four of your own bars, and the hitpoints bars over everyone else.*

- Stack your own bars above your character with **Overhead bars → Show bars**. Hitpoints and prayer start on. Run energy and special attack are optional.
- The hitpoints bars over monsters and other players change to the same style. Turn off **Replace everyone's bars** to keep the native ones.
- Monsters can show hitpoints or a percentage. The hitpoints of larger monsters are usually an estimate.
- Set the width, height, gap and background transparency of your bars, and raise them or keep them at a fixed height.

### Orb & bar colours

<img src="docs/media/state-colours.png" width="471" alt="The usual colour of each bar, with its state colours beside it: poison, venom and disease for hitpoints, an active prayer, run on and stamina for run energy, and special attack switched on or missing">

*Illustration: the default colour of each stat on the left, and its **State colours** beside it.*

- Pick one colour and opacity for each stat. Its bars use it, and so does its orb in **Stone strip** or **Black cells**. **Native** orbs keep the game's colours.
- The defaults are muted versions of the game's orb colours. If your resource pack has its own orbs, a setting left on its default uses the pack's colour.
- **State colours** change the colour while a state lasts. They start on.

| Stat | Default | Changes to |
| --- | --- | --- |
| Hitpoints | Red | Green for poison, dark green for venom and yellow for disease |
| Prayer | Purple | Lighter while a prayer is active |
| Run energy | Dark yellow | Lighter while run is on, and orange with stamina |
| Special attack | Blue | Lighter while it is switched on, and darker while your weapon has none |

### Bar effects

<img src="docs/media/bar-effects.gif" width="513" alt="Animation of a low hitpoints bar glowing, another one breathing, and a line sweeping across a prayer bar">

*Illustration: the two effects on low hitpoints, and the prayer bar tick.*

- **Glow** or **Breathing** warns you when a value passes its threshold. Set one for each stat, above or below a percentage or a number of points. The side panel bars start with **Glow** below 10%, and the overhead bars start with no effect.
- **Overhead bars → Prayer bar tick** sweeps a line across your prayer bar once per game tick, to help you time prayer flicks. It never shows which prayer to use.

### Buffs and debuffs

<img src="docs/media/character-in-game.png" width="358" alt="Recoloured screenshot of a character with overhead bars, buffs on the left and debuffs on the right"> <img src="docs/media/side-panel-in-game.png" width="442" alt="Recoloured screenshot of the side panel with Black cells in a column on the left, and the buff and debuff panels on the right">

*Recoloured, with **Preview** on: beside your character, and on the right of the side panel.*

Two panels track your own effects, at the side panel or beside your character. Turn on **Show buffs** and **Show debuffs** under **Buffs & debuffs**.

| Panel | What it tracks |
| --- | --- |
| Buffs | Thrall, Vengeance, Death Charge, Mark of Darkness, Corruption cooldown, Ward of Arceuus, heart cooldown, and freeze and teleblock immunity |
| Debuffs | Freezes and binds, teleblock, Corruption, poison, venom, disease and burn |

Green numbers count down a buff, red ones a debuff and grey ones a cooldown. They turn yellow when an effect is about to end. White numbers on an icon show the damage to come, or the prayer drain for Corruption. **Preview** plays an example of every effect so you can place the panels.

- Attach each panel to the side panel or your character, on the left, right, above or below.
- Choose which effects to track under **Tracked effects**, and count in seconds or game ticks.
- Change the icon size, or add a see-through background.

### Fading chat

<img src="docs/media/chat.png" width="495" alt="Chat messages in different colours above a line being typed, with the two oldest messages fading out">

*Illustration: example messages in the default colours, with the oldest fading out.*

- With the chat box hidden, new messages stay for seven seconds and fade over three.
- Choose which channels show, and give each kind of message its own colour. Colours that the game puts inside a message are kept.
- What you type appears below the messages, in the colour of the channel it will go to.

## Getting started

Install **Immersive UI** from RuneLite's Plugin Hub if it is listed there, or [run the development build](#build-and-run). Then try this compact layout.

1. Choose a resizable layout in the game settings. In RuneLite, open the settings cog beside **Immersive UI**.
2. Under **Status orbs**, set **Attach to** to **Side panel** and **Side** to **Above**. Open your inventory to see the orbs above it.
3. Press **Ctrl + Shift + M** to hide the minimap and compass. The orbs stay visible.
4. Press **Ctrl + Shift + C** to hide chat. New messages stay for seven seconds and fade over three.

For keyboard camera control, pair the plugin with RuneLite’s optional [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and enable **Remap Camera**.

## Shortcuts

| Default | Action |
| --- | --- |
| **Ctrl + Shift + M** | Toggle the minimap. Choose whether the compass, orbs and minimap buttons follow it. |
| **Ctrl + Shift + C** | Toggle the chat box, or open it if you closed it with a chat tab. Game prompts take priority. |
| **Ctrl + Shift + H** | Hide or restore HUD controls. The side panel, tabs and attached bars keep their usual visibility. |
| **Ctrl + Shift + R** | Suspend or resume Immersive UI. |

Change or clear any binding under **General**. Logging out or hopping worlds clears temporary visibility changes.

## Moving controls

| Goal | How |
| --- | --- |
| Detach the orbs | Choose **Status orbs → Attach to → Free movement** and Alt-drag the group from its current position. **Minimap** keeps the group with the minimap. |
| Dock or reset the orbs | Drop them in a highlighted RuneLite snap zone to dock. Alt-right-click to reset. |
| Follow the inventory | Set **Attach to** to **Side panel**, then choose **Left**, **Right**, **Above** or **Below** under **Side**. Drag outside snap zones to adjust the offset. |
| Move tab groups | Choose **Side panel tabs → Side → Free movement**. Alt-drag each group separately. Alt-right-click a group to reset it. |

If you changed RuneLite’s overlay movement hotkey, use that modifier in place of Alt.

## Layouts to try

- **Hide idle tabs.** Enable **Side panel tabs → Hide when idle**. Set the delay with **Idle after (s)** below it.
- **Show controls only in combat.** Set the minimap, chat box, status orbs or any tab or button to **In combat**. It appears when you start fighting and stays for five game ticks afterwards. Change the delay under **General → Combat ends after**.
- **Frame the inventory.** Enable **Side panel bars → Show bars**. Keep hitpoints on the left and prayer on the right. Set run energy to **Top** and special attack to **Bottom**. For a slower glow, set [Glow length](docs/guide.md#bar-effects) to four game ticks.

## Layout compatibility

Everything works in **Resizable Modern**. **Resizable Classic** has a few differences. It can't use **With panel** visibility, its logout button is a normal tab, and its tabs return to their original rows whenever moving them could let clicks through the inventory. **Fixed Classic** restores the native interface and keeps your settings saved.

See [Compatibility](docs/guide.md#compatibility) for the full table.

## Guide and support

See the [settings guide](docs/guide.md) for individual visibility controls, [hiding tabs](docs/guide.md#side-panel-tabs), [bar placement](docs/guide.md#side-panel-bars) and [chat filters](docs/guide.md#display-and-input).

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

[Interface Layout](https://github.com/wukuna/interface-layout) inspired the orb placement and menu layouts. The chat feed follows the default colours of [Chat Fade](https://github.com/internetter/chat-fade). The pictures show Old School RuneScape artwork © Jagex. See [third-party notices](THIRD_PARTY_NOTICES.md) for details about the artwork, dependencies and Gradle wrapper.
