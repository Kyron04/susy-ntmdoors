# UHPC configuration

Developer tuning for Ultra High Performance Concrete and the decorative UHPC Panel lives in the
`ntmdoors-uhpc` section of `config/NTM Doors/ntmdoors.cfg`. Values are applied when the blocks are
constructed during startup, so changes require a game restart. Both blocks remain creative-only
and have no crafting recipes.

## Defaults

The dotted paths below are relative to the top-level `ntmdoors-uhpc` section.

| Category / key | Default | Meaning |
|---|---:|---|
| `hard.hardness` | `216000.0` | Block hardness reported to Forge and other mods. Does not set the player mining time; that is `hard.breakTimeTicks`. |
| `hard.resistance` | `20.0` | Base explosion resistance. Every explosion except the allowed ICBM nuclear/antimatter/red matter cases is still fully resisted. |
| `hard.breachResistance` | `12.0` | Resistance offered to allowed ICBM nuclear and antimatter blasts. Lower values let those blasts breach more blocks. |
| `hard.harvestLevel` | `2` | Pickaxe harvest level required to harvest the block. |
| `hard.breakTimeTicks` | `216000` | Ticks of continuous mining needed to break the block with any tool. `216000` = 3 real hours at 20 ticks per second. |
| `panel.hardness` | `1.8` | Decorative UHPC Panel block hardness. Default matches vanilla concrete. |
| `panel.resistance` | `9.0` | Decorative UHPC Panel explosion resistance. Default matches vanilla concrete. |

The hard block still uses the `GBU-57 not included` tooltip and the iron material report for ICBM
terrain-beam compatibility. The soft UHPC Panel keeps its normal vanilla-style breaking and
explosion behavior and still converts from hard UHPC through the Spatial Disrupter.
