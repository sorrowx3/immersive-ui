# Immersive UI settings guide

[Back to Immersive UI](../README.md) · [Shortcuts](#shortcuts) · [Side panel tabs](#side-panel-tabs) · [Side panel bars](#side-panel-bars) · [Overhead bars](#overhead-bars) · [Orb & bar colours](#orb--bar-colours) · [Bar effects](#bar-effects) · [Buffs and debuffs](#buffs-and-debuffs) · [Display and input](#display-and-input) · [Compatibility](#compatibility) · [Testing](#testing)

Open the cog beside **Immersive UI** in RuneLite. Settings apply to your current RuneLite profile.

Immersive UI works in **Resizable Modern** and **Resizable Classic**. Switching to Fixed Classic restores the native interface, clears temporary toggles and releases all four shortcuts. Your profile settings stay saved.

For keyboard camera control, enable RuneLite’s [Key Remapping](https://github.com/runelite/runelite/wiki/Key-Remapping) plugin and turn on **Remap Camera** in its settings. It uses **WASD** by default. With Key Remapping enabled, press **Enter** before typing in chat.

## Shortcuts

| Action | Default |
| --- | --- |
| Toggle the minimap | Ctrl + Shift + M |
| Toggle the native chat box | Ctrl + Shift + C |
| Toggle the HUD while keeping the side panel available | Ctrl + Shift + H |
| Suspend Immersive UI and restore native controls, or resume | Ctrl + Shift + R |

Open **General** to change a binding or clear it to disable the shortcut. **Minimap shortcut hides compass** starts on and **Minimap shortcut hides buttons** starts off. To hide the orbs with the map too, turn on **Minimap shortcut hides orbs**. Each switch works independently. The buttons switch covers XP, world map, store, activity adviser, Wiki and the Modern logout X. Showing the map restores individual visibility settings and the orbs' saved position.

**Ctrl + Shift + M** temporarily overrides the normal minimap setting, so it can also reveal a map hidden by **Hidden** or **With panel**. The native frame hides with the map in resizable layouts. In Minimal mode, each rim follows its own control. Fixed Classic keeps its native frame. Changing the minimap binding or normal visibility clears the override.

**Ctrl + Shift + H** hides the minimap, orbs, chat box and other HUD controls. The side panel and inventory stay in place. Tabs and attached bars follow their usual visibility settings, and a closed panel stays closed. Overhead bars also keep following their own settings, like the game's hitpoints bars. Fading messages and your typing line stay on screen if **Show fading messages** and **Show typing input** are on. Your buffs and debuffs hide with the HUD. To keep them on screen, turn off **HUD shortcut hides buffs** under **General**. Game prompts remain available. Press the shortcut again to restore the HUD.

If you hide a control you need, press **Ctrl + Shift + R**. Suspending clears the HUD toggle. The chat toggle overrides your configured visibility until you press it again or change **Chat → Chat box**. If you closed the chat box by clicking its tab, the shortcut only hides and shows the tabs. Click one to open chat again. Your minimap and chat choices also hold when a fight starts or ends. Logging out, hopping worlds or losing connection resets these temporary switches. Other RuneLite overlays have their own visibility settings.

## Finding settings

RuneLite keeps saved choices across upgrades. New profiles and reset settings use the defaults below.

| Section | What to change |
| --- | --- |
| General | Combat delay, side panel spacing, mouseover text, four shortcuts, and what hides with the HUD and minimap |
| Minimap & indicators | Map visibility and frame, the compass and buttons, then XP drops, multicombat icon and grave indicator |
| Status orbs | Style, visibility, order, position, gap, fill brightness and background transparency |
| Side panel tabs | Hiding a group, idle delay, combat visibility, side and 13 individual buttons |
| Side panel bars | Which bars show and on which edge, when they show, numbers and size |
| Overhead bars | Your own bars, their size, background and position, then the bars over monsters and other players |
| Orb & bar colours | One colour for each orb and its bars, state colours and prayer tick colour |
| Bar effects | Glow or breathing for each set of bars, a threshold for each stat, then speed and strength |
| Buffs & debuffs | Both panels, where they attach, distance, visibility, icons, timers, warning and ready times |
| Tracked effects | A switch for each buff, then each debuff |
| Chat | Chat box and typing, then the sources, timing and placement of fading messages |
| Chat colours | A colour for each kind of message, and the backdrop |

Settings that moved or have a new name keep their saved values. Settings still on an old default move to the new one once.

### Visibility options

The minimap, compass, chat box and each tab and button have their own visibility setting. The four status orbs share one.

| Option | When the control shows |
| --- | --- |
| Native | Whenever the game shows it. |
| Hidden | Never. |
| With panel | While the Modern side panel is open. No effect in Classic. |
| In combat | While you fight, in both resizable layouts. |

**In combat** means that you target an attackable NPC, or a player in a PvP area, or that you take damage of any kind, poison and blocked hits included. You don't have to fight back, and someone who only follows you doesn't count. The control stays for 20 seconds after that, so it doesn't flicker as you switch targets. Every **In combat** and **Show in combat** choice uses the same delay, under **General → Combat ends after**. Poison and venom hit about every 18 seconds, so with a shorter delay the controls hide and return between those hits. The shortest delay is 10 seconds. The minimap, chat and HUD shortcuts take priority, so a control you hid with a shortcut stays hidden during a fight.

## A compact starting layout

- In either resizable layout, under **Minimap & indicators → Map & compass frame**, choose **Native** for the original artwork, **Minimal** for a two-pixel black rim around each visible control, or **Hidden** for no frame. The map and compass remain usable. Profiles that used **With panel** for the frame switch to **Native**.
- Choose **With panel** for the XP button, world map, store, activity adviser, Wiki banner, grave indicator or logout X. Each follows the in-game inventory panel independently. **Native** leaves the game's choice intact. **Hidden** suppresses that element. The RuneLite plugin sidebar is separate.
- **Status orbs → Style** defaults to **Native** in both resizable layouts. Fixed Classic always uses the native style. Icons use your resource pack’s artwork when one is active. The fills of the other two styles have their own colours, under [Orb & bar colours](#orb--bar-colours). **Fill brightness** dims them to as little as 20% without changing icons, numbers or status bars. **Background transparency** sets how much of the game shows through **Black cells**. It starts at 20%. The overhead bars have their own setting, which also starts at 20%. 0% is solid black and 100% has no background. Times that other plugins write on an orb use the same font, and stay up while the game changes the number behind them.
- The other two choices replace the orbs with four rectangular cells that look the same in both resizable layouts. **Stone strip** has the inventory panel's frame, with a meter in each cell. **Black cells** are separate and fill with colour as the resource goes up. Their background is see-through. The cells keep the game's own buttons and menus.
- A gold outline marks run, quick prayers or special attack while it is on, and the hitpoints colour changes when you are poisoned. To attach the cells to the inventory, set **Attach to** to **Side panel**, then pick a **Side**. **General → Side panel spacing** sets the space between the inventory and the orbs, buffs and debuffs attached to it. It starts at 10. **Native orb gap** only separates **Native** orbs from each other. If you had changed the old **Gap (px)** for the cells, that space carries over to the side panel spacing. If the game blocks the orbs from moving, the native orbs return until it stops. Profiles that used one of the old Minimal styles switch to Black cells.
- **Attach to** offers the **Minimap**, the **Side panel** or **Free movement**. The minimap is the default. Profiles using the old screen-edge anchors switch to it.
- **Side** has the same four choices as the buff and debuff panels. **Left** and **Right** show a column. **Above** and **Below** show a centred row. If the orbs do not fit there, they use the opposite side. In the default layout, the side panel and minimap touch the right edge of the screen, so **Right** shows on the left. The minimap is also at the top, so **Above** shows below it.
- **Side** has two more choices. **Native** is the default and keeps the game's curve, or shows a row with **Stone strip** and **Black cells**. **Two rows** makes a compact block. At the side panel both sit above it. At the minimap, the curve stays in its original place and the others sit below.
- **Attach to → Free movement** lets you Alt-drag the visible orbs as one group. **Side** then only sets the shape. The outline follows the orbs. Drop them into a highlighted RuneLite zone to snap, or outside the zones for free placement. Alt-right-click resets the group to its minimap position. Use your RuneLite overlay drag key in place of Alt if you changed it.
- The game controls which clicks pass through the orbs. If a minimap container blocks clicks, the orbs temporarily return to the map. Your saved layout resumes automatically when the container stops blocking clicks.
- With **Attach to → Side panel**, drag outside the snap zones to adjust the offset. Dropping into a snap zone takes priority over the panel. Alt-right-click or choosing another **Side** returns the orbs to the panel. RuneLite saves the Free movement position separately.
- Except in the original curve, set the orb order with `hp, prayer, run, spec`. **Visibility** applies to all four orbs. Use **With panel** if you also want them hidden when the Modern side panel closes. When upgrading, a choice that all four orbs shared carries over. Mixed choices switch to **Native**. The old **Arrangement** carries over to **Side**: a row stays where it was, and a column goes to the left.
- Under **Minimap & indicators**, the multicombat icon and grave indicator stay visible by default. Hiding them removes useful warnings.

## Side panel tabs

In **Side panel tabs**, choose what to hide under **Hide a group**. **None** uses only your individual choices. **All tabs**, **Combat to spellbook** and **Clan to music** also hide that group. In Resizable Classic, the logout tab follows the clan group. In Modern, use **Minimap & indicators → Logout X (Modern)** to control the X independently of hidden groups and idle hiding.

**Side** starts on **Native**. Choose **Left** or **Right** to stack the buttons along the chosen side of the game view. The right column moves inward to clear the side panel, minimap and nearby orbs. If a single column is too tall or would overlap the open chat box on the left, the two groups sit side by side. Modern keeps its logout X beside the minimap.

**Resizable Classic** keeps the native rows if the outer panel blocks clicks or the inventory cannot block clicks independently. This protects empty slots and gaps from clicks that could move your character. The plugin remembers your preferred side and still applies tab visibility settings. When you drag the Classic panel, the inventory and its side fillers follow the panel together.

Choose **Side panel tabs → Side → Free movement** for two movable vertical groups. **Combat to spellbook** and **Clan to music** start side by side at the top left. Alt-drag each group separately. RuneLite saves each position, and Alt-right-click resets just that group.

Both automatic visibility settings start off.

- **Hide when idle** hides the tabs after **Idle after**, which defaults to 300 seconds. Moving the mouse or pressing a key restores the usual tab layout.
- **Show in combat** temporarily overrides idle hiding and the hidden group during combat and for the **Combat ends after** delay. It respects individual button settings. To show tabs only during combat, set **Hide a group** to **All tabs** and enable **Show in combat**.

The 13 individual tab settings offer the usual [visibility options](#visibility-options). **With panel** hides that button when the Modern side panel closes. Hiding a group keeps your individual settings for later. When upgrading, earlier group hides carry over, and existing group **With panel** choices carry over to the individual buttons.

Hidden buttons lose their icons and click targets. A partially hidden row loses its shared background strip. **Close gaps** moves the remaining buttons together within each row or column. Turn it off to leave their positions unchanged.

Hiding a tab keeps its panel available through in-game shortcuts. Set those up first. Press **Ctrl + Shift + R** to restore the native controls if you need a hidden button.

## Side panel bars

In **Resizable Classic** or **Resizable Modern**, enable **Side panel bars → Show bars**. Both layouts use the same settings. Each meter has a choice of **Left**, **Right**, **Top**, **Bottom** or **Off**. To frame the panel with four bars, use these settings.

| Meter | Default | Four-bar layout |
| --- | --- | --- |
| Hitpoints | Left | Left |
| Prayer | Right | Right |
| Run energy | Off | Top |
| Special attack | Off | Bottom |

At **Move inward** zero, Modern bars follow the outer panel frame. In Classic, vertical bars automatically fit the left and right pillars, leaving their caps uncovered. Bars on the same edge divide the width of the pillar. **Thickness** still applies to Modern bars, Classic top and bottom bars and any side where the pillar is unavailable. The bars follow the panel when you move it or resize the window. Positive inset moves the frame inward. Negative inset expands it, staying between the tab rows in Classic.

Vertical bars fill upwards and span the full height. Horizontal bars fill from left to right between the vertical bars. Meters on the same edge stack inward in the order above. **Hide full bars** frees the space for the remaining meters.

When upgrading from 1.3, the plugin imports the left and right meters with their colours. If both sides showed the same meter, the left one wins. The previous default glow settings update to the new defaults. Other saved glow values stay in place.

**Visibility** starts on **Always**, which keeps the bars visible whenever the panel is open. **In combat** shows them only while you fight. A profile that used the earlier **Hide after combat delay** switches to **In combat**. **Numbers** starts off.

## Overhead bars

Enable **Overhead bars → Show bars** to stack cells above your own character, with a see-through black background. Set their size with **Width** and **Height**, 54 by 14 by default. **Background transparency** starts at 20%, like the orbs. 0% is solid black and 100% has no background. Numbers need a height of at least 10 and get larger from 18. Hitpoints and prayer start on. Run energy and special attack start off, and each bar has its own switch. **Numbers** starts on. They turn orange at 25% or lower for hitpoints and prayer. **Gap** sets the space between the bars, and at zero they share a border.

The bars follow the height of your character's model, which changes with animations and tall weapons. Turn on **Fixed position** to keep them at one height above your tile. **Raise** moves the bars up or down in both modes. Overhead prayers and skulls stay visible, so fixed bars move up once if an icon would be underneath them.

**Visibility** starts on **Always**. **With panel** hides your bars while the side panel is closed, and **In combat** shows them only while you fight.

**Replace everyone's bars** starts on. While **Show bars** is on, the game's hitpoints bars over you, other players and monsters of every size are replaced with cells, in the same place and for as long as the game would show them. When several share a tile, their bars stack upwards so that each stays readable. Turn it off to keep the native bars over everyone else. Shield, armour and charge bars stay, and a few monsters with such a bar can show the wrong fill.

The game's hitpoints bars are 30 pixels wide for players and most monsters, and up to 160 for the largest. The cells are taller than those bars, so each is 24 pixels wider to keep its shape. The smallest are 54 pixels, the same as your own bars start at.

**Monster numbers** can show **Hitpoints**, **Percent** or nothing. The game sends how full a bar is, not the hitpoints:

- Monsters show hitpoints worked out from RuneLite's list of maximums. The number is exact for small monsters and an estimate for larger ones. In raids, where monsters scale with the team, it can be further off.
- A boss with the game's own boss bar shows its exact hitpoints.
- Monsters without a known maximum show a percentage of the bar.

Bars over other players have no number. Turn on **Opponent numbers** to show a percentage over the player you target, and for five seconds after. It works with any choice under **Monster numbers**. Players are never looked up on the hiscores.

If another plugin changes the same native bars, turn that off while you use this option.

**Prayer bar tick** sweeps a line across your prayer bar once per game tick, to help you time prayer flicks. A new tick starts when the line returns to the left edge. Choose **While praying** or **Always**, and set **Prayer tick colour** under **Orb & bar colours**. It needs **Prayer** to be on and starts off. It doesn't show which prayer to use or react to anything you fight.

## Orb & bar colours

Each stat has one colour, shared by its orb, side panel bar and overhead bar. **Hitpoints**, **Prayer**, **Run energy** and **Special attack** start with muted versions of the game's orb colours, and you can pick any other colour and opacity. The hitpoints colour also applies to the bars over monsters and other players. **Native** orbs are drawn by the game and keep its colours.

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

Bars can warn you when a value passes its threshold. **Side panel bars** and **Overhead bars** each have their own choice:

- **Glow** pulses the fill in its own colour, with a halo around the bar. The side panel bars start with this.
- **Breathing** slowly tints the whole bar in its own colour and lets it fade again, with no halo. It also shows on a bar that is almost empty.
- **Off** keeps the bars steady. The overhead bars start with this.

Both effects use the same thresholds, below 10% by default. Set a separate rule for hitpoints, prayer, run energy and special attack. Choose above or below a percentage or a fixed number of points, or turn the effect off for an individual meter. At the exact threshold the bar stays steady. For example, **Below points** with a prayer threshold of **15** starts the effect at 14 prayer.

**Glow length** sets the number of game ticks per glow, from 1 to 10. The default peaks on every game tick with a four-pixel halo. **Breath length** starts at 4 ticks, about two and a half seconds. **Strength** applies to both effects and starts at 35%. Set **Glow length** to **4 ticks** for a slower glow. All triggered bars stay in sync and pause at the next tick boundary if the game stalls. Previous default speeds switch to one tick. Custom speeds round to the nearest whole tick on upgrade.

For **Glow**, set **Halo width** to zero to pulse only the fill. The rules follow the meter when you swap sides. An effect never forces a hidden bar to appear.

The overhead bars use effects for hitpoints and prayer only. Run energy and special attack have them only at the side panel.

## Buffs and debuffs

Two panels track your own character. **Buffs** holds your spells, heart and immunities. **Debuffs** holds what is harming or restricting you. Turn on **Show buffs**, **Show debuffs** or both under **Buffs & debuffs**. They work with or without the bars. If you used the earlier **Status effects** section, turn the panels on here, because its icon, timer and position choices do not carry over.

Each entry is an icon with at most one number beside it. Debuffs that hurt you also show an amount on the icon:

| Look | Meaning |
| --- | --- |
| Green number | Time left on a buff |
| Yellow number | About to end. **Turn yellow at** sets how early, five seconds by default. Poison turns yellow before its last hit. Venom never does, because it does not wear off by itself. |
| Grey number, dark icon | Cooldown |
| Bright buff icon without a number | Ready again. **Keep when ready** sets how long it stays, ten seconds by default. |
| Red number | A debuff |
| White number on the icon | Damage to come, or prayer drain for corruption |
| Question mark | Active, but the time is not known. This can happen when you log in part-way through. |

**Timers** counts in seconds or game ticks, or turns the numbers off. **Icon size** starts at 20, close to the game's own icons. At 14, each row is about as tall as the overhead bars. Like the bars, the panels keep their size when you zoom. Turn on **Background** to put a see-through black panel behind them, and set how see-through it is with **Background transparency**. It starts at 90%. The icons come from the game and follow your resource pack.

### Panel position

Each panel has its own **attach to**, **side** and **distance** settings. Both start on the right of the side panel.

- **Attach to** chooses the **Side panel** or your **Character**.
- **Side** offers the same four choices for both. **Left** and **Right** show a column. **Above** and **Below** show a row with each number under its icon.
- **Distance** moves a panel further away, or closer with a negative number. At the side panel, a negative number closes the space and stops at the edge.

**Visibility** covers both panels. **Always** keeps them on screen, **With panel** hides them while the side panel is closed, and **In combat** shows them only while you fight. It starts on **Always** and works the same beside your character.

At the side panel, a panel keeps the same space as the status orbs, set with **General → Side panel spacing**. Columns start level with its top, and rows with its left edge. It moves outwards past the status orbs and menu tabs if they are in the way, and to the opposite side if it does not fit on screen. In the default layout the side panel touches the right edge of the screen, so **Right** shows on its left until you move the side panel.

Beside your character, columns are around its middle and stay close to the edge of your tile at any zoom. **Above** clears your bars and overhead icons, and **Below** starts under your tile. Raise the distance if a long weapon swings into a panel. Hitpoints bars, hits and overhead icons are drawn on top of the panels, so a panel never hides them.

If the orbs are on the same side, they stay next to the side panel with the panels outside them. That space stays reserved while the orbs are hidden for a moment, such as outside combat. If both panels share a place, the debuffs sit outside the buffs. The space for the buffs stays reserved while there are none, so the debuffs do not move.

The panels are made to stay still:

- The space for a number has a fixed width. On the left of your character or the side panel, the icons are on the inside and the numbers on the outside, so the gap looks the same on both sides.
- Columns start at a fixed height and grow downwards. Rows start at a fixed point and grow to the right. Beside your character, three entries are centred.
- When an entry ends, the ones after it move up to close the gap.
- **Above** your character stays raised for about ten seconds after an overhead prayer or skull goes away, so switching prayers does not move it.

To test the setup, turn on **Preview**. It plays a loop of about a minute in both panels, marked Preview, even when the panels are switched off or set to **In combat**. Buffs and debuffs appear, count down, turn yellow, go on cooldown and leave, and the damage changes with each hit. Long effects are shortened. The example replaces your real effects, so turn it off before you play. It also turns off when you restart RuneLite.

### Tracked effects

Each has its own switch under **Tracked effects**. All start on.

| Buff | What it shows |
| --- | --- |
| Thrall | Time left, including the moment it takes to appear, then the cooldown. Recasting restarts the time. |
| Vengeance | A red skull without a number while active. A white skull once it is spent, with the cooldown until you can cast it again. |
| Death Charge | Time left, then the cooldown once it is used or runs out. |
| Mark of Darkness | Time left. The number turns yellow at the game's warning message, and the icon darkens when it fades. |
| Corruption cooldown | The cooldown of your own spell. |
| Ward of Arceuus | Time left, then the cooldown. |
| Heart cooldown | The cooldown that the Imbued and Saturated hearts share. |
| Freeze and teleblock immunity | The time after a freeze or teleblock runs out when another cannot land. |

Times for thralls, Mark of Darkness and Ward of Arceuus are worked out from your Magic level when you cast. After you log out or hop worlds, thrall, Death Charge and cooldown times carry on if the game says they are still running. Mark of Darkness and Ward of Arceuus do not come back, because the game does not say whether they are still running. Mark of Darkness shows again for its last six seconds, when the game warns that it is running out.

| Debuff | What it shows |
| --- | --- |
| Freezes and binds | The Ice Barrage icon for any freeze or bind, and the time until you can move. The time is the standard length for the spell that hit you. Clears if you move sooner or die. |
| Teleblock | Time left |
| Corruption on you | How long an opponent's Corruption keeps draining your prayer, with the prayer points it will still take on the icon. |
| Poison, venom and disease | Time until the next poison or venom hit, with its damage on the icon. If you log in while poisoned, the time appears after the first hit. Disease has no number. |
| Burn | Time until the last burn ends, with the damage left from all of them on the icon. |

If another plugin shows the same effects, turn them off in one place to avoid seeing them twice.

## Display and input

**Chat** shows fading messages while the chat box is hidden. The defaults are ten wrapped lines, 20 seconds of visibility and a five-second fade. All five sources are enabled by default (**Game messages**, **Public chat**, **Friends & clan chat**, **Private chat** and **Trades & requests**). Game messages include those from other plugins, and private chat includes friend login notices. The feed can include messages that other filters would hide. Untick **Private chat** before streaming to keep incoming and outgoing private messages out of the feed. This doesn’t affect the game’s split private chat, which stays on screen when only the chat box is hidden. The feed stays in memory and clears on logout, suspension, settings changes or shutdown. With **Show typing input** enabled, your draft appears next to a blinking `>` below the feed, even when no messages are visible or **Show fading messages** is off. It clears when sent or erased. Drafts never enter the message history. Input prompts take priority. Turning off the option lets the plugin reveal the native chat box while you type.

**Chat colours** has its own section. Public chat, private chat, friend notices, friends chat, your clan, guest clans, Group Ironman, game messages, broadcasts, examine text and trade requests each have a colour, and player names are white. **Keep in-game colours** starts on, so any colour the game puts inside a message shows as it does in the chat box. Your draft takes the colour of the channel it will be sent to. Custom colours carry over when you upgrade.

**Mouseover text** filters the native top-left label. It starts off. Set it to **Hide listed** under **General** to hide the actions in **Actions to hide**, which start with `Walk here`. Use a comma-separated list such as `Walk here, Examine, Use Bones`. Entries match the action or its full action and target, ignoring case and colour tags. Right-click actions and other plugins' tooltips are unchanged.

## Compatibility

| Feature | Resizable Modern | Resizable Classic |
| --- | --- | --- |
| HUD shortcut, orbs, chat and tab visibility | Yes | Yes |
| Vertical and movable tabs | Yes | Requires independent inventory click protection |
| Overhead bars, and buffs and debuffs | Yes | Yes |
| Side panel bars and glow | Panel edges | Vertical bars fit the side pillars |
| **With panel** visibility and minimap logout X | Yes | No |

The RuneLite plugin sidebar and unrelated overlays keep their own settings.

## Testing

See [Build and run](../README.md#build-and-run) for the development client.

To try a different RuneLite version, pass `-PruneLiteVersion=<version>` to both the build and run tasks. RuneLite updates can change widget IDs. The automated tests use a simulated client and offscreen graphics.

### In-game checks

1. Resize both supported layouts. Check that the logout X setting only affects Modern. Switch to Fixed Classic and verify that the native interface returns and Immersive UI no longer responds to shortcuts.
2. Try all three frame styles and check that Fixed Classic keeps its original frame. Drag the map and orbs separately and drop the orbs into a snap zone using **Free movement**. Reset the orbs, choose **Side panel**, try each **Side**, then move the panel. Check the orb menus, click targets and the space between the orbs and the minimap. Switch weapons and verify that the special attack orb never displays artwork the game has removed.
3. Switch the tabs between **Left**, **Right** and **Free movement**. Drag and reset each tab group separately. Hide an individual tab and confirm the remaining buttons open the expected panels.
4. Check each bar edge in both resizable layouts. In Classic, make sure the vertical bars stay between the tab rows. Try a combat timeout and a glow threshold.
5. Hide chat, type a draft, then open a dialogue or amount prompt. Check that the game prompt takes priority. Then close chat by clicking its open tab. Check that the chat shortcut only hides and shows the tabs, and that clicking a tab opens chat again.
6. Try each minimap inclusion switch separately. Press **Ctrl + Shift + H** with the panel open, then closed. Check that buffs and debuffs hide only while **HUD shortcut hides buffs** is on, and that the overhead bars stay. Type a draft and receive a message, and check that both show while the chat box stays hidden. Check that inventory clicks still work, the panel stays where you left it and prompts remain usable. Restore the HUD, then suspend the plugin and check the original controls.
7. With the minimap hidden by the plugin, enter an area where the game restricts the map. Toggle it back on and suspend the plugin. The game’s restriction should remain in effect.
8. In Resizable Classic, try the tabs on both sides and with free movement. Drag the inventory panel, then check empty inventory slots, gaps and panel edges for unintended movement in the world. If the inventory needs its parent to block clicks, check that the tabs stay in their native rows. Otherwise, check that the gap between the detached column and the panel still accepts world clicks.
9. Set an orb, the minimap and the chat box to **In combat**. Fight something, switch targets, then stop. Check that they stay visible while you switch and hide after the delay.
10. Enable **Side panel tabs → Hide when idle**, set **Idle after** to 5 and wait. Check that the tabs hide, then move the mouse and check that they return.
11. Hide chat and have someone send you a trade request. Check that it appears once, in purple. Then compare a coloured game message, such as a drop, with the chat box, and type drafts starting with `/`, `//` and `///` to check that the text changes colour.
12. With a resource pack active, choose Black cells and check the icons and fills. Switch packs and check that they follow.
13. Enable **Overhead bars → Show bars**, then **Buffs & debuffs → Show buffs** and **Show debuffs**. Attack with a tall weapon and check that the bars follow the model, then turn **Fixed position** on and check that they stay still. Turn on a protection prayer and check that its icon stays visible. Get poisoned and get frozen, and compare each icon, colour and timer with the game. Cast a thrall, Vengeance, Death Charge, Mark of Darkness and Ward of Arceuus, and compare their times and cooldowns with the game. Try every panel position while zooming and rotating the camera, then set **Visibility** to **With panel**, close the side panel and check that both panels hide.
