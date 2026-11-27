# Colony EMI Bridge

A client-side addon that connects [EMI](https://modrinth.com/mod/emi) to [MineColonies](https://github.com/ldtteam/minecolonies) windows (NeoForge, Minecraft 1.21.1).

MineColonies windows (clipboard, request lists, hut windows) are not normal inventory screens, so EMI can't see the items in them. This mod fixes that and adds a few shortcuts for planning what your colony needs.

## Features

- **R / U in MineColonies windows.** Hover an item in the clipboard, a request list, the builder's resource list or any hut window and press R (recipes) or U (uses), just like in your inventory. Uses your EMI key bindings. When you close EMI you return to the MineColonies window you came from.
- **Domum Ornamentum blocks.** Pressing R on a Domum Ornamentum block shows an Architect's Cutter recipe for that exact block: which blocks to put in the cutter to get these textures. Blocks with no texture chosen show every block that fits.
- **"EMI" button in the builder's resources.** In the builder's resource list (and the Resources tab of the builder's hut) the button collects everything the builder is still missing and opens it in the EMI recipe tree, so you can see what to craft and from what. Domum Ornamentum blocks in the tree are resolved through the Architect's Cutter.
- **"EMI" button in the clipboard.** Same, for all open colony requests shown in the clipboard (respects the "!" important-only filter). Equal items are added up; requests that accept several items cycle through them.

## Installation

1. Install NeoForge for Minecraft 1.21.1.
2. Install **MineColonies** (tested with 1.1.1349 for 1.21.1) and **EMI** (tested with 1.1.24).
3. Put the Colony EMI Bridge jar into the `mods` folder. **Client only**, not needed on the server.

Replaces "Minecolonies EMI Integration"; don't use both at once.

## How it works

- No mixins. EMI is told which item is under the cursor in MineColonies (BlockUI) windows; R / U are handled by the mod because EMI only listens for keys in inventory screens.
- The EMI buttons are added to the open MineColonies windows from code; the windows themselves are not replaced.
- To read the builder's resource list and the clipboard requests the mod uses reflection on a few MineColonies GUI classes. A MineColonies update may break the buttons; R / U would keep working.
- The recipe tree is opened through EMI's internal API. If that changes, the button falls back to showing the list as a single EMI recipe.

## Building from source

Requires JDK 21.

```
./gradlew build
```

The jar appears in `build/libs/`. `./gradlew runClient` starts a development client.

## About AI use

**This project contains AI-generated content.** Most of the source code was written with the help of an AI assistant (Claude), under my direction: I came up with the idea, decided what goes in and tested every feature in my own MineColonies modpack.

## License

GPL-3.0. Colony EMI Bridge is an unofficial addon and is not affiliated with the MineColonies, Domum Ornamentum or EMI teams.
