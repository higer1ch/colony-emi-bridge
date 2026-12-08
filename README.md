# Colony Recipe Bridge

*Formerly Colony EMI Bridge.*

> **This is the Minecraft 1.20.1 / Forge version** (branch `1.20.1`, files named `…+1.20.1`). The version for Minecraft 1.21.1 / NeoForge is on the `main` branch.

A client-side addon that connects a recipe viewer — [EMI](https://modrinth.com/mod/emi) or [JEI](https://modrinth.com/mod/jei) — to [MineColonies](https://github.com/ldtteam/minecolonies) windows (Forge, Minecraft 1.20.1).

MineColonies windows (clipboard, request lists, hut windows) are not normal inventory screens, so recipe viewers can't see the items in them. This mod fixes that and adds a few shortcuts for planning what your colony needs.

## EMI or JEI

The mod works with whichever is installed (EMI if you have both). Everything not marked "(EMI)" works with both; the recipe tree buttons and the exact-texture cutter recipes need EMI.

| | EMI | JEI |
|---|---|---|
| R / U in MineColonies windows | ✓ | ✓ |
| "Needed by builders", filtered open requests | ✓ | ✓ |
| "+" fills the teaching grid | ✓ (this mod) | ✓ (MineColonies itself) |
| Recipe tree button (builder, clipboard) | ✓ | — |
| Architect's Cutter: "Colony needs" panel, "+" fills the cutter | ✓ | ✓ (since 0.4.1) |
| Architect's Cutter recipes with the exact textures | ✓ | — (Domum Ornamentum has its own JEI recipes) |

## Features

- **R / U in MineColonies windows.** Hover an item in the clipboard, a request list, the builder's resource list or any hut window and press R (recipes) or U (uses), just like in your inventory. Uses your EMI or JEI key bindings. When you close the recipe screen you return to the MineColonies window you came from.
- **Domum Ornamentum blocks (EMI).** Pressing R on a Domum Ornamentum block shows an Architect's Cutter recipe for that exact block: which blocks to put in the cutter to get these textures. Blocks with no texture chosen show every block that fits.
- **EMI button (book icon) in the builder's resources (EMI).** In the builder's resource list (and the Resources tab of the builder's hut) the button collects everything the builder is still missing and opens it in the EMI recipe tree, so you can see what to craft and from what. Domum Ornamentum blocks in the tree are resolved through the Architect's Cutter.
- **EMI button (book icon) in the clipboard (EMI).** Same, for all open colony requests shown in the clipboard (respects the "!" important-only filter). Equal items are added up; requests that accept several items cycle through them.

### Architect's Cutter (since 0.2.0; with JEI since 0.4.1)

- **"+" fills the cutter.** Open an Architect's Cutter recipe from EMI or JEI while the cutter is open and press **+**: the mod picks the right group and shape in the cutter and moves the blocks from your inventory into its slots. Shift + **+** moves full stacks. In creative, missing blocks are given to you. In JEI, Domum Ornamentum shows one recipe per shape with every possible block cycling in each slot, so **+** uses the block shown at that moment if you have it, otherwise the first matching block from your inventory; for the exact blocks of a needed block, use the panel below.
- **"Colony needs" panel.** A panel next to the cutter lists the Domum Ornamentum blocks your builders are still missing (from the closest colony), plus the colony's open requests, with the missing amount. Works with EMI and JEI. Click a block to fill the cutter for it, Shift-click for full stacks, scroll to page through the list.
- **"EMI" button at the cutter.** Reopens the last builder or clipboard list in the EMI recipe tree on top of the cutter. Left-click or R on a Domum Ornamentum block in the tree shows its cutter recipe with the **+** button.
- Only blocks that have an Architect's Cutter recipe get one; other textured blocks (for example the MineColonies rack) are left out.

### Teaching crafters (since 0.3.0)

- **"Needed by builders" (calendar button).** In a crafter's recipe teaching windows (crafting grid, furnace, and the stonemason's Domum Ornamentum window) the calendar button lists what your builders still need that this crafter could learn, but nobody in the colony knows yet — with the amount and the builders' names (plus the colony's open requests, as in the clipboard, marked "From the clipboard list"). Teach it before the builder gets there and stops to wait. For Domum Ornamentum, **Select** fills the inputs; for crafting and smelting, **Select** opens the recipe in EMI or JEI.
- **Open requests, filtered.** MineColonies' own "open requests" button in the teaching windows only shows up with JEI and lists every request in the clipboard. The mod puts its own button in the same place (with EMI or JEI): only what this crafter can learn here and doesn't know yet, including tool and armor requests at the blacksmith. **Select** opens the recipes in EMI or JEI.
- **"+" teaches the recipe (EMI).** With JEI, MineColonies does this itself. In a teaching window, **+** on an EMI crafting or smelting recipe fills the teaching grid. Nothing is taken from your inventory: the grid only holds samples. In survival you need the items in your inventory (since 0.3.1); in creative, or with the `teachWithoutItems` option (in `config/colonyemi-client.toml`; Forge 1.20.1 has no in-game config screen), it works without them.
- Buttons with nothing to show say so in their tooltip ("No requests") instead of doing nothing.

