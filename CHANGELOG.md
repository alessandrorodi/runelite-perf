# Changelog

Changes relative to upstream RuneLite.

## Unreleased

- Added the performance lab in `benchmarks/`.
- Added project documentation and workflows.
- Stable upstream releases are merged as they come out.
- Overlay panels, infoboxes and tooltips draw their backgrounds faster.
- Marked tiles draw faster, mostly while the camera is still. NPC hulls draw faster while they keep the same shape.
- The GPU plugin prepares players, NPCs and animated objects with less CPU time.
- Fixed repeated errors filling the log once more than eight different ones had occurred.
- Startup requests the plugin hub manifest and loads core plugin classes in the background.
- Model outlines draw faster, mostly wide ones.
- Adding many overlays no longer sorts each overlay layer more often than needed.
- The GPU plugin uploads the interface faster on drivers with persistent buffer mapping.
- The splash screen opens before the HTTPS setup finishes.
- In very crowded scenes, the GPU plugin prepares players and NPCs on spare CPU cores.
- The loot tracker panel is built when it is opened and in short steps, instead of blocking input after login.
- The plugin list in the configuration panel only updates its switches when a plugin starts or stops.
- Saving a screenshot no longer delays other background work.
- Login no longer waits while another client saves its settings, and an account's default profile is no longer skipped when settings are being saved.
- Settings changed during a profile switch, or just before closing the client while another client saves, are no longer lost.
- The world switcher side panel builds its rows when it is opened, instead of after start and every 10 minutes.
- Startup reads and checks plugin hub plugins while core plugins load, and loads them from the bytes that were verified.
- Startup loads the classes of plugin hub plugins in the background.
- Updates of plugin hub plugins download a few at a time, while core plugins load.
- Item icons for side panels are drawn over several client ticks, instead of freezing the game when a panel asks for many.
- The chatbox item search reads each item once and spreads the work out, instead of freezing the game on key presses.
- Highlights which move draw faster, and drawing overlays creates less garbage. Fixed cut off corners of some shapes on Java 21.
- Overlay text in the RuneScape fonts draws faster.
- Inventory tags with fill turned on no longer create the same images again in every frame when more than 32 tagged items are visible.
- Clickboxes of the agility, Pyramid Plunder, Blast Furnace, Abyss, herbiboar and woodcutting plugins draw faster.
- The plugin list, skill calculator and time tracking panels are built when they are first opened.
- The world map overlay skips icons which are off screen or empty.
- Removing tags from text is faster, which mostly helps large menus with the menu entry swapper.
- XP globes draw faster between XP drops.

Baseline: upstream [`188cf9ea`](https://github.com/runelite/runelite/commit/188cf9ea33a66a2e47582f8c0ff746c28b57e7a9), 25 December 2026.
