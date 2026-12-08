# Backlog

Things planned or postponed. Nothing here is urgent. Released: v0.4.1 (1.21.1) and v0.4.1+1.20.1.

## Known issues
- [ ] Open requests at the carpenter: an "any shovel" request still shows every shovel in its row, though the carpenter can only learn the wooden one. Since 0.4.1 `RequestsButton.showLearnableIcons` wraps the window's row provider to show only learnable items, but in game it has no effect yet (seen on 1.20.1 with JEI, 08.12). Harmless; Select already opens only the learnable recipes.

## Small fixes (from the 0.2.1 review)
- [ ] Recipe id for cutter recipes: build it with `ItemStack.hashItemAndComponents`.
- [ ] `CutterFillHandler.move`: check the slot's `mayPlace` before moving a block.
- [ ] Remove dead code: `DomumCutterRecipe.isLoaded()`.
- [ ] `NeedsPanel.current` is a static field — keep the panel on the screen instead of in global state.

## Done in 0.3.0 (tested in-game 01.12)
- [x] EMI buttons with nothing to show: the tooltip says "No requests" and the click does nothing (no toast or overlay text).
- [x] Stonemason's Domum Ornamentum recipe window: "Needed by builders" (calendar button) — DO blocks from the builders' resource lists with no recipe in the colony yet; "Select" fills the inputs. Same look as MineColonies' "Open requests".
- [x] Crafter recipe windows (crafting, furnace): requests button works without JEI and opens recipes in EMI; only requests this crafter can learn.
- [x] Crafter recipe windows: "Needed by builders" calendar too (items this crafter can learn and nobody in the colony knows yet).
- [x] EMI "+" fills the teaching grid without items (like MineColonies' JEI transfer).
- [x] A recipe taught a moment ago disappears from "Needed by builders" at once.
- [x] Our vanilla buttons light up only under the mouse (no stuck blue after a click).

## For 0.3.1
- [x] (01.12, from playing) "Open requests" in a teaching window listed items this crafter already has a recipe for (e.g. planks at the carpenter) — now only what it could still learn. Committed e451979, tested in-game 01.12.

## Process
- [x] GitHub Action `release.yml`: a `v*` tag uploads the jar to CurseForge and creates a GitHub release (needs `changelog/<version>.md`).

## Later
- [ ] Ports to other Minecraft / MineColonies versions.
- [ ] (01.12, from playing) MineColonies' own request list in the DO cutter's recipe window keeps a request after the recipe is learned. Not our list; fixing it would need a mixin into MineColonies (not allowed for addons). Maybe report upstream.
