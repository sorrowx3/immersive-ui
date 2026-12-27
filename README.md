# Immersive UI

**Less interface. More immersion.**

**Immersive UI** is a minimalist, utilitarian interface for RuneLite, made to be used with hotkeys. Hide the parts of the game's interface you don't need, and keep your hitpoints and prayer where you're already looking.

<img src="docs/media/in-game.jpg" width="700" alt="A character with overhead bars, next to an open inventory with Black cells above it, bars on both sides and a frameless minimap in the corner">

[Getting started](#getting-started) · [Shortcuts](#shortcuts) · [Features](#features) · [Combinations](#combinations) · [Layout compatibility](#layout-compatibility) · [Settings guide](docs/guide.md) · [Build and run](#build-and-run)

## Getting started

1. Install **Immersive UI** from RuneLite's Plugin Hub if it is listed there, or [run the development build](#build-and-run).
2. Choose **Resizable Modern** or **Resizable Classic** in the game settings. **Fixed Classic** keeps the native interface.
3. Try the [shortcuts](#shortcuts) below, then open the cog beside **Immersive UI** in RuneLite. The new orb styles, bars and hidden controls are off until you choose them.

For keyboard camera control, pair the plugin with RuneLite’s optional [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and enable **Remap Camera**.

## Shortcuts

| Default | Action |
| --- | --- |
| **Ctrl + Shift + M** | Hide or show the minimap and compass. The orbs and minimap buttons can follow it too. |
| **Ctrl + Shift + C** | Hide or show the chat box and its tabs. New messages show in its place and fade out. |
| **Ctrl + Shift + R** | Return to the native interface, or resume with your saved settings. |

<img src="docs/media/shortcuts.gif" width="700" alt="Animation of the minimap hiding with Ctrl + Shift + M, the chat box hiding with Ctrl + Shift + C, then the side panel closing with the orbs above it. The overhead bars, the bar over a guard and a new message stay">

*The minimap, the chat box and then the side panel hide. The orbs are on **With panel**, so they close with the panel.*

Change or clear the shortcuts under **General**. Logging out or hopping worlds brings back your saved settings.

## Features

### Hide the interface

The minimap, compass, chat box, each button around the map, XP drops and each group of side panel tabs have their own setting. The four status orbs share one.

| Choice | When it shows |
| --- | --- |
| **Native** | Whenever the game shows it |
| **Hidden** | Never |
| **With panel** | While the side panel is open, in Resizable Modern |
| **In combat** | While you fight, and for 20 seconds after |

**Map & compass frame** keeps the game's artwork, changes to thin black rims or disappears.

<img src="docs/media/frames.jpg" width="636" alt="Three views of the minimap and compass: the original stone frame with buttons around it, thin black rims, and no frame">

***Native**, **Minimal** and **Hidden** frames. The buttons around the map are hidden in the last two.*

**Side panel tabs** hide in two groups, in Resizable Modern only. The game's own hotkeys still open the panels.

<img src="docs/media/tab-groups.jpg" width="656" alt="The bottom right of the screen in Resizable Modern: all 13 tabs in one row, then without Combat to spellbook, without Clan to music, and with no tabs">

*Each group of tabs hidden on its own, then both.*

**Mouseover text** in the top left can hide the actions you list, such as `Walk here`, or all of them.

### Status orbs

<img src="docs/media/orbs.jpg" width="820" alt="Native orbs beside the minimap, Black cells above the inventory, Stone strip above the inventory, and Stone strip in a column to the right of the Classic side panel">

***Native** orbs at the minimap, **Black cells** and **Stone strip** above the side panel in Resizable Modern, and **Stone strip** on the right in Resizable Classic.*

| Setting | Choices |
| --- | --- |
| **Style** | **Native** orbs, **Stone strip** with thin meters, or **Black cells** that fill with colour |
| **Attach to** | **Minimap**, **Side panel** or **Free movement** |
| **Side** | A column on the **Left** or **Right**, a row **Above** or **Below**, or **Two rows** |

Every style keeps the game's buttons and menus. **Stone strip** and **Black cells** outline run, quick prayers or special attack while it is on. You can also change the order, fill brightness and background transparency.

To move the orbs, choose **Free movement** and Alt-drag them. Drop them in a highlighted RuneLite zone to snap, or Alt-right-click to reset. If you changed RuneLite's overlay drag key, use that in place of Alt.

<img src="docs/media/transparency.png" width="462" alt="Stone strip and Black cells at 0, 20, 60 and 100% background transparency. The fills, icons and numbers stay the same">

***Background transparency** at 0, 20, 60 and 100%. It starts at 20%.*

### Side panel bars

Turn on **Side panel bars → Show bars** for hitpoints on the left and prayer on the right. The bars follow the panel edges in Resizable Modern and fill the side pillars in Resizable Classic.

<img src="docs/media/side-panel-bars.gif" width="640" alt="Animation of the hitpoints bar on the left of the side panel and the prayer bar on the right falling and refilling, at the panel edges in Resizable Modern and on the side pillars in Resizable Classic">

Run energy and special attack are optional, and each bar can go on any edge. Add numbers, hide the bars that are full, or show them only in combat.

<img src="docs/media/four-bars.jpg" width="579" alt="Hitpoints on the left, prayer on the right, run energy at the top and special attack at the bottom of the side panel, all with numbers, in Resizable Modern and Resizable Classic">

*All four bars with **Numbers** on.*

### Overhead bars

Turn on **Overhead bars → Show bars** for hitpoints and prayer above your character. Run energy and special attack are optional.

<img src="docs/media/overhead-bars.jpg" width="642" alt="Hitpoints and prayer bars above a character, over a fight with a guard who has a matching bar, and above an overhead prayer icon">

*Your own bars, the matching bar over a guard, and the bars above an overhead prayer.*

- **Your bars** show always, with the side panel or only in combat. Change their size, gap, height above your character and background transparency.
- **Everyone else's** hitpoints bars change to the same style. Turn off **Replace everyone's bars** to keep the native ones.
- **Monster numbers** show hitpoints or a percentage. The hitpoints of larger monsters are usually an estimate.
- **Prayer bar tick** sweeps a line across your prayer bar once per game tick, to help you time prayer flicks. It never shows which prayer to use.

### Colours and warnings

Each stat has one colour, shared by its orb and both sets of bars. **Native** orbs keep the game's colours. **State colours** change it while a state lasts, and start on.

<img src="docs/media/state-colours.png" width="471" alt="An orb and an overhead bar in the usual colour of each stat, with its state colours beside it: poison, venom and disease, an active prayer, run on and stamina, and special attack switched on or missing">

| Stat | Default | Changes to |
| --- | --- | --- |
| Hitpoints | Red | Green for poison, dark green for venom and yellow for disease |
| Prayer | Purple | Lighter while a prayer is active |
| Run energy | Dark yellow | Lighter while run is on, and orange with stamina |
| Special attack | Blue | Lighter while it is switched on, and darker while your weapon has none |

**Breathing** slowly tints a bar when its value passes a threshold you set. It starts on for the side panel bars, below 10%, and off for the overhead bars.

<img src="docs/media/bar-effects.gif" width="342" alt="Animation of low hitpoints breathing on an overhead bar and a side panel bar, and a line sweeping across a prayer bar">

***Breathing** on low hitpoints in both places, and the prayer bar tick.*

### Fading chat

While the chat box is hidden, new messages stay for 20 seconds and then fade. What you type appears below them, in the colour of the channel it will go to.

<img src="docs/media/chat.gif" width="640" alt="Animation of the chat box hiding, then chat messages in different colours arriving, a reply being typed below them, and the messages fading out one by one">

*Example messages in the default colours, sped up.*

Choose which channels show, the colour of each kind of message, and the timing, number of lines and position under **Chat** and **Chat colours**.

> **Before streaming**, turn off **Chat → Private chat** and **Show typing input**. Both start on, so private messages and unsent drafts can appear with the chat box hidden. The game's split private chat also stays on screen. Turn that off in the game settings.

## Combinations

The features share settings, so they work together. These are good places to start.

| Goal | Settings | Layout |
| --- | --- | --- |
| **Everything at the inventory** | Orbs: **Stone strip** or **Black cells**, **Attach to → Side panel**, **Side → Above**. Side panel bars on. | Both |
| **Clear screen until you open the panel** | The above, with orbs, minimap and chat box on **With panel**, and both groups of tabs on **Hidden**. Set the game's hotkeys first. | Modern |
| **Interface only in combat** | Minimap, chat box and orbs on **In combat**. Overhead and side panel bars on, with **Visibility → In combat**. They all use the delay under **General → Combat ends after**. | Both |
| **Eyes on your character** | Overhead bars on, with **Bar effects → Overhead bars → Breathing** and **Prayer bar tick**. Hide the minimap and chat box with their shortcuts. | Both |
| **Framed inventory** | Side panel bars on, with run energy at the **Top** and special attack at the **Bottom**. | Both |

## Layout compatibility

| Feature | Resizable Modern | Resizable Classic |
| --- | --- | --- |
| Status orbs, overhead bars and fading chat | Yes | Yes |
| Side panel bars | On the panel edges | On the side pillars, top and bottom |
| **In combat** visibility | Yes | Yes, except the tabs |
| **With panel** visibility | Yes | Overhead bars only |
| Hiding tabs | Yes | No |

**Fixed Classic** restores the native interface and keeps your settings saved.

<img src="docs/media/classic.jpg" width="640" alt="A fight in Resizable Classic, with overhead bars over the character and a guard, Stone strip above the side panel, and hitpoints and prayer bars on its pillars">

*Resizable Classic: overhead bars, **Stone strip** above the side panel, and side panel bars on the pillars. The prayer bar is empty because the character has no prayer points left.*

## Guide and support

The [settings guide](docs/guide.md) explains every setting in detail.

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
