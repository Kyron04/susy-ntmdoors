# Recipe configuration

The `ntmdoors-recipes` section of `config/NTM Doors/ntmdoors.cfg` lets pack authors
enable or disable the mod's crafting recipes by category. Every key defaults to
`true`, so an untouched config preserves the normal recipes. Values are read once
during pre-init; changing the file requires a game restart. Older root-level
`config/ntmdoors-recipes.cfg` files are migrated into the combined file on first
launch.

The dotted paths below are relative to the `ntmdoors-recipes` section (under its
nested `recipes` block). Recipes are registered on both the client and the server.
Set the same values on both sides, or ship the file with the pack, so the recipe
book and JEI match what the server accepts.

| Key | Default | Controls |
|---|---|---|
| `recipes.All` | `true` | Master switch. When false, no NTM Doors recipe is registered. |
| `recipes.Doors` | `true` | Base normal door recipes. When false, no door recipe is registered, including the locked and security upgrades. |
| `recipes.DoorUpgrades` | `true` | Nested locked and security door recipes. When false, only the normal door recipes are registered. Requires `Doors=true`. |
| `recipes.Devices` | `true` | Keypads, keycard scanners, keycard programmers, safes, Redstone Gates, speakers and motion sensors. |
| `recipes.Monitors` | `true` | Monitor desks, decorative desks and monitor-only blocks. |
| `recipes.Components` | `true` | ID Chips, Monitor Screens, Uncased USBs, Circuit Boards, Card Readers and RFID Chips. |
| `recipes.CardsAndKeys` | `true` | RFID cards, operator and biometric cards, relay keys, the Keycard Holder, the Documents Folder, the Safe Binding Key and the Terminal Backup Key. |
| `recipes.Tools` | `true` | The Screwdriver, Thermite Charge and Redstone Monocle. |
| `recipes.Concrete` | `true` | Concrete cubes, slabs and stairs. |

## How the switches combine

- `All=false` disables every recipe, regardless of the other keys.
- `Doors=false` disables every door recipe, including the upgrades.
- `Doors=true` and `DoorUpgrades=false` keeps the normal door recipes and
  removes only the locked and security upgrade recipes.
- The remaining categories are independent. Disabling `Components` removes the
  component recipes themselves; it does not remove recipes in other categories
  that use those components, so a pack can supply its own components.

## Examples

Normal doors only, with no locked or security upgrades:

```ini
ntmdoors-recipes {
    recipes {
        B:All=true
        B:Doors=true
        B:DoorUpgrades=false
        B:Devices=true
        B:Monitors=true
        B:Components=true
        B:CardsAndKeys=true
        B:Tools=true
        B:Concrete=true
    }
}
```

No NTM Doors recipes at all:

```ini
ntmdoors-recipes {
    recipes {
        B:All=false
    }
}
```

The `ntmdoors` section of the same combined file holds the Security Shroud tuning.
