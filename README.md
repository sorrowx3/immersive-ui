# Immersive UI

**Less interface. More immersion.**

**Immersive UI** is a minimalist, utilitarian interface for RuneLite, made to be used with hotkeys. Hide the parts of the game's interface you don't need, and keep your hitpoints, prayer and debuffs where you're already looking.

It works in **Resizable Modern** and **Resizable Classic**. **Fixed Classic** keeps the native interface.

<img src="docs/media/in-game.png" width="700" alt="Illustration of a character with overhead bars and four debuff icons beside them, next to a side panel with Black cells above it">

*Illustration: overhead bars with debuff icons beside them, and Black cells above a side panel with two bars. The character is frozen, teleblocked, venomed and burning, and venom turns hitpoints dark green.*

[Shortcuts](#shortcuts) · [Features](#features) · [Getting started](#getting-started) · [Moving controls](#moving-controls) · [Compatibility](#layout-compatibility) · [Settings guide](docs/guide.md) · [Build and run](#build-and-run)

## Shortcuts

| Default | Action |
| --- | --- |
| **Ctrl + Shift + M** | Toggle the minimap. Choose whether the compass, orbs and minimap buttons follow it. |
| **Ctrl + Shift + C** | Toggle the chat box and its tabs. If you closed it with a chat tab, click a tab to open it. Game prompts take priority. |
| **Ctrl + Shift + R** | Return to the native interface. Press it again to resume with your saved settings. |

Change or clear any binding under **General**. Logging out or hopping worlds clears temporary visibility changes.

> **Before streaming**, turn off **Chat → Private chat** and **Show typing input**. Both start enabled, so private messages and unsent drafts can appear even with the chat box hidden. Hiding the chat box also leaves the game's split private chat on screen. Turn that off in the game settings.

## Features

Pictures marked *In game* are screenshots. Those marked *Illustration* are put together from screenshots and game artwork, with the plugin's own code drawing the bars, orbs, icons and messages. The *Mock-up* only shows an arrangement. The bars, icons and cells need a resizable layout and are off until you turn them on.

### Hide, show and move the interface

<img src="docs/media/views.jpg" width="618" alt="Three illustrations of the same view: minimap, side panel and orbs showing, then the minimap hidden, then the side panel closed with the orbs and bars gone too">

*Illustration: everything showing, then the minimap hidden with its shortcut, then the side panel closed. The orbs are on **With panel**, so they hide with it.*

- **Separate visibility settings** for the minimap, compass, chat box, 13 tabs, XP drops, world map, store, Wiki and other buttons. Choose **Native**, **Hidden**, **With panel** or **In combat** for each. The four status orbs share one.
- **Combat controls** appear when you attack or take damage, and stay for 20 seconds after the fight ends. Change the delay under **General → Combat ends after**.
- **Side panel tabs** can hide as a group or when you are idle, stack on the left or right, or split into two groups that you can drag. This works in **Resizable Modern** only.
- **Map and compass frame** can keep the game's artwork, change to thin black rims or disappear.
- **Mouseover text** in the top left can hide the actions you list, such as `Walk here`, or all of them.

<img src="docs/media/frames.jpg" width="636" alt="Three in-game screenshots of the minimap and compass: the original stone frame with buttons around it, thin black rims, and no frame">

*In game: the three choices under **Map & compass frame**. The buttons around the map are hidden in the last two.*

<img src="docs/media/combat.gif" width="700" alt="Animation of overhead bars, status orbs and side panel bars appearing when a fight starts and hiding after a 20 second countdown">

*Illustration: overhead bars, orbs and side panel bars on **In combat**. The countdown is sped up.*

<img src="docs/media/tabs.jpg" width="642" alt="Side panel tabs in their original rows, in one column at the left edge, and split into two separate columns">

*Mock-up: the tabs in **Resizable Modern**, made from the game's tab artwork. **Free movement** lets you put each group where you like.*

### Status orbs

<img src="docs/media/orb-cells.png" width="574" alt="Stone strip and Black cells above the side panel and on its left, each showing hitpoints, prayer, run energy and special attack">

*Illustration: both styles above the side panel and on its left.*

- Keep the game's orbs, or replace them with **Stone strip** or **Black cells** under **Status orbs → Style**. The cells keep the game's own buttons and menus.
- **Black cells** are four separate dark boxes that fill with a deep shade of each colour. **Stone strip** is one framed strip with thin meters.
- An outline marks run, quick prayers or special attack while it is on.
- Attach the orbs to the minimap or the side panel, on the left, right, above or below, or move them freely.
- Set their order, fill brightness and background transparency. **General → Side panel spacing** sets the space between the side panel and the orbs and debuff icons around it.

### Side panel bars

<img src="docs/media/side-panel-bars.png" width="228" alt="Prayer tab with hitpoints on the left, prayer on the right, run energy at the top, special attack at the bottom and Black cells above">

*Illustration: all four bars with **Numbers** on, and Black cells above the panel.*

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

<img src="docs/media/state-colours.png" width="471" alt="An orb and an overhead bar in the usual colour of each stat, with its state colours beside it: poison, venom and disease, an active prayer, run on and stamina, and special attack switched on or missing">

*Illustration: the default colour of each stat on the left, and its **State colours** beside it, on Black cells and overhead bars.*

- Pick one colour and opacity for each stat. Its bars use it, and so does its orb in **Stone strip**. **Black cells** fill with a deeper shade of it. **Native** orbs keep the game's colours.
- The defaults are muted versions of the game's orb colours. If your resource pack has its own orbs, a setting left on its default uses the pack's colour.
- **State colours** change the colour while a state lasts. They start on.

| Stat | Default | Changes to |
| --- | --- | --- |
| Hitpoints | Red | Green for poison, dark green for venom and yellow for disease |
| Prayer | Purple | Lighter while a prayer is active |
| Run energy | Dark yellow | Lighter while run is on, and orange with stamina |
| Special attack | Blue | Lighter while it is switched on, and darker while your weapon has none |

### Bar effects

<img src="docs/media/bar-effects.gif" width="342" alt="Animation of low hitpoints breathing on an overhead bar and a side panel bar, and a line sweeping across a prayer bar">

*Illustration: **Breathing** on low hitpoints in both places, and the prayer bar tick.*

- **Breathing** warns you when a value passes its threshold. Set one for each stat, above or below a percentage or a number of points. The side panel bars start with it below 10%, and the overhead bars start with no effect.
- **Overhead bars → Prayer bar tick** sweeps a line across your prayer bar once per game tick, to help you time prayer flicks. It never shows which prayer to use.

### Debuff icons

<img src="docs/media/debuff-icons.gif" width="464" alt="Animation of teleblock, venom, freeze and burn icons appearing, counting down and leaving, attached to the overhead bars on the left and to the side panel on the right">

*Illustration: a teleblock, venom, a freeze and a burn, with the icons attached to the overhead bars or to the side panel. Venom also turns hitpoints dark green.*

An icon shows for each debuff on you: freezes and binds, teleblock, Corruption, burn, poison, venom and disease. They start off. Turn them on with **Debuff icons → Show icons**.

- **Attach to** puts the icons at the side panel or at your overhead bars, and **Side** puts them above, below, to the left or to the right of it.
- **Visibility** shows them always, only with the side panel open, or only in combat.
- Each icon is as tall as one overhead bar. At the overhead bars they are a row centred on the bars.
- The most important debuffs come first: freezes and teleblock, then burn, Corruption, venom, poison and disease.
- **Timers** counts in seconds or game ticks at the side panel, or shows only the icons. The overhead bars show only the icons. A time turns yellow for its last five seconds.
- The icons come from the game and follow your resource pack.
- **Preview** plays a loop of example debuffs with the settings you chose, and the state colours that go with them.

### Fading chat

<img src="docs/media/chat.gif" width="330" alt="Animation of chat messages in different colours arriving, a reply being typed below them, and the messages fading out one by one">

*Illustration: example messages in the default colours, sped up.*

- With the chat box hidden, new messages stay for 20 seconds and fade over five.
- Choose which channels show, and give each kind of message its own colour. Colours that the game puts inside a message are kept.
- What you type appears below the messages, in the colour of the channel it will go to.

## Getting started

Install **Immersive UI** from RuneLite's Plugin Hub if it is listed there, or [run the development build](#build-and-run). Then try this compact layout.

1. Choose a resizable layout in the game settings. In RuneLite, open the settings cog beside **Immersive UI**.
2. Under **Status orbs**, set **Attach to** to **Side panel** and **Side** to **Above**. Open your inventory to see the orbs above it.
3. Press **Ctrl + Shift + M** to hide the minimap and compass. The orbs stay visible.
4. Press **Ctrl + Shift + C** to hide the chat box. New messages now appear over the game and fade out.

For keyboard camera control, pair the plugin with RuneLite’s optional [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and enable **Remap Camera**.

## Moving controls

| Goal | How |
| --- | --- |
| Detach the orbs | Choose **Status orbs → Attach to → Free movement** and Alt-drag the group from its current position. **Minimap** keeps the group with the minimap. |
| Dock or reset the orbs | Drop them in a highlighted RuneLite snap zone to dock. Alt-right-click to reset. |
| Follow the inventory | Set **Attach to** to **Side panel**, then choose **Left**, **Right**, **Above** or **Below** under **Side**. Drag outside snap zones to adjust the offset. |
| Move tab groups | In Resizable Modern, choose **Side panel tabs → Side → Free movement**. Alt-drag each group separately. Alt-right-click a group to reset it. |

If you changed RuneLite’s overlay movement hotkey, use that modifier in place of Alt.

## Layouts to try

- **Hide idle tabs.** In Resizable Modern, enable **Side panel tabs → Hide when idle**. Set the delay with **Idle after** below it.
- **Show controls only in combat.** Set the minimap, chat box, status orbs, any button or, in Resizable Modern, any tab to **In combat**. They stay for 20 seconds after the fight ends.
- **Frame the inventory.** Enable **Side panel bars → Show bars**. Keep hitpoints on the left and prayer on the right. Set run energy to **Top** and special attack to **Bottom**. For slower breathing, raise [Breath length](docs/guide.md#bar-effects).

## Layout compatibility

Everything works in **Resizable Modern**. **Resizable Classic** has a few differences. It can't use **With panel** visibility, and it always keeps the game's own tabs. The settings under **Side panel tabs** have no effect there. **Fixed Classic** restores the native interface and keeps your settings saved.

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

The pictures show Old School RuneScape artwork © Jagex. See [third-party notices](THIRD_PARTY_NOTICES.md) for details about the artwork, dependencies and Gradle wrapper.