## Installation

1. Install Forge 47.4 or newer for Minecraft 1.20.1.
2. Install **MineColonies** (tested with 1.20.1-1.1.1323) and **EMI** (tested with 1.1.24+1.20.1) **or JEI** (built against the JEI 15.2 API, tested with 15.75; recent JEI versions also need **MezzConfig**). MineColonies also needs **BlockUI** and **Domum Ornamentum**, which this mod uses too (tested with BlockUI 1.20.1-1.0.194 and Domum Ornamentum 1.20.1-1.0.304); they are usually installed together with MineColonies.
3. Put the Colony Recipe Bridge jar (`colonyemi-…+1.20.1.jar`, the file name stays the same as before the rename) into the `mods` folder. **Client only**, not needed on the server.

Replaces "Minecolonies EMI Integration"; don't use both at once.

## How it works

- No mixins. EMI is told which item is under the cursor in MineColonies (BlockUI) windows; R / U are handled by the mod because EMI and JEI only listen for keys in inventory screens. With JEI the mod reads JEI's key bindings and opens JEI's recipe screen through its API.
- The EMI buttons are added to the open MineColonies windows from code; the windows themselves are not replaced.
- To read the builder's resource list and the clipboard requests the mod uses reflection on a few MineColonies GUI classes. A MineColonies update may break the buttons; R / U would keep working. If a MineColonies, EMI or JEI class the mod relies on changes, that one feature turns itself off with an error in the log instead of crashing the game.
- The recipe tree is opened through EMI's internal API. If that changes, the button falls back to showing the list as a single EMI recipe.
- The cutter is filled with ordinary player clicks (and the cutter's own buttons), so nothing is needed on the server. In inventory screens, including the cutter itself, EMI takes the R key before the mod does, which is why the cutter has its own panel and button.
- Clicks in the EMI recipe tree are read through EMI's internal tree screen; if that changes, the tree simply behaves as in plain EMI.
- With JEI, MineColonies' own "open requests" button in the teaching windows is hidden and replaced with the mod's (same place, same list window, filtered).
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

GPL-3.0. Colony Recipe Bridge is an unofficial addon and is not affiliated with the MineColonies, Domum Ornamentum, EMI or JEI teams.

The EMI button texture (`textures/gui/button_emi*.png`) is MineColonies' mini button (`builder_button_mini.png`, GPL-3.0, by the MineColonies team) with a book icon drawn on top. The "Needed by builders" button (`textures/gui/button_needs*.png`) is MineColonies' list button (`citizen/detail_button.png`) with a calendar drawn instead of the list, and its window (`gui/do_needs.xml`) copies the layout of MineColonies' "Open requests" window.
