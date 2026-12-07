# Colony EMI Bridge

A client-side addon that connects [EMI](https://modrinth.com/mod/emi) to [MineColonies](https://github.com/ldtteam/minecolonies) windows.

> **This is the Minecraft 1.20.1 / Forge version** (branch `1.20.1`, files named `…+1.20.1`). The version for Minecraft 1.21.1 / NeoForge is on the `main` branch.

MineColonies windows (clipboard, request lists, hut windows) are not normal inventory screens, so EMI can't see the items in them. This mod fixes that and adds a few shortcuts for planning what your colony needs.

## Features

- **R / U in MineColonies windows.** Hover an item in the clipboard, a request list, the builder's resource list or any hut window and press R (recipes) or U (uses), just like in your inventory. Uses your EMI key bindings. When you close EMI you return to the MineColonies window you came from.
- **Domum Ornamentum blocks.** Pressing R on a Domum Ornamentum block shows an Architect's Cutter recipe for that exact block: which blocks to put in the cutter to get these textures. Blocks with no texture chosen show every block that fits.
- **EMI button (book icon) in the builder's resources.** In the builder's resource list (and the Resources tab of the builder's hut) the button collects everything the builder is still missing and opens it in the EMI recipe tree, so you can see what to craft and from what. Domum Ornamentum blocks in the tree are resolved through the Architect's Cutter.
- **EMI button (book icon) in the clipboard.** Same, for all open colony requests shown in the clipboard (respects the "!" important-only filter). Equal items are added up; requests that accept several items cycle through them.

### Architect's Cutter (since 0.2.0)

- **"+" fills the cutter.** Open an Architect's Cutter recipe from EMI while the cutter is open and press **+**: the mod picks the right group and shape in the cutter and moves the blocks from your inventory into its slots. Shift + **+** moves full stacks. In creative, missing blocks are given to you.
- **"Colony needs" panel.** A panel next to the cutter lists the Domum Ornamentum blocks your builders are still missing (from the closest colony), plus those from the last list you opened with an EMI button, with the missing amount. Click a block to fill the cutter for it, Shift-click for full stacks, scroll to page through the list.
- **"EMI" button at the cutter.** Reopens the last builder or clipboard list in the EMI recipe tree on top of the cutter. Left-click or R on a Domum Ornamentum block in the tree shows its cutter recipe with the **+** button.
- Only blocks that have an Architect's Cutter recipe get one; other textured blocks (for example the MineColonies rack) are left out.

### Teaching crafters (since 0.3.0)

- **"Needed by builders" (calendar button).** In a crafter's recipe teaching windows (crafting grid, furnace, and the stonemason's Domum Ornamentum window) the calendar button lists what your builders still need that this crafter could learn, but nobody in the colony knows yet — with the amount and the builders' names (plus the colony's open requests, as in the clipboard, marked "From the clipboard list"). Teach it before the builder gets there and stops to wait. For Domum Ornamentum, **Select** fills the inputs; for crafting and smelting, **Select** opens the recipe in EMI.
- **Open requests without JEI.** MineColonies' "open requests" button in the teaching windows only shows up with JEI. The mod adds it when JEI is missing: the same list, with recipes opened in EMI. Since 0.3.1 it hides items this crafter already has a recipe for; since 0.3.2 it also lists tool and armor requests (for example at the blacksmith).
- **"+" teaches the recipe.** In a teaching window, **+** on an EMI crafting or smelting recipe fills the teaching grid. Nothing is taken from your inventory: the grid only holds samples. In survival you need the items in your inventory (since 0.3.1); in creative, or with the `teachWithoutItems` option (in `config/colonyemi-client.toml`; Forge 1.20.1 has no in-game config screen), it works without them.
- Buttons with nothing to show say so in their tooltip ("No requests") instead of doing nothing.

## Installation

1. Install Forge 47.4 or newer for Minecraft 1.20.1.
2. Install **MineColonies** (tested with 1.20.1-1.1.1323) and **EMI** (tested with 1.1.24+1.20.1). MineColonies also needs **BlockUI** and **Domum Ornamentum**, which this mod uses too (tested with BlockUI 1.20.1-1.0.194 and Domum Ornamentum 1.20.1-1.0.304); they are usually installed together with MineColonies.
3. Put the Colony EMI Bridge jar into the `mods` folder. **Client only**, not needed on the server.

Replaces "Minecolonies EMI Integration"; don't use both at once.

## How it works

- No mixins. EMI is told which item is under the cursor in MineColonies (BlockUI) windows; R / U are handled by the mod because EMI only listens for keys in inventory screens.
- The EMI buttons are added to the open MineColonies windows from code; the windows themselves are not replaced.
- To read the builder's resource list and the clipboard requests the mod uses reflection on a few MineColonies GUI classes. A MineColonies update may break the buttons; R / U would keep working. If a MineColonies or EMI class the mod relies on changes, that one feature turns itself off with an error in the log instead of crashing the game.
- The recipe tree is opened through EMI's internal API. If that changes, the button falls back to showing the list as a single EMI recipe.
- The cutter is filled with ordinary player clicks (and the cutter's own buttons), so nothing is needed on the server. In inventory screens, including the cutter itself, EMI takes the R key before the mod does, which is why the cutter has its own panel and button.
- Clicks in the EMI recipe tree are read through EMI's internal tree screen; if that changes, the tree simply behaves as in plain EMI.
- Teaching windows: what a crafter can learn is worked out the same way as MineColonies' own JEI integration does it; **+** sends MineColonies' own "transfer recipe to teaching grid" message, so the server needs nothing but MineColonies. This relies on more MineColonies internals than the rest of the mod: its teaching windows and "open requests" window, its recipe analyzer, the teaching message, and (through reflection) a few private fields of the stonemason's window. An update may break these features; a failing button or **+** writes an error to the log instead of crashing the game.

## Building from source

Requires JDK 17 or newer (the build uses a Java 17 toolchain).

```
./gradlew build
```

The jar appears in `build/libs/`. `./gradlew runClient` starts a development client.

## About AI use

**This project contains AI-generated content.** Most of the source code was written with the help of an AI assistant (Claude), under my direction: I came up with the idea, decided what goes in and tested every feature in my own MineColonies modpack.

## License

GPL-3.0. Colony EMI Bridge is an unofficial addon and is not affiliated with the MineColonies, Domum Ornamentum or EMI teams.

The EMI button texture (`textures/gui/button_emi*.png`) is MineColonies' mini button (`builder_button_mini.png`, GPL-3.0, by the MineColonies team) with a book icon drawn on top. The "Needed by builders" button (`textures/gui/button_needs*.png`) is MineColonies' list button (`citizen/detail_button.png`) with a calendar drawn instead of the list, and its window (`gui/do_needs.xml`) copies the layout of MineColonies' "Open requests" window.
