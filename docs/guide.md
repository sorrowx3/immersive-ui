# Immersive UI settings guide

[Back to Immersive UI](../README.md) · [Shortcuts](#shortcuts) · [Side panel tabs](#side-panel-tabs) · [Side panel bars](#side-panel-bars) · [Overhead bars](#overhead-bars) · [Orb & bar colours](#orb--bar-colours) · [Bar effects](#bar-effects) · [Display and input](#display-and-input) · [Compatibility](#compatibility) · [Testing](#testing)

Open the cog beside **Immersive UI** in RuneLite. Settings apply to your current RuneLite profile.

Immersive UI works in **Resizable Modern** and **Resizable Classic**. Switching to Fixed Classic restores the native interface, clears temporary toggles and releases all three shortcuts. Your profile settings stay saved.

For keyboard camera control, enable RuneLite’s [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and turn on **Remap Camera** in its settings. It uses **WASD** by default. With Key Remapping enabled, press **Enter** before typing in chat.

## Shortcuts

| Action | Default |
| --- | --- |
| Toggle the minimap | Ctrl + Shift + M |
| Toggle the native chat box | Ctrl + Shift + C |
| Suspend Immersive UI and restore native controls, or resume | Ctrl + Shift + R |

Open **General** to change a binding or clear it to disable the shortcut. **Minimap shortcut hides compass** starts on and **Minimap shortcut hides buttons** starts off. To hide the orbs with the map too, turn on **Minimap shortcut hides orbs**. Each switch works independently. The buttons switch covers XP, world map, store, activity adviser, Wiki and the Modern logout X. Showing the map restores individual visibility settings and the orbs' saved position.

**Ctrl + Shift + M** temporarily overrides the normal minimap setting, so it can also reveal a map hidden by **Hidden** or **With panel**. The native frame hides with the map in resizable layouts. In Minimal mode, each rim follows its own control. Fixed Classic keeps its native frame. Changing the minimap binding or normal visibility clears the override.

If you hide a control you need, press **Ctrl + Shift + R**. The chat toggle overrides your configured visibility until you press it again or change **Chat → Chat box**. If you closed the chat box by clicking its tab, the shortcut only hides and shows the tabs. Click one to open chat again. Your minimap and chat choices also hold when a fight starts or ends. Logging out, hopping worlds or losing connection resets these temporary switches. Other RuneLite overlays have their own visibility settings.

## Finding settings

RuneLite keeps saved choices across upgrades. New profiles and reset settings use the defaults below.

| Section | What to change |
| --- | --- |
| General | Combat delay, side panel spacing, mouseover text, three shortcuts, and what hides with the minimap |
| Minimap & indicators | Map visibility and frame, the compass and buttons, then XP drops, multicombat icon and grave indicator |
| Status orbs | Style, visibility, order, position, gap, fill brightness and background transparency |
| Side panel tabs | When each of the two groups of tabs shows |
| Side panel bars | Which bars show and on which edge, when they show, numbers and size |
| Overhead bars | Your own bars, their size, background and position, then the bars over monsters and other players |
| Orb & bar colours | One colour for each orb and its bars, state colours and prayer tick colour |
| Bar effects | Breathing for each set of bars, a threshold for each stat, then speed and strength |
| Chat | Chat box and typing, then the sources, timing and placement of fading messages |
| Chat colours | A colour for each kind of message, and the backdrop |

Settings that moved or have a new name keep their saved values. Settings still on an old default move to the new one once.

### Visibility options

The minimap, compass, chat box, each button and each group of tabs have their own visibility setting. The four status orbs share one.

| Option | When the control shows |
| --- | --- |
| Native | Whenever the game shows it. |
| Hidden | Never. |
| With panel | While the Modern side panel is open. No effect in Classic. |
| In combat | While you fight, in both resizable layouts. |

In Resizable Classic, the tabs always show and these options have no effect on them.

**In combat** means that you target an attackable NPC, or a player in a PvP area, or that you take damage of any kind, poison and blocked hits included. You don't have to fight back, and someone who only follows you doesn't count. The control stays for 20 seconds after that, so it doesn't flicker as you switch targets. Every **In combat** choice uses the same delay, under **General → Combat ends after**. Poison and venom hit about every 18 seconds, so with a shorter delay the controls hide and return between those hits. The shortest delay is 10 seconds. The minimap and chat shortcuts take priority, so a control you hid with a shortcut stays hidden during a fight.

<img src="media/combat.gif" width="654" alt="Animation of overhead bars appearing over a character and a guard when a fight starts, dropping as both take damage, then hiding after a 20 second countdown">

*Your overhead bars on **In combat**. The countdown is sped up.*

## A compact starting layout

<img src="media/frames.jpg" width="636" alt="Three views of the minimap and compass: the original stone frame with buttons around it, thin black rims, and no frame">

*The three choices under **Map & compass frame**. The buttons around the map are hidden in the last two.*

<img src="media/orbs.jpg" width="820" alt="Native orbs beside the minimap, Black cells above the inventory, Stone strip above the inventory, and Stone strip in a column to the right of the Classic side panel">

***Native** orbs at the minimap, **Black cells** and **Stone strip** above the side panel in Resizable Modern, and **Stone strip** on the right in Resizable Classic.*

<img src="media/transparency.png" width="462" alt="Stone strip and Black cells at 0, 20, 60 and 100% background transparency. The fills, icons and numbers stay the same">

***Background transparency** at 0, 20, 60 and 100%. It starts at 20%.*

- In either resizable layout, under **Minimap & indicators → Map & compass frame**, choose **Native** for the original artwork, **Minimal** for a two-pixel black rim around each visible control, or **Hidden** for no frame. The map and compass remain usable. Profiles that used **With panel** for the frame switch to **Native**.
- Choose **With panel** for the XP button, world map, store, activity adviser, Wiki banner, grave indicator or logout X. Each follows the in-game inventory panel independently. **Native** leaves the game's choice intact. **Hidden** suppresses that element. The RuneLite plugin sidebar is separate.
- **Status orbs → Style** defaults to **Native** in both resizable layouts. Fixed Classic always uses the native style. Icons use your resource pack’s artwork when one is active. The fills of the other two styles have their own colours, under [Orb & bar colours](#orb--bar-colours). **Fill brightness** dims them to as little as 20% without changing icons, numbers or status bars. **Background transparency** sets how much of the game shows through **Stone strip**, including its frame, and **Black cells**, including their borders. It starts at 20%. The overhead bars have their own setting, which starts at 40%. 0% is solid and 100% has no background. Times that other plugins write on an orb use the same font, and stay up while the game changes the number behind them.
- The other two choices replace the orbs with four rectangular cells that look the same in both resizable layouts. **Stone strip** has the inventory panel's frame, with a meter in each cell. **Black cells** are four dark boxes with a thin stone border and a gap between them. Each fills with a deeper shade of its colour as the resource goes up, with a brighter line where the fill ends. Both have a see-through background. The cells keep the game's own buttons and menus.
- An outline marks run, quick prayers or special attack while it is on, in gold on **Stone strip** and bronze on **Black cells**, and the hitpoints colour changes when you are poisoned. To attach the cells to the inventory, set **Attach to** to **Side panel**, then pick a **Side**. **General → Side panel spacing** sets the space between the inventory and the orbs beside it. It starts at 10. **Native orb gap** only separates **Native** orbs from each other. If you had changed the old **Gap (px)** for the cells, that space carries over to the side panel spacing. If the game blocks the orbs from moving, the native orbs return until it stops. Profiles that used one of the old Minimal styles switch to Black cells.
- **Attach to** offers the **Minimap**, the **Side panel** or **Free movement**. The minimap is the default. Profiles using the old screen-edge anchors switch to it.
- **Side** chooses where the cells go. **Left** and **Right** show a column. **Above** and **Below** show a centred row. If the orbs do not fit there, they use the opposite side. In the default layout, the side panel and minimap touch the right edge of the screen, so **Right** shows on the left. The minimap is also at the top, so **Above** shows below it.
- **Side** has two more choices. **Native** is the default and keeps the game's curve, or shows a row with **Stone strip** and **Black cells**. **Two rows** makes a compact block. At the side panel both sit above it. At the minimap, the curve stays in its original place and the others sit below.
- **Attach to → Free movement** lets you Alt-drag the visible orbs as one group. **Side** then only sets the shape. The outline follows the orbs. Drop them into a highlighted RuneLite zone to snap, or outside the zones for free placement. Alt-right-click resets the group to its minimap position. Use your RuneLite overlay drag key in place of Alt if you changed it.
- The game controls which clicks pass through the orbs. If a minimap container blocks clicks, the orbs temporarily return to the map. Your saved layout resumes automatically when the container stops blocking clicks.
- With **Attach to → Side panel**, drag outside the snap zones to adjust the offset. Dropping into a snap zone takes priority over the panel. Alt-right-click or choosing another **Side** returns the orbs to the panel. RuneLite saves the Free movement position separately.
- Except in the original curve, set the orb order with `hp, prayer, run, spec`. **Visibility** applies to all four orbs. Use **With panel** if you also want them hidden when the Modern side panel closes. When upgrading, a choice that all four orbs shared carries over. Mixed choices switch to **Native**. The old **Arrangement** carries over to **Side**: a row stays where it was, and a column goes to the left.
- Under **Minimap & indicators**, the multicombat icon and grave indicator stay visible by default. Hiding them removes useful warnings.

## Side panel tabs

These settings only work in **Resizable Modern**. **Resizable Classic** always shows the game's own tabs. Your settings stay saved for when you switch back.

The tabs hide in two groups, each with the usual [visibility options](#visibility-options):

- **Combat to spellbook** covers combat options, skills, quests, inventory, equipment, prayer and spellbook.
- **Clan to music** covers clan, account management, friends, settings, emotes and music.

<img src="media/tab-groups.jpg" width="656" alt="The bottom right of the screen in Resizable Modern: all 13 tabs in one row, then without Combat to spellbook, without Clan to music, and with no tabs">

*Resizable Modern: each group of tabs hidden on its own, then both.*

Use **Minimap & indicators → Logout X (Modern)** to control the logout X, which stays beside the minimap.

Hiding tabs keeps their panels available through in-game shortcuts. Set those up first. Press **Ctrl + Shift + R** to restore the native controls if you need a hidden tab.

Earlier versions had a setting for each tab. When upgrading, a choice that every tab in a group shared carries over, and mixed choices switch to **Native**. A group hidden with **Hide a group** stays hidden, or switches to **In combat** if **Show in combat** was on. Tabs that were moved to a side or dragged return to their rows, and tabs no longer hide when you are idle.

## Side panel bars

<img src="media/four-bars.jpg" width="579" alt="Hitpoints on the left, prayer on the right, run energy at the top and special attack at the bottom of the side panel, all with numbers, in Resizable Modern and Resizable Classic">

*All four side panel bars with **Numbers** on, in Resizable Modern and Resizable Classic.*

In **Resizable Classic** or **Resizable Modern**, enable **Side panel bars → Show bars**. Both layouts use the same settings. Each meter has a choice of **Left**, **Right**, **Top**, **Bottom** or **Off**. To frame the panel with four bars, use these settings.

| Meter | Default | Four-bar layout |
| --- | --- | --- |
| Hitpoints | Left | Left |
| Prayer | Right | Right |
| Run energy | Off | Top |
| Special attack | Off | Bottom |

At **Move inward** zero, Modern bars follow the outer panel frame. In Classic, vertical bars automatically fit the left and right pillars, leaving their caps uncovered. Bars on the same edge divide the width of the pillar. **Thickness** still applies to Modern bars, Classic top and bottom bars and any side where the pillar is unavailable. The bars follow the panel when you move it or resize the window. Positive inset moves the frame inward. Negative inset expands it, staying between the tab rows in Classic.

<img src="media/side-panel-bars.gif" width="640" alt="Animation of the hitpoints bar on the left of the side panel and the prayer bar on the right falling and refilling, at the panel edges in Resizable Modern and on the side pillars in Resizable Classic">

*Hitpoints on the left and prayer on the right. The bars follow the panel edges in Resizable Modern and fill the side pillars in Resizable Classic.*

Vertical bars fill upwards and span the full height. Horizontal bars fill from left to right between the vertical bars. Meters on the same edge stack inward in the order above. **Hide full bars** frees the space for the remaining meters.

When upgrading from 1.3, the plugin imports the left and right meters with their colours. If both sides showed the same meter, the left one wins. The previous default **Strength** updates to the new default.

**Visibility** starts on **Always**, which keeps the bars visible whenever the panel is open. **In combat** shows them only while you fight. A profile that used the earlier **Hide after combat delay** switches to **In combat**. **Numbers** starts off, and shows each value in the middle of its bar.

## Overhead bars

<img src="media/overhead.png" width="412" alt="Four bars above a character, next to hitpoints bars over a monster, a large monster, a monster without a known maximum and another player">

*All four of your own bars, and the hitpoints bars over everyone else.*

Enable **Overhead bars → Show bars** to stack cells above your own character, with a see-through black background. Set their size with **Width** and **Height**, 50 by 12 by default. **Background transparency** starts at 40%. 0% is solid black and 100% has no background. Numbers need a height of at least 10 and get larger from 18. Hitpoints and prayer start on. Run energy and special attack start off, and each bar has its own switch. **Numbers** starts on. The numbers turn orange at 25% or lower for hitpoints and prayer. **Gap** sets the space between the bars, and at zero they share a border.

The bars follow the height of your character's model, which changes with animations and tall weapons. Turn on **Fixed position** to keep them at one height above your tile. **Raise** moves the bars up or down in both modes, and starts at 5 pixels up. Overhead prayers and skulls stay visible, so fixed bars move up once if an icon would be underneath them.

**Visibility** starts on **Always**. **With panel** hides your bars while the side panel is closed, and **In combat** shows them only while you fight.

**Replace everyone's bars** starts on. While **Show bars** is on, the game's hitpoints bars over you, other players and monsters of every size are replaced with cells, in the same place and for as long as the game would show them. When several share a tile, their bars stack upwards so that each stays readable. Turn it off to keep the native bars over everyone else. Shield, armour and charge bars stay, and a few monsters with such a bar can show the wrong fill.

The game's hitpoints bars are 30 pixels wide for players and most monsters, and up to 160 for the largest. The cells are taller than those bars, so each is 10 pixels wider to keep its shape. The smallest are 40 by 10, a little smaller than your own bars start at.

**Monster numbers** can show **Hitpoints**, **Percent** or nothing. The game sends how full a bar is, not the hitpoints:

- Monsters show hitpoints worked out from RuneLite's list of maximums. The number is exact for small monsters and an estimate for larger ones. In raids, where monsters scale with the team, it can be further off.
- A boss with the game's own boss bar shows its exact hitpoints.
- Monsters without a known maximum show a percentage of the bar.

Bars over other players have no number. Turn on **Opponent numbers** to show a percentage over the player you target, and for five seconds after. It works with any choice under **Monster numbers**. Players are never looked up on the hiscores.

If another plugin changes the same native bars, turn that off while you use this option.

**Prayer bar tick** sweeps a line across your prayer bar once per game tick, to help you time prayer flicks. A new tick starts when the line returns to the left edge. Choose **While praying** or **Always**, and set **Prayer tick colour** under **Orb & bar colours**. It needs **Prayer** to be on and starts off. It doesn't show which prayer to use or react to anything you fight.

## Orb & bar colours

<img src="media/state-colours.png" width="471" alt="An orb and an overhead bar in the usual colour of each stat, with its state colours beside it: poison, venom and disease, an active prayer, run on and stamina, and special attack switched on or missing">

*The default colour of each stat on the left, and its **State colours** beside it.*

Each stat has one colour, shared by its orb, side panel bar and overhead bar. **Black cells** fill with a deeper shade of it. **Hitpoints**, **Prayer**, **Run energy** and **Special attack** start with muted versions of the game's orb colours, and you can pick any other colour and opacity. The hitpoints colour also applies to the bars over monsters and other players. **Native** orbs are drawn by the game and keep its colours.

If your resource pack has its own orbs, a setting left on its default uses the pack's colour. To go back to the default, right-click the setting's name and choose **Reset**.

Profiles with the earlier, brighter defaults switch to the muted ones once. Colours you picked stay. If an earlier version had different colours for the two sets of bars, the overhead colour is kept.

**State colours** change the orbs and bars with your character. Turn them off to always keep one colour.

| Stat | Changes for |
| --- | --- |
| Hitpoints | Poison, venom and disease, each with its own colour |
| Prayer | Lighter during any active prayer |
| Run energy | Lighter while run is on, and orange with stamina |
| Special attack | Lighter while it is switched on, and darker while your weapon has none |

## Bar effects

<img src="media/bar-effects.gif" width="342" alt="Animation of low hitpoints breathing on an overhead bar and a side panel bar, and a line sweeping across a prayer bar">

***Breathing** on low hitpoints in both places, and the prayer bar tick.*

Bars can warn you when a value passes its threshold. **Side panel bars** and **Overhead bars** each have their own choice:

- **Breathing** slowly tints the whole bar in its own colour and lets it fade again. It also shows on a bar that is almost empty. The side panel bars start with this.
- **Off** keeps the bars steady. The overhead bars start with this.

Both sets of bars use the same thresholds, below 10% by default. Set a separate rule for hitpoints, prayer, run energy and special attack. Choose above or below a percentage or a fixed number of points, or turn it off for an individual meter. At the exact threshold the bar stays steady. For example, **Below points** with a prayer threshold of **15** starts the effect at 14 prayer.

**Breath length** sets the number of game ticks per breath, from 2 to 10. It starts at 4 ticks, about two and a half seconds. **Strength** starts at 35%. All triggered bars stay in sync and pause at the next tick boundary if the game stalls. A profile that used the earlier **Glow** effect switches to **Breathing**.

The rules follow the meter when you swap sides. An effect never forces a hidden bar to appear.

The overhead bars breathe for hitpoints and prayer only. Run energy and special attack breathe only at the side panel.

## Display and input

**Chat** shows fading messages while the chat box is hidden. Turn off **Only with chat hidden** to show them all the time.

<img src="media/chat.gif" width="640" alt="Animation of the chat box hiding, then chat messages in different colours arriving, a reply being typed below them, and the messages fading out one by one">

*The chat box hides, then example messages arrive in the default colours, sped up.*

| Setting | Default | What it does |
| --- | --- | --- |
| Visible for | 20 seconds | How long each message stays before it fades |
| Fade for | 5 seconds | How long the fade takes |
| Maximum lines | 10 | Lines on screen, counting the extra lines of long messages |
| Width | 450 | Where long messages wrap |
| Left inset, Bottom inset | 14, 35 | Distance from the left and bottom edges of the game view |

All five sources start on:

- **Game messages**, which include those from other plugins
- **Public chat**
- **Friends & clan chat**
- **Private chat**, which includes friend login notices
- **Trades & requests**

The feed can include messages that other filters would hide. It stays in memory and clears on logout, suspension, settings changes or shutdown.

Untick **Private chat** before streaming to keep incoming and outgoing private messages out of the feed. This doesn’t affect the game’s split private chat, which stays on screen when only the chat box is hidden.

With **Show typing input** on, your draft appears next to a blinking `>` below the feed, even when no messages are visible or **Show fading messages** is off. It clears when sent or erased, and never enters the message history. Input prompts take priority. If you turn it off, the plugin can show the native chat box while you type.

**Chat colours** has its own section. Public chat, private chat, friend notices, friends chat, your clan, guest clans, Group Ironman, game messages, broadcasts, examine text and trade requests each have a colour, and player names are white. **Keep in-game colours** starts on, so any colour the game puts inside a message shows as it does in the chat box. Your draft takes the colour of the channel it will be sent to. Custom colours carry over when you upgrade.

**Mouseover text** filters the native top-left label. It starts off. Set it to **Hide listed** under **General** to hide the actions in **Actions to hide**, which start with `Walk here`. Use a comma-separated list such as `Walk here, Examine, Use Bones`. Entries match the action or its full action and target, ignoring case and colour tags. Right-click actions and other plugins' tooltips are unchanged.

## Compatibility

| Feature | Resizable Modern | Resizable Classic |
| --- | --- | --- |
| Orb and chat visibility | Yes | Yes |
| Hiding tabs | Yes | No |
| Overhead bars | Yes | Yes |
| Side panel bars and effects | Panel edges | Vertical bars fit the side pillars |
| **With panel** visibility and minimap logout X | Yes | No |

The RuneLite plugin sidebar and unrelated overlays keep their own settings.

## Testing

See [Build and run](../README.md#build-and-run) for the development client.

To try a different RuneLite version, pass `-PruneLiteVersion=<version>` to both the build and run tasks. RuneLite updates can change widget IDs. The automated tests use a simulated client and offscreen graphics.

### In-game checks

1. Resize both supported layouts. Check that the logout X setting only affects Modern. Switch to Fixed Classic and verify that the native interface returns and Immersive UI no longer responds to shortcuts.
2. Try all three frame styles and check that Fixed Classic keeps its original frame. Drag the map and orbs separately and drop the orbs into a snap zone using **Free movement**. Reset the orbs, choose **Side panel**, try each **Side**, then move the panel. Check the orb menus, click targets and the space between the orbs and the minimap. Switch weapons and verify that the special attack orb never displays artwork the game has removed.
3. In Resizable Modern, hide each group of tabs separately. Check that the other group keeps its place and opens the expected panels, and that the game's own shortcuts still open the hidden ones.
4. Check each bar edge in both resizable layouts. In Classic, make sure the vertical bars stay between the tab rows. Try a combat timeout and a breathing threshold.
5. Hide chat, type a draft, then open a dialogue or amount prompt. Check that the game prompt takes priority. Then close chat by clicking its open tab. Check that the chat shortcut only hides and shows the tabs, and that clicking a tab opens chat again.
6. Try each minimap inclusion switch separately. Hide the minimap and chat box with their shortcuts, with the panel open, then closed. Type a draft and receive a message, and check that both show while the chat box stays hidden. Check that inventory clicks still work, the panel stays where you left it and prompts remain usable. Suspend the plugin and check the original controls.
7. With the minimap hidden by the plugin, enter an area where the game restricts the map. Toggle it back on and suspend the plugin. The game’s restriction should remain in effect.
8. In Resizable Classic, hide both groups of tabs. Check that the tabs stay as the game shows them, then switch to Modern and check that your settings apply. Drag the Classic panel and check that the bars and orbs beside it follow.
9. Set an orb, the minimap and the chat box to **In combat**. Fight something, switch targets, then stop. Check that they stay visible while you switch and hide after the delay.
10. In Resizable Modern, set one group of tabs to **With panel** and the other to **In combat**. Close and open the side panel, then fight something, and check that each group shows only when it should.
11. Hide chat and have someone send you a trade request. Check that it appears once, in purple. Then compare a coloured game message, such as a drop, with the chat box, and type drafts starting with `/`, `//` and `///` to check that the text changes colour.
12. With a resource pack active, choose Black cells and check the icons and fills. Switch packs and check that they follow.
13. Enable **Overhead bars → Show bars**. Attack with a tall weapon and check that the bars follow the model, then turn **Fixed position** on and check that they stay still. Turn on a protection prayer and check that its icon stays visible. Get poisoned and check that the hitpoints colour changes on the orb, side panel bar and overhead bar, then turn **State colours** off and check that it goes back.
