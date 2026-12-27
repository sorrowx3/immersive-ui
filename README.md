# Immersive UI

**Less interface. More immersion.**

**Immersive UI** is a minimalist, utilitarian interface for RuneLite, made to be used with hotkeys. Hide the parts of the game's interface you don't need, and keep your hitpoints and prayer where you're already looking.

It works in **Resizable Modern** and **Resizable Classic**. **Fixed Classic** keeps the native interface.

<img src="docs/media/in-game.jpg" width="700" alt="A character with overhead bars, next to an open inventory with Black cells above it, bars on both sides and a frameless minimap in the corner">

[Shortcuts](#shortcuts) · [Features](#features) · [Getting started](#getting-started) · [Moving controls](#moving-controls) · [Compatibility](#layout-compatibility) · [Settings guide](docs/guide.md) · [Build and run](#build-and-run)

## Shortcuts

| Default | Action |
| --- | --- |
| **Ctrl + Shift + M** | Toggle the minimap. Choose whether the compass, orbs and minimap buttons follow it. |
| **Ctrl + Shift + C** | Toggle the chat box and its tabs. If you closed it with a chat tab, click a tab to open it. Game prompts take priority. |
| **Ctrl + Shift + R** | Return to the native interface. Press it again to resume with your saved settings. |

<img src="docs/media/shortcuts.gif" width="700" alt="Animation of the minimap hiding with Ctrl + Shift + M, the chat box hiding with Ctrl + Shift + C, then the side panel closing with the orbs above it. The overhead bars, the bar over a guard and a new message stay">

*The orbs are on **With panel**, so they hide when you close the side panel. New messages show in place of the chat box and fade out.*

Change or clear any binding under **General**. Logging out or hopping worlds clears temporary visibility changes.

> **Before streaming**, turn off **Chat → Private chat** and **Show typing input**. Both start enabled, so private messages and unsent drafts can appear even with the chat box hidden. Hiding the chat box also leaves the game's split private chat on screen. Turn that off in the game settings.

## Features

The bars and cells need a resizable layout and are off until you turn them on.

### Hide, show and move the interface

- **Separate visibility settings** for the minimap, compass, chat box, each group of tabs, XP drops, world map, store, Wiki and other buttons. Choose **Native**, **Hidden**, **With panel** or **In combat** for each. The four status orbs share one.
- **Combat controls** appear when you attack or take damage, and stay for 20 seconds after the fight ends. Change the delay under **General → Combat ends after**.
- **Side panel tabs** hide in two groups, **Combat to spellbook** and **Clan to music**. This works in **Resizable Modern** only.
- **Map and compass frame** can keep the game's artwork, change to thin black rims or disappear.
- **Mouseover text** in the top left can hide the actions you list, such as `Walk here`, or all of them.

<img src="docs/media/frames.jpg" width="636" alt="Three views of the minimap and compass: the original stone frame with buttons around it, thin black rims, and no frame">

*The three choices under **Map & compass frame**. The buttons around the map are hidden in the last two.*

<img src="docs/media/tab-groups.jpg" width="656" alt="The bottom right of the screen in Resizable Modern: all 13 tabs in one row, then without Combat to spellbook, without Clan to music, and with no tabs">

*Resizable Modern: each group of tabs hidden on its own, then both.*

<img src="docs/media/combat.gif" width="654" alt="Animation of overhead bars appearing over a character and a guard when a fight starts, dropping as both take damage, then hiding after a 20 second countdown">

*Your overhead bars on **In combat**. The countdown is sped up.*

### Status orbs

<img src="docs/media/orbs.jpg" width="820" alt="Native orbs beside the minimap, Black cells above the inventory, Stone strip above the inventory, and Stone strip in a column to the right of the Classic side panel">

***Native** orbs at the minimap, **Black cells** and **Stone strip** above the side panel in Resizable Modern, and **Stone strip** on the right in Resizable Classic.*

- Keep the game's orbs, or replace them with **Stone strip** or **Black cells** under **Status orbs → Style**. The cells keep the game's own buttons and menus.
- **Black cells** are four separate dark boxes that fill with a deep shade of each colour. **Stone strip** is one framed strip with thin meters.
- An outline marks run, quick prayers or special attack while it is on.
- Attach the orbs to the minimap or the side panel, on the left, right, above or below, or move them freely.
- Set their order, fill brightness and background transparency. **General → Side panel spacing** sets the space between the side panel and the orbs beside it.

<img src="docs/media/transparency.png" width="462" alt="Stone strip and Black cells at 0, 20, 60 and 100% background transparency. The fills, icons and numbers stay the same">

***Background transparency** at 0, 20, 60 and 100%. It starts at 20%.*

### Side panel bars

<img src="docs/media/side-panel-bars.gif" width="640" alt="Animation of the hitpoints bar on the left of the side panel and the prayer bar on the right falling and refilling, at the panel edges in Resizable Modern and on the side pillars in Resizable Classic">

*Hitpoints on the left and prayer on the right. The bars follow the panel edges in Resizable Modern and fill the side pillars in Resizable Classic.*

- Show hitpoints, prayer, run energy and special attack on any edge of the side panel. Turn on **Side panel bars → Show bars** to start with hitpoints on the left and prayer on the right.
- Show them always or only in combat, add numbers, or hide the bars that are full.

<img src="docs/media/four-bars.jpg" width="579" alt="Hitpoints on the left, prayer on the right, run energy at the top and special attack at the bottom of the side panel, all with numbers, in Resizable Modern and Resizable Classic">

*All four side panel bars with **Numbers** on, in Resizable Modern and Resizable Classic.*

### Overhead bars

<img src="docs/media/overhead-bars.jpg" width="642" alt="Hitpoints and prayer bars above a character, over a fight with a guard who has a matching bar, and above an overhead prayer icon">

*Your own bars, the matching bar over a guard, and the bars above an overhead prayer.*

- Stack your own bars above your character with **Overhead bars → Show bars**. Hitpoints and prayer start on. Run energy and special attack are optional.
- The hitpoints bars over monsters and other players change to the same style. Turn off **Replace everyone's bars** to keep the native ones.
- Monsters can show hitpoints or a percentage. The hitpoints of larger monsters are usually an estimate. **Opponent numbers** adds a percentage over the player you target.
- Show your bars always, only while the side panel is open, or only in combat.
- Set the width, height, gap and background transparency of your bars, and raise them or keep them at a fixed height.

### Orb & bar colours

<img src="docs/media/state-colours.png" width="471" alt="An orb and an overhead bar in the usual colour of each stat, with its state colours beside it: poison, venom and disease, an active prayer, run on and stamina, and special attack switched on or missing">

*The default colour of each stat on the left, and its **State colours** beside it, on Black cells and overhead bars.*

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

***Breathing** on low hitpoints in both places, and the prayer bar tick.*

- **Breathing** warns you when a value passes its threshold. Set one for each stat, above or below a percentage or a number of points. The side panel bars start with it below 10%, and the overhead bars start with no effect.
- **Overhead bars → Prayer bar tick** sweeps a line across your prayer bar once per game tick, to help you time prayer flicks. It never shows which prayer to use.

### Fading chat

<img src="docs/media/chat.gif" width="640" alt="Animation of the chat box hiding, then chat messages in different colours arriving, a reply being typed below them, and the messages fading out one by one">

*The chat box hides, then example messages arrive in the default colours, sped up.*

- With the chat box hidden, new messages stay for 20 seconds and fade over five. Change both times, the number of lines, their width and their position under **Chat**.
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

If you changed RuneLite’s overlay movement hotkey, use that modifier in place of Alt.

## Layouts to try

- **Show controls only in combat.** Set the minimap, chat box, status orbs, any button or, in Resizable Modern, either group of tabs to **In combat**. They stay for 20 seconds after the fight ends.
- **Frame the inventory.** Enable **Side panel bars → Show bars**. Keep hitpoints on the left and prayer on the right. Set run energy to **Top** and special attack to **Bottom**. For slower breathing, raise [Breath length](docs/guide.md#bar-effects).

## Layout compatibility

Everything works in **Resizable Modern**. **Resizable Classic** has a few differences. It can't use **With panel** visibility, and it always keeps the game's own tabs. The settings under **Side panel tabs** have no effect there. **Fixed Classic** restores the native interface and keeps your settings saved.

<img src="docs/media/classic.jpg" width="640" alt="A fight in Resizable Classic, with overhead bars over the character and a guard, Stone strip above the side panel, and hitpoints and prayer bars on its pillars">

*Resizable Classic: overhead bars, **Stone strip** above the side panel, and side panel bars on the pillars. The prayer bar is empty because the character has no prayer points left.*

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

Some pictures in this README and the settings guide are illustrated or animated. They show Old School RuneScape artwork © Jagex. See [third-party notices](THIRD_PARTY_NOTICES.md) for details about the artwork, dependencies and Gradle wrapper.
