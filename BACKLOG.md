# Backlog

Things planned or postponed. Nothing here is urgent. Released: v0.2.1 (tested in-game).

## Small fixes (from the 0.2.1 review)
- [ ] Recipe id for cutter recipes: build it with `ItemStack.hashItemAndComponents`.
- [ ] `CutterFillHandler.move`: check the slot's `mayPlace` before moving a block.
- [ ] Remove dead code: `DomumCutterRecipe.isLoaded()`.
- [ ] `NeedsPanel.current` is a static field — keep the panel on the screen instead of in global state.

## Process
- [x] GitHub Action `release.yml`: a `v*` tag uploads the jar to CurseForge and creates a GitHub release (needs `changelog/<version>.md`).

## Later
- [ ] Ports to other Minecraft / MineColonies versions.
