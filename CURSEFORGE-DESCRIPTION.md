# NTM Doors

**HBM's doors, without the rest of the mod.**

NTM Doors is a standalone Forge 1.12.2 port of the multiblock door system, security equipment and concrete building set from HBM's Nuclear Tech Mod. No NTM installation is required. Chisel 1.12.2-1.0.2.45 and its client-side companion CTM 1.12.2-1.0.2.31 are required. Every model, texture and sound is bundled.

**Current version: 1.0.101 Pre Release**

**Official CurseForge jar:** `ntmdoors-1.0.101.jar`. Higher version numbers seen in project
material (for example `1.0.102` through `1.0.111` in the changelog, development jars or source-art
notes) are from internal development testing and iterations. They are not official CurseForge
jars; all of their changes are included in this official 1.0.101 release.

## 39 multiblock doors

- **Vault-Tec Blast Door** — 5x5 rolling gear door
- **Sliding Blast Door** — 7x4 double-panel blast door
- **Roller Blast Door** — 1x7 roller shutter
- **Blast Shutter** — 3x3 vertical steel shutter
- **Secure Access Door** — 5x5 rising security door
- **Fire Door** — 4x3 roller/fire door
- **QE Sliding Door** — 2x2 double panel
- **QE Sliding Door (3x3)** — 3x3 scaled version of the QE sliding door; default and white skins
- **QE Sliding Door, 1x2 Column** — single-column version
- **QE Containment Door** — 3x3 rising shield
- **Sliding Seal Door** — 1x2 pocket door
- **Round Airlock Door** — 4x4 split iris
- **Cargo Door** — 3x3 two-stage lift
- **Large Vehicle Door** — 7x6 split vehicle door
- **Bank Vault Door** — 5x5 rail-borne circular vault door with a 4.5-block leaf and a fixed 3x3 passage
- **Water Door** — 3x3 swinging watertight door
- **Silo Hatch** — 5x5 tilting hatch
- **Large Silo Hatch** — 7x7 tilting hatch
- **Transition Seal** — huge keyframed 24-second sequence
- **Test Door** — 3x3 red/white containment door
- **Office Door 1** — 1x2 metal office door with straight front/back levers
- **Office Door 2** — 1x2 red painted office door with a wire-glass window
- **Office Door 3** — 1x2 brown wood office door with straight levers
- **Office Door 1/2/3 (Double)** — 2x2 mirrored-leaf versions of each office door
- **Office Door 1/2/3 (3x3)** - 3x3 scaled double versions with a two-cell-deep front footprint
- **Porthole Window Door** - 1x2 handleless dark grey leaf with a circular steel-ring porthole (six hex bolts, dark glass), a light grey lower kick plate and two outer-edge hinges, in the office-door frame
- **Porthole Window Door (Double)** - 2x2 double version with two mirrored porthole leaves
- **Porthole Window Door (Double 3 by 3)** - 3x3 scaled double version with a two-cell-deep front footprint
- **Hangar Door** - 27x14 grey portal-frame hangar with a 25x12 opening and six light warm-grey ribbed leaves (three per side, 2x2 grid each): fixed outer pair, middle pair sliding one leaf width and centre pair two leaf widths inside the frame on three depth tracks, centre pair first then middle pair (reversed on close); normal/locked/security forms, no recipe yet
- **Shroud Tech Artificial Gateway** — 3x3x1 portal gateway with lowering injectors, energy ring activation and Project Stasis transit
- **Hidden Door** — 1x2x1 hinged frame door whose front halves take on the texture of a placed block
- **Barred Gate** — 1x2x1 swinging barred gate with a solid side plate, keyhole and hinge barrels
- **Chain Link Fence Gate** — 1x2x1 swinging chain-link gate; adjacent gates link into rows and mirrored double doors
- **3 by 1 Chain Link Fence Gate** — 3-tall chain-link swing gate; adjacent gates link into rows and mirrored double doors
- **Vent** — 1x1x1 grey metal vent hatch placeable on walls, floors and ceilings (click a wall face, a block's top face or its underside); flat-grey seven-louver grille in a dark matte housing, swinging 90° outward within its cell; short non-motor Water Door lever startup cue on open and close; tooltip `Pretty sus`
- **Deco Vent** — separate static, hinge-free single-block version of the Vent (no hinge knuckles or barrels, no moving parts); mounts on walls, floors and ceilings and sits at the bottom of the creative tab

Every door:

- places in one click, faces the player, and is removed as a single structure
- animates every moving part with the original HBM timings and sounds
- has state-dependent collision and selection boxes — walk through when open, click-through gaps
- responds to redstone from any cell (edge-triggered) and right-click
- is also registered as a redstone-only `<door>_locked` twin for adventure maps
- has a `<door>_security` variant (all thirty-nine doors, including both silo hatches, the Test Door, the Bank Vault Door, the Shroud Tech Artificial Gateway, the Hidden Door, the Barred Gate, both Chain Link Fence Gates, the Vent, the 3x3 QE Sliding Door, the office-door family, the Porthole Window Door family and the Hangar Door) that by default only a keycard scanner or the Creative Keycard can open
- security doors record the player who placed them as their owner; the owner can sneak + right-click with the Redstone Monocle to allow redstone and Redstone Gate links. Older security doors without an owner cannot be enabled until replaced
- security doors take three real hours of continuous mining with any tool and resist explosions; normal and locked doors keep their original break times

## Crafting

29 of the 39 doors have normal, locked and security recipes (the Hidden Door, Barred Gate, Chain
Link Fence Gate, 3 by 1 Chain Link Fence Gate, Vent, Deco Vent, QE Sliding Door 3x3, Porthole
Window Doors, Hangar Door, Razor Wire and Safety Signs have no recipes yet). Locked variants add
two redstone; security variants add two ID Chips. Office-door variants use full shaped recipes;
industrial and large-door upgrades are shapeless.

Pack authors can enable or disable recipe categories in the `ntmdoors-recipes` section of
`config/NTM Doors/ntmdoors.cfg`: `All`, `Doors`, `DoorUpgrades`, `Devices`, `Monitors`,
`Components`, `CardsAndKeys`, `Tools` and `Concrete`. Every category defaults to enabled.

- **Office doors** — every single, 2x2 double and 3x3 form. Office Doors 1 and 3 use a wood-plank
  frame around a vanilla iron or wooden door; Office Door 2 uses a red concrete frame around a
  vanilla iron door.
- **Industrial doors** — the Blast Shutter, Water Door, Sliding Seal, Cargo Door and the 2x2 QE
  Sliding Door plus its 1x2 Column use vanilla iron-door cores with iron bars, ingots, glass, iron
  blocks and pistons.
- **Large doors** — the Vault Door, Bank Vault Door, Sliding Blast Door, Fire Door, Secure Access
  Door, Round Airlock Door, both Silo Hatches, Large Vehicle Door, QE Containment, Blast Door,
  Transition Seal and Test Door. Most use vanilla iron-door cores; both Silo Hatches use iron
  blocks with an empty center (the smaller hatch also uses iron bars), and the Fire Door uses iron
  ingots instead of glass.
- The six crafting components, craftable keycards, craftable utility keys, Keycard Holder,
  Documents Folder, security machines, monitor desks, decorative desks, monitor-only blocks and the
  Shroud Tech Artificial Gateway also have recipes.
- The Emancipation Grill and its horizontal variant, the four Security Shroud pieces, the Wraith
  armor set, the three Barred Fence blocks, all 27 Chain Link Fence blocks (including junctions),
  the three Black Mesa Approved Armor Cage pieces, the Deco Vent, Razor Wire, Safety Signs, the
  Energy Gate, Energy Relay Key and Energy Monocle are creative-only and have no crafting recipes.
  The Keycard
  Reverse Engineering Station also has no recipe yet.

## Keypad

A wall-mounted code panel that binds to the door it touches:

- 1–6 digit codes, physical buttons, LCD prompts, leading zeros preserved
- a second keypad on the same door shares its code; placing one next to an already-bound door auto-syncs and shows purple `Code synced`
- the binding stays on the door if the keypad is broken, until the door itself is destroyed
- `R` closes an open door when the pad's code matches the door
- screwdriver reset: confirm, enter the current code, and the door plus all linked pads are cleared
- sneak + screwdriver cycles binding modes while the pad is unused:
  - **Distance** — link one closed door within 32 blocks
  - **Multi** — link up to 9 doors, adjacent or remote, all on one shared code
- after linking, `Confirm Door Bounding?` is shown and `E` accepts; the pad then shows `Input code` / `Input multi code`
- once a pad has a code or any link, its mode is locked and the screwdriver can only reset it
- keypads have a separate GUI security code in addition to the normal door code
- Redstone Relay Key: normal right-click starts/finishes a wireless gate-binding session
- Redstone Relay Key: sneak + right-click opens a security-code screen, then a two-page keypad screen. Page one sets the first door code; page two has `On fail` / `On success` gate outputs plus `Reset Code`, `Override Door Locks` and `Force Close`
- keypads record the placer as owner: only the owner can open the security-code screen, start/finish the pad's gate binding, or reset/rebind with the screwdriver; anyone can still type door codes on the pad. Replacement keypads inherit the stored owner from the door/cage; legacy ownerless pads stay unrestricted, and remote terminal access is unchanged

Keypads can bind and drive locked doors. Security doors stay off limits, and a door is never driven by both a keypad and a scanner.

Screwdriver + sneak + right-click cycles door skins:

- **Vault-Tec** — seven plate/label combinations
- **Secure Access** — nine: red, yellow, green, blue, grey, black with white text, HBM yellow, white with black text, orange with white text
- **Sliding Seal** — six: default, clean, trefoil, plain white, plain red, plain grey (the plain skins have no markings)
- **Fire Door** — five: default, black, orange, yellow, trefoil
- **Round Airlock** — four: worn, clean, green, space, all keeping the grey concrete frame
- **Sliding Blast** — three: default, black, grey
- **QE Sliding Door / Column / 3x3** — default and white
- **QE Containment** - plain, trefoil, yellow trefoil
- **Water Door** - default and clean
- **Office Door 1** - original plus dark blue, olive, taupe and black
- **Office Door 2** - original plus dark red, charcoal, green, yellow, light grey and black
- **Office Door 3** - original plus light grey, red, blue and black

## Keycard access control

- **Keycard Scanner** — wall-mounted reader with an LCD, security stripe and green/yellow/red lenses. Bind up to nine closed doors within 32 blocks using the screwdriver; bound doors close again after ten seconds. Cards only open a scanner when they carry one of its assigned private keys, and the Creative Keycard opens everything. The placer is recorded as owner: only the owner can bind with the screwdriver, binding another player's security door or armor cage is refused, and a new scanner placed next to an established scanner-controlled door/cage setup joins it and takes the original owner. Operator Keycard screens, remote terminal access and legacy ownerless setups are unchanged.
- **Keycard Programmer** - desk console with a card slot, live screen and three GUI pages. Bind Relay Keys to Operator Keycards and RFID cards, restyle a card from the six-column, four-row card-style palette of every non-privileged, non-biometric card style on page two (the remaining styles scroll), and run the Legacy Backup Programmer with its five-stage progress bar.
- **Keycard Reverse Engineering Station** - a desk console reusing the Keycard Programmer model and collision box in black, without the front buttons, label or lit indicator, with a black screen showing a green Closedsecurity public relations message and the tooltip `The main counter security option for bypassing security`. Put an Extraction Relay Key in the top slot and press `Upload` to copy its private keys into a persistent scrolling list; choose a key and press `Bind` to write it onto a blank plain Relay Key in the lower slot as `Engineered <name>` with the original serial. No crafting recipe yet.
- **Extraction Relay Key** - a purple relay key (not listed by the Undefined Relay Key picker). Sneak right-clicking a Keycard Scanner, Motion Sensor, Cognitive Dampener or Emancipation Grill with assigned private keys removes the key for a 30-second countdown; stay within 6 blocks and the key returns carrying the device's private-key NBT. Empty devices refuse, and leaving range or losing the device returns the key unchanged; logout, death and duplicate jobs are handled safely. It plays the button click on start, the Programmer backup bell loop during the countdown, the success chime on completion and the cancel chime when interrupted.
- **RFID cards** - blank plus red, violet, green, blue, black, orange and yellow variants, plus Yellow, Blue and Red UAC cards and the O5 Keycard.
- **Themed keycards** — Keycard with Blue Marking, Labyrinth, Engine Room, Terminal, Terragroup Labs Access, Aperture Science, Void and IDEA.
- **Operator Keycard** - aimed at a bound scanner, opens its security code screen; aimed at a Redstone Gate, opens its settings screen. The Biometric Operator Keycard does the same. Elsewhere it shows its private keys.
- **Creative Keycard** - tooltip `Override EVERYTHING`. Bypasses card checks on bound doors, opens every scanner, opens both safes, and sneak + right-clicking a scanner opens its full console without a code or bound doors. It also opens the Redstone Gate screen and the Emancipation Grill console.
- **KYN's Keycard** - a purple-named themed Creative Keycard with the tooltip `Your favorite security propagandist`. It uses the Creative Keycard's bypass, console and viewer logic one-to-one.
- **Relay Key and Biometric Relay Key** — create named private keys; the biometric version captures the holder's identity instead.
- **Undefined Relay Key** - a grey programming key. Sneak + right-click opens a picker for the seven relay keys, including the Emancipation Relay Key, plus the Safe Binding, Terminal Backup and Breaker Relay Keys; choosing one replaces the held key with a fresh blank key of that type. The Extraction Relay Key is not listed in the picker. Crafted from a Circuit Board, an Uncased USB and an ID Chip.
- **Breaker Relay Key** - an orange relay key. Sneak + right-click a security door, safe or armor cage to open a confirmation screen; confirming breaks it instantly. Ownerless security doors and cages can be broken by anyone with the key; an owned security door, cage or safe is restricted to its recorded owner. Security doors and cages drop their item, and safes drop their safe item plus every stored stack even when Void on Destroy is enabled. Code and biometric safes record their placer as owner; legacy ownerless safes refuse the key.
- **Biometric Keycard and Biometric Operator Keycard** — carry an identity, show the owner in the tooltip, and work with the scanner's Match biometric holder option. The Operator version also lists its stored private keys in the tooltip.
- **Keycard Holder** - carried case with two 4x4 grids: 16 keycards and 16 relay/utility keys. It has its own NBT storage, separate keycard and relay-key ghost icons, and shift-click transfer. The tooltip also notes `Also holds Relay Keys`.
- **Keycard Viewer** — sneak-right-click a card to read every private key stored on it.
- **SCP access cards** - SCP Level 0–5 clearance cards, plus the Googa security keycard with its gold name and `Security is goog` tooltip.
- **O5 Keycard** - a black card using the supplied sprite, with the tooltip `For the 13 most powerful beings in the Foundation`. It uses the same private-key storage, viewer, holder, scanner and programmer-palette behaviour as the other RFID cards.
- **Level 1–12 Access Keycards** — numbered cards that can be programmed and used like normal RFID cards, available from the programmer's card palette.
- **Developer Keycard** — a gold-named pack-development card that behaves like a normal RFID card but displays stored private keys and biometric IDs as Unknown. Excluded from the programmer's card palette.

### Scanner security code and assignment

- Security code screen: set a 1–6 digit code with one entry; later visits repeat it. Correct and wrong codes show `SUCCESS!!!` / `FAILED!!!` cards.
- Key assignment screen: `ASSIGNED KEYS` on the left, `NON-ASSIGNED KEYS` from the held Operator Keycard on the right, with click-to-move rows and wheel scrolling.
- Options: Match biometric holder, Lockdown mode, Lockout mode, Ignore private keys, Ignore biometric IDs, Override door locks, Force close and Reset security code.
- Lockdown closes every bound door and refuses cards, codes, keypads and redstone until it is lifted.
- Lockout shuts the reader for five minutes after three bad cards or codes; the Biometric Operator Keycard can still reach the code screen.
- Scanner audio: button3 on insert/success, button8 on denial and a looping bell1 while scanning.

## Safes

- **Code Safe** - a 1x1x1 steel safe with a keypad. The first accepted 1-6 digit code becomes its code; later entries must match. There is no owner restriction on opening, so anyone who knows the code can open it; the placer is recorded for the Breaker Relay Key. A correct code shows the `SUCCESS!!!` card and then opens a 27-slot container. Safes take three real hours of continuous mining with any tool and resist explosions.
- **Biometric Safe** — the same shell and 27-slot container, opened by a bound Biometric Operator Keycard or the Creative Keycard. A newly placed safe records the placer's biometric ID, and only a card carrying that ID can open it; safes placed before this change stay unowned and accept any valid biometric card. `Match user` restricts access to the card's enrolled holder; with it off, any bound biometric operator card carrying the safe owner's ID opens the safe.
- Both safes save their contents and settings, show full item names and NBT tooltip lines in the container, and keep their slots hidden from hoppers and logistics automation.
- Each safe has a second options page:
  - Code Safe: Binding Activities, Lockout mode, Reset code and Void on destroy.
  - Biometric Safe: Match user, Binding Activities, Lockout mode and Void on destroy.
- Lockout mode stops access for five minutes after three failed codes or cards. Reset code clears the code so the next entry sets a new one.
- `Void on destroy` starts on: breaking the safe voids the safe item and everything inside it. Switching it off makes the broken safe drop its contents again.

## Monitor desks and security terminal

- **Monitor desks** — five placeable desk variants: **6 Monitor Setup** (3x3x1), **3 Monitor Setup** (3x2x1), **Dual Monitor Setup** (3x2x1), **Dual Monitor Setup (short table)** (2x2x1) and **Monitor** (2x2x1). Each places as one item, faces the player, reserves its full footprint and breaks as one structure. The upper monitor cells use a half-depth collision wall so you can stand on the front of the desk but cannot walk through the screens.
- **Desk-only blocks** — **Single Desk** (1x1), **1x2 Desk** and **1x3 Desk**. Decorative versions of the monitor desk bottom row with no monitors, terminal, password or tile entity. The 1x2 and 1x3 versions place and break as one structure.
- **Monitor-only blocks** — **Single Monitor** (1x1), **1x2 Monitor** and **1x3 Monitor**. Decorative monitor banks without desks, terminal or tile entity, using the same half-depth monitor collision as the desks. A Single Monitor is crafted from a Monitor Screen, a Circuit Board and an iron ingot; the 1x2 and 1x3 versions combine two or three Single Monitors. The 1x2 and 1x3 versions place and break as one structure.
- **Crafting components** — **ID Chip**, **Monitor Screen**, **Uncased USB**, **Circuit Board**, **Card Reader** and **RFID Chip**. Plain items used in the mod's crafting recipes.
- Every monitor cell opens the same **password-gated terminal**. The first open offers to set a per-desk password; later opens require it. Passwords are stored as SHA-256 hashes on the desk core and checked server-side; a successful check creates a short-lived session, and terminal actions sent without that session are ignored. The placer is recorded as the desk owner. Starting or confirming a Terminal Relay Key binding session on a password-protected desk prompts non-owners for the password and refuses the session without it; the owner skips only that binding prompt. Normal terminal opens still require the password for everyone, legacy ownerless/passwordless desks bind as before, and restoring a terminal backup keeps the desk owner.
- The terminal task menu lists **Security**, **Opencomputers**, **Factory**, **Display**, **Notepad** and **Terminal Backup**. Opencomputers and Factory are reserved entries; the other four are fully implemented.
- Physical monitor screens mirror the live terminal page. Each screen keeps its own page, selected Security net, tab and scroll position, so using one monitor never changes another.
- **Security nets** — named device lists stored per desk. Add, rename and delete nets, then bind doors, keypads, keycard scanners, motion sensors, Redstone Gates, speakers and Emancipation Grills with the **Terminal Relay Key**. A net page has a key slot with Bind, Rename and Unlink controls.
- Security net **Devices** tab: Open/Close buttons drive any linked door directly, even one with no scanner or keypad binding; every other device has an ON/OFF switch that disables its input, detection, output or sound. The switch state is saved on the device. Newly confirmed non-door devices start OFF.
- Security net **Events** tab: System Shutdown, System Lockdown, Trigger Alarms, Disable Keypads, Disable Scanners, Disable Sensors and Disable Redstone Gates, plus one-shot Close all doors and Open all doors. Event state is stored in the world save and stays enforced while the desk chunk is unloaded.
- Remote access: click a linked device in the terminal to open its screen while you remain at the desk. This includes the full Emancipation Grill console; the terminal session authorizes it without holding a Relay Key, and Escape returns to the same net. The session requires you to stay within reach of the desk and the device to remain in the confirmed net, and expires after ten minutes of inactivity. Keypads and scanners still ask for their security codes.
- Each physical screen renders a passive `SECURITY` status panel with net and device counts and the active event state; clicking any screen opens the terminal.
- **Display** - a per-screen wallpaper chooser with thirteen built-in images, including Generic 1-4 and Blob, and a `Terminal` tile. Only packaged images are offered; custom URLs are not supported, so a monitor never makes an outbound network request. The choice is saved on the desk.
- **Notepad** - a shared editor storing up to 16 documents of 8,192 characters each. The sidebar creates, renames and deletes documents; the paper page supports wrapped-line editing, scrolling, Save and an unsaved-changes prompt. The current document and list can stay visible on the physical monitor, and a saved wallpaper returns on the task menu. All Notepad text is drawn without the vanilla font drop shadow. The title bar has a `DARK` / `LIGHT` toggle; the theme is stored on the desk, shared by everyone using the terminal, and mirrored on the physical screen. The toggle applies immediately and the desk sync confirms it. The dark page uses `#3E434B` with white text, while the casing, sidebar and buttons keep their existing colours.
- **Terminal Backup** — the **Terminal Backup Key** stores a complete snapshot: Security nets, device bindings, event state, Notepad documents, wallpapers, saved screen pages, next IDs and the terminal password hash. `Initiate backup` copies the snapshot to a blank key with a ten-second progress bar; `Restore backup` overwrites the terminal from a key. The key is not consumed.

## Emancipation Grill

- **Emancipation Grill** — a paired security field based on the Portal 2 fizzler. The vertical item places a 1x3x1 column; the horizontal item places a 3x1x1 bar. Two units pair across an opening up to 10 blocks apart. The first unit placed owns the pair and opens the console; breaking any cell dismantles the whole grill and returns one core item.
- **Field modes** - Solid blocks unauthorized players and mobs and stops non-living entities and projectiles at the plane; Neutral renders the field but does nothing; Lethal kills unauthorized players and mobs and erases non-living entities, but leaves creative players alone; Wall blocks every detected player and mob with no clearance checks and also stops non-living entities and projectiles; Filter lets every entity pass and applies the page-five item lists. Solid, Lethal and Wall reserve the doorway against block placement.
- **Console** - six pages: keys and biometric IDs, modes and toggles, field colour (red/green/blue), five redstone event outputs, the filter lists with a `Filter Toggles` submenu, and contraband containment. The redstone page header has `REMAIN` and `TIME` pills: `REMAIN` (starts off) latches the field after a gate or sensor signal ends, and `TIME` sets the post-signal duration from 1 second to 5 minutes when it is off. Open it by sneak + right-clicking a grill you own with the Emancipation Relay Key or an Operator Keycard; a Creative Keycard also opens it without an ownership check. A Security terminal with the grill in one of its nets can open the same console remotely from the Devices tab. The terminal session supplies authorization, so no Relay Key is needed to open it; assigning keys still needs an Operator Keycard in the inventory, and starting a contraband binding session still needs a Relay Key there.
- **Filter Mode** - two 9x6 grids (54 whitelist and 54 blacklist ghost patterns). Drag from JEI/HEI to set a pattern; right-click clears one; clicking a slot does not take the held hotbar item. By default the whitelist wins and blacklisted stacks are removed. The page-five `Filter Toggles` submenu adds two mutually exclusive modes: **Isolate Whitelist** allows only whitelisted items, and **Isolate Blacklist** removes only blacklisted items. Isolate Whitelist is refused while the whitelist is empty. Players carrying an assigned key, assigned biometric ID or Creative Keycard are skipped by Filter Mode; the Ignore Private Key and Ignore Biometric ID toggles still decide which credentials count. With Contraband Containment enabled, removed stacks are inserted into the bound container; otherwise, or when the container cannot accept them, they are voided. After a scan the player sees `Contraband confiscated` when everything was stored, or `Contraband eliminated` when any part was voided.
- **Contraband Containment** - page six binds one container to the Grill. Enable the toggle, press Begin Binding Session, sneak + right-click a compatible container within 8 chunks in the same dimension, then return and sneak + right-click the original Grill to confirm. The feature only runs in Filter Mode. It uses Forge's `IItemHandler` capability, so vanilla chests, hoppers and furnaces work; safes, locked containers and automation-blocked blocks are rejected. Player inventory, armor, offhand, nested container items and mob equipment/inventories are routed to the container. Full, missing, unloaded or out-of-range containers void the remainder; loose dropped items keep the normal Filter Mode void behavior.
- **Filter scanning** — main inventory, armor and offhand; dropped item entities; mob equipment, villager inventories, horse/donkey/llama item handlers and standard mob inventories. Nested containers are scanned through Forge's item-handler capability and the standard `Items` NBT layout. Creative and spectator players are skipped.
- **Sounds** — Portal 2 fizzler start, loop and shutdown, plus a disintegration one-shot for lethal and filter voids. Three-block audible radius with an Audio toggle.
- **Ignore Items** - in Lethal mode, dropped items are stopped at the plane instead of being erased.
- **Optional JEI/HEI** - the filter overlay appears beside page five and only loads when JEI/HEI is present. Without it the console still opens, but patterns can only be cleared, not set.

## Project Stasis

- **Project Stasis** is a shared pocket void dimension (ID `1000`) with a custom black sky and drifting white streaks, no sky light, no weather and normal time. Each player owns a persistent 5x5-chunk (80x80 block) plot in a random slot on a bounded grid, with at least 1000 blocks of empty void between new plot edges. Each plot has a 16x16 quartz arrival platform and a 2x2 Void Fabric centre pad.
- **Void Fabric** is a pure-black block. The generated locked pad is unbreakable, even in creative, and blast-resistant; player-placed Void Fabric is a normal breakable block.
- Boundaries follow the current plot: crossing the 5x5-chunk edge or falling below y=0 returns the player to the plot's centre, and a visitor stays in the owner's plot. Health is preserved, active status effects are suspended on entry and restored on exit (persisted across restarts), natural healing is cancelled, hunger still runs and eating works. Mobs and dropped items behave normally. All fire and fluid placement is rejected (items, dispensers, fluid flow and sources), fire/fluid-capable dispenser items are voided, stray fire/fluid blocks are removed and fire spread is disabled. Visitors can build and interact like the owner for now.
- **Void Door** (pure black) and **Void Exit Door** (pure white) are 1x2 panels using the vanilla door's three-pixel edge geometry and facing convention. Placement requires the top face of a solid block. Both render fullbright; only the white door emits light. Stand against either broad face and right-click the black door to enter your own plot; right-click the white door inside Stasis to return to where you entered. Arrivals face away from the door, and return points survive server restarts. The transition fades to black or white, stays covered while the destination loads and fades in with no transition sounds. The white exit door is unbreakable in survival, and entering through the Shroud Gateway ensures one is placed near the plot's arrival platform. These are debug/creative doors with no opening animation yet.
- `/stasis` enters your own plot and returns you; `/stasis visit <player>` enters another player's plot. Both use the same transit path as the doors.
- The `ntmdoors-void` section of `config/NTM Doors/ntmdoors.cfg` controls the dimension-1000 overlays: F3 coordinates (`HideCoordinates`), JourneyMap minimap, waypoints and map screens, and InGameInfoXML date/light/experience/ore/weather lines (written to `config/ntmdoors/void-*.txt`). The overworld display is unchanged.

## Armor Cages

- **Black Mesa Approved Armor Cage** (`ntmdoors:black_mesa_approved_armor_cage`) — a decorative 3x3x5 multiblock (45 cells: one CORE at the bottom centre and 44 DUMMY cells) with its top tower trimmed to exactly 5 blocks tall. Collision and selection follow the round silhouette in horizontal circular bands so the footprint corners stay open.
- **Black Mesa Approved Armor Cage (Wall Mount)** (`ntmdoors:black_mesa_approved_armor_cage_wall_mount`) — a separate 3 wide x 5 high x 2 deep semicircle variant (30 cells: one CORE at the bottom-centre back row and 29 DUMMY cells). Its front geometry, stand, floor pad, front glass, lamp and core origin are unchanged so the Armor Cage Ramp docks identically. The rear closes into a flat green steel housing flush with the rear footprint face, keeping the dark-green inner liner, fixed left and right side glass panels joining the front panels to the flat back, and no rear-facing lamps or ports. It can be placed anywhere with no backing-wall requirement.
- **Armor Cage Ramp** (`ntmdoors:armor_cage_ramp`) — a separate decorative 1x2x2 multiblock (one CORE at the bottom-back cell and three DUMMY cells) with walkable staircase collision and a top docking lip that meets the cage platform rim when placed directly in front of either cage.
- Both cages are locked by default; plain right-clicks do nothing. They open and close through a screwdriver-bound keypad code (shared 9-target limit, adjacent pads sharing a code), a screwdriver-bound keycard scanner (valid scan toggles the cage and never auto-closes; keypad/scanner bindings are mutually exclusive until reset), or a Redstone Gate linked after the owner enables the cage's Redstone function with the Redstone Monocle (owner-only toggle and link; powered gate holds it open, unpowered closes; direct redstone power at the cage is not supported). Creative Keycards (including themed cards such as KYN's Keycard) override the cage lock on right-click. The placer is recorded as owner, and the Breaker Relay Key breaks an owned cage for its owner (or an ownerless cage).
- A single recessed ceiling lamp adds block light level 9 only at the centre cell above the stand. The three front glass panels slide down into the base on a slow uniform 3 s ease-in-out move and rise on the next authorized toggle, clipped at the top of the base deck; each move plays one continuous 3 s cue (`door_armor_cage_open` / `door_armor_cage_close`, edited from the Sliding Blast Door audio). While open, the baked dark wooden stand works like an armor stand (mount/swap with armor in hand, remove with an empty hand, non-armor ignored); mounted armor renders through vanilla armor-stand layers, syncs and drops on dismantle. Closed cages refuse the interaction, and closing is refused while a living entity stands inside.
- All three pieces have no recipe or GUI. In the creative tab the full cage sits next to the Emancipation Grills, the wall mount directly after it, and the ramp stays last.

## Fences and gates

- **Barred Gate** (`ntmdoors:barred_gate`) — a 1x2x1 swinging barred door with a thin near-black leaf, 1 px perimeter frame, 4x4 bar lattice, solid right-side plate with four bolts and a recessed keyhole, and two left-side hinge barrels. The leaf swings 90 degrees inward on its left hinge axis with the shared `door_barred_gate` cue at open start and close end. Normal, locked and security forms; no recipe yet.
- **Barred Fence set** (`ntmdoors:barred_fence`, `ntmdoors:barred_fence_inner_corner`, `ntmdoors:barred_fence_outer_corner`) — three static 1x2 barred fence blocks sharing the Barred Gate's frame and lattice with hinges and plate removed. They place as one column, rotate four ways and have thin collision matching the bars. Creative-only, no recipes yet.
- **Chain Link Fence Gate** (`ntmdoors:chain_link_fence_gate`) and **3 by 1 Chain Link Fence Gate** (`ntmdoors:chain_link_fence_gate_3x1`) — swinging gates with a round tubular dark silver steel frame, flat inner tension bars, fine woven diamond chain-link lattice with knuckle loops and left-side hinge barrels. The 1x2x1 gate has a round middle crossbar; the 1-wide, 3-tall gate has two crossbars and three hinge barrels. Both spin 90 degrees inward with 30-tick timing and play the shared short chain-link rattle cue `door_chain_link_gate` at open start and close end (trimmed from the Portal 2 public sound library, a third-party Valve asset). Both have normal, locked and security forms; no recipes yet.
- Adjacent Chain Link Fence Gates or 3 by 1 Chain Link Fence Gates of the same facing and form link into one row and open and close together. Rows pair from one end into mirrored double doors with outer-edge hinges so leaves meet and swing inward from the middle; an odd leftover keeps its normal hinge. Hand clicks, redstone and system requests move the whole linked row.
- **Chain Link Fence set** — 27 static pieces matching the gate's dark silver frame and woven diamond lattice: the 1x2 base column, inner corner and outer corner; left/right diagonal-beam columns; 1 by 2 wide panels, beams and inner/outer corners; 2x2 panels and beams; 3x3 panels, beams and inner/outer corners; 3 by 1 panels and beams; and T/four-way junctions at the 1 by 2, column and 3x3 heights. Each places its full panel or column in one click, rotates four ways with the player, and has thin per-cell collision and selection. They register after every older block and item; no connectivity, redstone, door or crafting logic is added and the static fences have no recipes yet. All 27 items are listed in the creative tab.

## Energy system

Optional and **disabled by default** in the `ntmdoors-energy` section of
`config/NTM Doors/ntmdoors.cfg` with live config reload, so packs without GregTech keep the
original behavior.

- **Energy Gate** (`ntmdoors:energy_gate`) — accepts GregTech CEu EU through an optional
  `IEnergyContainer` capability and Forge Energy (FE/RF) on any face at 4 FE/RF per EU. It has an
  internal buffer, accepts whole higher-voltage and multi-amp GT packets, never outputs through
  cables or pipes, and wirelessly sends energy round-robin to linked devices. Links are
  same-dimension, range-limited and capped at 16 devices by default; out-of-range or unloaded
  devices pause without losing their link.
- **Energy Relay Key** (`ntmdoors:energy_relay_key`) — sneak + right-click an Energy Gate to start
  or end a session, then sneak + right-click a Grill, Compact Cognitive Dampener, Armor Cage or
  Wall Mount to toggle its link. Existing links can be clicked off. Gates cannot link to gates;
  anyone may link or unlink.
- **Energy Monocle** (`ntmdoors:energy_monocle`) — shows only Energy Gate-to-device links in blue,
  through walls, within four chunks. It does not show energy levels; The One Probe reports buffers
  for gates and devices on its HUD.
- **Powered devices** — Emancipation Grills drain while the field is active and shut off at zero;
  Compact Cognitive Dampeners drain only while a player is in the bound area; Armor Cages and Wall
  Mounts keep working at zero energy and charge Security Shroud armor on the stand or worn inside.
  With `energy.AcceptThirdPartyArmors` enabled (default), cages also charge third-party armor using
  Forge Energy or GregTech CEu `IElectricItem` storage.
- **Security Shroud armor** — per-piece buffers; helmet and leggings drain while active, chestplate
  only under Unity, boots only when preventing a lethal fall, Unity drains all pieces constantly.
  Abilities stop at zero. Tooltips show `Energy: stored / capacity EU`. Wraith armor is unaffected.
- Tuning covers master enable, gate buffer/input/transfer, link range/limit, master device
  buffer/usage and per-device overrides (see `docs/energy.md`).

## Security Shroud

A four-piece utility armor set with custom 3D models and textures. It is creative-only and has no recipes.

- **Helmet** - conceals the wearer's name tag.
- **Chestplate** - ignores Dead Man's Hand weapons-relay bindings when interacting with bound explosives.
- **Leggings** - grant 1.5x normal movement speed.
- **Boots** - prevent a lethal fall from taking the wearer below one heart. The cap has a per-entity one-minute cooldown; falls during the cooldown deal full damage. The boots tooltip shows the cooldown.
- **Full set** - Motion Sensors and Emancipation Grills ignore the armored living entity, including players and armored mobs/enemies. The sensor skips detection and Match User events; the grill skips clearance, blocking, Lethal damage, Filter inventory scans and Match User signals.
- Each piece has 2500 durability by default. Default protection is 3/8/6/3 for 20 armor points, the vanilla cap. Item names use rare (aqua) rarity, and tooltips show durability and damage resistance.
- The `ntmdoors` section of `config/NTM Doors/ntmdoors.cfg` controls durability, protection, effect values, the fall-protection cooldown and the per-slot armor item lists. Other mods' armor can be added to those lists and mixed into a full set.

## Wraith armor

- **Wraith Helmet** (`ntmdoors:wraith_helmet`) — a creative-only helmet rendered from its own blocky OBJ model with a supplied orange-and-dark 16x16 icon and placeholder layer textures. It shares the Security Shroud material's configured durability and helmet protection (2500 durability and 3 armor points by default) and rare rarity, but has no Security Shroud tooltips, item-list enrollment or unique effects yet. No crafting recipe.
- **Wraith Chestplate** (`ntmdoors:wraith_chestplate`) — a creative-only chestplate rendered from its own blocky OBJ model (body and both arm shells) with a supplied orange-and-dark 16x16 icon and a baked 512x256 armor-layer atlas. It shares the Security Shroud material's configured durability and chestplate protection (2500 durability and 8 armor points by default) and rare rarity, but has no Security Shroud tooltips, item-list enrollment or unique effects yet. No crafting recipe.
- **Wraith Leggings** and **Wraith Boots** (`ntmdoors:wraith_leggings`, `ntmdoors:wraith_boots`) — creative-only pieces using supplied 16x16 icons and placeholder layer textures on the default vanilla armor models. They share the Security Shroud material's configured durability and protection (2500 durability and 6/3 armor points by default) and rare rarity, with no Security Shroud tooltips, item-list enrollment or unique effects yet, and no crafting recipes.

## Cognitive Dampener

- **Cognitive Dampener** - a light-grey speaker cabinet. While a player is in its chunk it refreshes Blindness, Slowness, Mining Fatigue, Nausea, Weakness and Hunger at the maximum safe amplifier for ten seconds, so the effects fade after leaving. Creative and spectator players are unaffected. A full Security Shroud set bypasses the effects and plays the neural-protection message and confirmation chime instead.
- **Console** - the placer owns the dampener. Only the owner carrying an Operator or Biometric Operator Keycard, or a Creative Keycard, can open it. The console assigns private keys and biometric IDs from that card and carries Enabled, Match user, Ignore private keys, Ignore biometric IDs and seven status-effect toggles.
- **Chaos** - the seventh effect, off by default. While enabled and the player stays in the chunk, it starts a one-shot 2-minute countdown. At zero the player dies with `was driven mad` unless the full Security Shroud is worn. Leaving the chunk resets the countdown, and turning the dampener or Chaos off cancels it. A subtle red HUD tint shows while Chaos is active.
- Assigned keys and IDs bypass all effects, including Chaos, under the same holder rules as the Keycard Scanner.
- Survival mining cannot remove the dampener; the Breaker Relay Key can break an owned dampener, and regular explosives still destroy it.
- **Compact Cognitive Dampener** (`ntmdoors:compact_cognitive_dampener`) — the regular Dampener's 14x14 front plate as a 2-pixel-deep surface-mounted block on walls, floors and ceilings. It breaks normally. Its console, owner, assigned keys and IDs, and effect toggles match the full Dampener; page three selects a 5x5 footprint projecting up to five blocks from the mounting surface. Effects apply only while the player's model touches a selected box and fade within roughly 1.5 seconds after contact ends. A new plate starts unbound and records its placer as owner. Its compact-only **Redstone Activities** toggle (off by default, at the top of the settings page) allows a Redstone Gate session to link the plate; a powered linked gate runs the field and an unpowered gate turns it off. Links apply on a rising gate edge without a block update from the plate.
- **Cognitive Relay Key** — appears in the Undefined Relay Key picker. Right-clicking a Compact Cognitive Dampener toggles its reddish-orange bound-area projection; right-clicking a regular Cognitive Dampener, or shift + right-clicking a compact one, opens the console for its owner.
- Cognitive Dampener hazard and Amnestics feedback now stays on the action bar instead of spilling into the chat log.

## Concrete and HL Blocks

- **Concrete** - the full NTM CE set: plain, smooth, 16 dyed, Builder's Choice, concrete bricks, pillar, rebar, asbestos, Über Concrete and Moldy Debris. Cubes and slabs use metadata families; stairs stay one id per texture. Every ordinary concrete block, stair and slab uses vanilla concrete's explosion resistance, so TNT and other normal explosions break it.
- **HL Blocks** - three simple blocks and seven metadata groups: freezer, fifties, crete, duct, lab, tunnel and generic.
- **Ultra High Performance Concrete** — six grayscale shades (original plus five darker tones).
  Every variant takes three real hours of continuous mining by default, and only ICBM nuclear,
  antimatter and red matter warheads can damage it; every other explosion is fully resisted. The
  hard set carries the `GBU-57 not included` tooltip. A decorative **UHPC Panel** set shares the
  same textures with vanilla-concrete hardness, normal soft blast behavior and no tooltip.
  Developers can tune the UHPC mining time, hardness, explosion/breach resistance, harvest level
  and panel hardness/resistance in the `ntmdoors-uhpc` section of
  `config/NTM Doors/ntmdoors.cfg`.
- Concrete has recipes and flat Chisel carving groups. Concrete registers under `concrete` and `blockConcrete`; HL Blocks register under `blockhl`. HL Blocks are creative-only.
- All concrete and HL Blocks are listed in the Closedsecurity creative tab.
- Shift + scroll cycles a held concrete or HL stack through its texture family. The cycle modifier is rebindable under Controls.
- Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are required.

## Decorative blocks

- **Razor Wire** (`ntmdoors:razor_wire`) - a static, fence-top razor wire coil block: a continuous four-turn octagonal dark wire helix with bright silver two-sided razor clips and Y-shaped end supports. Adjacent same-facing blocks join into one continuous coil and hide the earlier block's outgoing end frame at the shared face. It rotates four ways horizontally with the player and has no collision box, so players can walk through it, but living entities inside are slowed like cobweb (25% walking speed and damped jumping). Its selection outline matches vanilla cactus and touching it deals 2.5 hearts (5.0 damage) with the cactus damage source, with none of the cactus block's growth, placement-support or neighbour-break rules. It is registered after the QE Sliding Door (3x3), sits at the bottom of the creative tab after the Deco Vent, and has no crafting recipe. Its model and two 16x16 textures are original procedural NTM Doors assets; Industrial Renewal was visual reference only and no Industrial Renewal files, geometry or textures are included.
- **Safety Signs** (`ntmdoors:safety_sign`) - flat, ultra-thin wall-mounted personalized ISO/ANSI-style safety signs with fixed bold signal words on the seven header signs (no icons), seven headerless colour signs, the two-line Room Identification Plaque, and a live player-written body. There is no separate 3D frame: each sign is a flat printed face. CAUTION, MANDATORY and PROHIBITED use rounded corners, a colored outer rim, a dark keyline and header strip, and a bold smooth sans-serif word over a plain body. WARNING uses its dedicated high-visibility design: a bright yellow rounded plate with a black keyline/header band, heavy yellow WARNING word and yellow body. DANGER uses a white rounded card with a thin black outline, white rim, black inner frame/header and a white-outlined red oval carrying a heavy white DANGER word with dark body text. NOTICE uses a white rounded card with the same thin black outer outline, white rim and black inner frame as the other framed signs, plus a MANDATORY-blue (#215E8F) rectangular header band inset inside the card carrying a heavy white NOTICE word and a near-white body with dark text. EMERGENCY uses its new red reference design: a red plate with a thin black outer outline, white rim, diagonal red/white caution-stripe border, heavy white EMERGENCY header word and white player text underneath. Each single printed face sits 0.0005 block off the wall (effectively flush, with a renderer depth offset). One block carries fifteen templates, also listed as separate named items: WARNING (bright yellow plate/rim/word, black keyline/header, dark body text), CAUTION (yellow body/rim, black header and keyline, yellow word, black text), DANGER (white card, black frame/header, white-outlined red oval with white DANGER word, dark body text), NOTICE (white framed card, black inner border, MANDATORY-blue #215E8F inset header with white NOTICE word, dark body text), MANDATORY (white header/keyline, blue body, white text), EMERGENCY (red plate, thin black outline, white rim, red/white caution-stripe border, heavy white word, white text), PROHIBITED (white body/rim, red header/keyline, black text), then seven headerless colour signs with no header band, word or icon, the same rounded rim/keyline frame and six body lines: BLUE (blue plate, white border and white text), YELLOW (yellow plate, black border), ORANGE (caution yellow-orange plate, black border), GREEN (green plate, white border and white text), BLACK (black plate, white border and white text), RED (red plate, white border and white text) and WHITE (white plate, black border), then the Room Identification Plaque at metadata 14: a small two-line slim plaque with a white rounded frame, #0A0A0A black interior and #FFFFFF text, its 260x112 plate centered in the transparent face and defaulting to 150% text. The plaque has seven headerless-palette colour skins — BLACK (default), BLUE, YELLOW, ORANGE, GREEN, RED and WHITE — cycled with sneak + right click of the Screwdriver and shown in the editor preview; broken signs drop the plain default item without NBT skin. Right-click opens a simple vanilla-style editor for any player: flat live preview on the left, two plain text fields on the right for the room plaque, four for header signs or six for headerless signs, Clear, Shift and Size buttons, and Cancel and Done at the bottom; there is no ownership or locking. Size cycles the sign's saved text scale (100%, 115%, 130% or 150%) and the preview/world renderer centre the used lines as a group, auto-fitting the scaled text inside the body panel so it never clips. The body holds four lines of up to 16 printable ASCII characters on header signs, six on headerless colour signs and two on the room plaque, and blank bodies are allowed. Body text uses a larger, smooth, bold Open Sans Bold glyph atlas sized to fill the body panel instead of Minecraft's pixel font (same atlas and layout in the world and editor preview), and a stronger text polygon offset keeps it visible in front of the face at long range rather than vanishing after a few metres. Signs mount wall-style on horizontal faces of solid blocks or any static chain-link fence cell (all 1x2, wide, 2x2 and 3x3 chain-link sets, at any height; fence gates are excluded), sitting flush on the fence panel, arm or rim. Clicking the top face of a solid block (or a horizontal side that cannot host a wall/fence sign) places a standing sign on a small wooden post (1x1 model pixel) in the cell above, facing the player four ways; the post top reaches 10 model pixels (0.625) so it rises a little way up behind the plate, with selection over the plate and post and collision on the thin plate plus wooden post. Seen from behind, every sign shows only a plain back face in its primary body colour instead of mirrored text, headers or player text. Signs rotate four ways; breaking one, or removing its supporting wall, fence or floor, destroys the text and drops one blank sign of the same template. Appended after Razor Wire with no crafting recipe; the flat face OBJ, 260x200 face textures, body glyph atlas/metrics and 64x64 flat icons are original procedural assets from `source-art/signage/`. Header words, body glyphs and preview captions are rasterized from Open Sans Bold, and ExtraBold for WARNING, DANGER, NOTICE and EMERGENCY (SIL OFL 1.1); the font files and license are source-art-only in `source-art/signage/fonts/`.
- **Speaker** - a 1x1x1 black-ash cabinet with a woofer, tweeter and bass reflex port. Shift-right-click (with any item other than the Redstone Relay Key, or an empty hand) opens a screen with **SETTINGS** and **REDSTONE** tabs. Settings has **Enabled**, four selectable sounds (**Air Raid**, **Facility**, **Industrial**, **EAS**), a 1-64 block range slider and a 0-100% volume slider; anyone may use it. While enabled and receiving redstone power, it loops the selected alarm until the signal or **Enabled** is removed. The sound, range, volume and enabled state are saved with the block. A normal right-click with the Redstone Relay Key starts/finishes the speaker's own wireless binding session, and starting the alarm pulses every linked Redstone Gate. A Redstone Gate or Motion Sensor can also drive the speaker directly: sneak + right-click it while that source's session is active. The **REDSTONE** tab has `Remain active` (starts off; latch the alarm until **Enabled** is switched off) and an `ACTIVATION DURATION` timer from 1 second to 5 minutes; the timer starts when the wireless signal ends and applies while `Remain active` is off.
- **Motion Sensor** - a compact 8x8x1.375 surface-mounted PIR sensor with an off-white ABS housing, charcoal bezel, ringed concentric Fresnel lens and a status light. It can be placed on floors, walls and ceilings; the clicked face becomes the lens direction. Green means idle, blue means authorized players are inside, red means an unauthorized player or mob is inside, and yellow means no area is bound or the sensor is disabled. Creative right-click cycles the light for preview. The sensor scans its configured 5x5 area, checks the cards and biometric IDs assigned to it, and drives linked Redstone Gates. It can also link doors, grills and speakers directly, without an intermediate gate. A **Motion Relay Key** opens its console for the 5x5 depth grid, player/hostile/neutral detection toggles, persist-within/persist-out-of-bounds modes, the four redstone entry events and a `PULSE` control for the event duration (1 second to 5 minutes).
- **Spatial Disrupter** - a decorative machine block with a blue/red emblem on the sides and a grey plate on the top and bottom. Tooltip: `Weakens the structural integrity of UHPC`. Right-click opens a one-action screen; activating it scans a 16x16 chunk area and turns every hard UHPC block into the soft UHPC Panel of the same shade, then consumes itself. The machine is bedrock-hard in survival and cannot be blown up or pushed; creative players can break it, and its own completed operation also removes it.
- **Thermite Charge** - a framed breaching charge that mounts flush to the clicked block or door face in any direction. Right-clicking with any item or an empty hand lights a five-second fuse with a beep countdown, smoke and flame particles (flint and steel still takes durability when used); the attached door locks its controls while burning, and breaking the charge defuses it. Detonation removes the door's moving panel and collision while leaving the static frame, permanently disabling that door; on a normal block it destroys the attached block. Charging is restricted to closed doors: office doors and blast shutters are supported when closed, while open or moving doors refuse placement. Charges can be attached from both broad faces of a door panel; the invisible clearance dummy cells in front of office doors no longer block the front side. Silo hatches, the transition seal, the roller blast door and the Vault-Tec door refuse placement. The placed block uses a 3D model, while the item form uses a flat 16x16 sprite.

## Redstone

- Normal and locked doors respond to redstone. Security doors require a keycard scanner or the Creative Keycard by default; their owner can enable redstone and gate links with the Redstone Monocle. Lockdown still blocks redstone edges.
- **Redstone Gate** - a full-cube redstone component with separate off and on textures. It starts off, turns on while it receives redstone power or a wireless pulse, and emits a full-strength signal while on. A wireless event powers it for the gate's configured duration, and another event extends the pulse. Both Operator Keycards and the Creative Keycard open its settings screen: `Stay active after signal`, `Invert operation`, and +1/+5/+10/+20 second activation duration controls with matching subtract buttons. A gate can also be the start of a relay-key session: link other gates, doors, grills, speakers and compact dampeners to its output, and they follow it on and off. Links are directional, work in the same dimension, and a gate-to-gate link that would close a feedback loop is refused. The gate drops its output before re-reading input, waits two ticks for attached redstone or red alloy wire to settle, and explicitly refreshes every adjacent block, so a wire powered by the gate cannot latch it back on. A gate turned off by a linked gate turns off its own downstream devices, and the gate ignores neighbor updates raised by its own linked devices while applying an output edge, so `Invert operation` keeps working. Turning `Invert operation` off while `Stay active after signal` is on drops the output and only re-latches on a real input.
- **Redstone Relay Key** - a red-named creative key. Sneak + right-click a safe, keycard scanner or motion sensor to start a wireless binding session, then sneak + right-click a Redstone Gate to link or unlink it. A successful link ends the session silently, so the next click starts fresh. On a keypad or speaker, a normal right-click starts/finishes the session; sneak + right-click opens the keypad screen, while the speaker uses shift-right-click for its own screen. A Motion Sensor session can link a gate, door, grill or speaker directly. Sneak + right-click a gate to start/finish a gate session, then sneak + right-click another gate, door, grill or speaker. Each successful link ends the session; start at the source again to add another target. Devices and gates can be linked many-to-many in the same dimension; breached doors refuse the link, and security doors accept it only after their owner enables Redstone access with the Monocle.
- **Redstone Monocle** - a red-named diagnostic item. While held in either hand it draws the loaded wireless links through walls: red for gate-to-gate, amber for door targets, cyan for grill targets, green for speaker targets, and blue for device-to-gate. Only links whose two endpoints are within four chunks are drawn; this is a visual limit and does not change link behaviour or range. Sneak + right-click a security door as its owner to toggle whether that door accepts redstone and gate links, or an armor cage as its owner to enable its Redstone Gate link; other players are refused.
- **Weapons Relay Key** - a red creative key. Sneak + right-click opens a mode screen: **Regular Bounding** links any explosive block to Redstone Gates (a powered gate triggers it immediately), and **Dead Man's Hand** hard-locks the explosive so anyone without the matching key sets it off by right-clicking, left-clicking, breaking it, or placing/breaking a block next to it. The key holder can mine it safely. Works with any explosive block.
- Both safes and the keycard scanner have a third **Redstone** page with a red panel tint and scrolling. Event toggles start off and pulse every linked gate for that gate's configured activation duration when enabled:
  - Code Safe: Code fail, Code success, Binding activities, Lockout.
  - Biometric Safe: Scan fail, Scan success, Match holder fail, Match holder success, Lockout.
  - Keycard Scanner: Scan fail, Scan success, Match holder fail, Match holder success, Private key fail, Private key success, Biometric fail, Biometric success, Lockout.
  - Keypad (Redstone Relay Key screen): On fail, On success.
- Safe-to-door, scanner-to-door, keypad and safe-binding links are untouched. Breaking a safe, scanner, keypad, gate or linked door clears its reciprocal wireless links.

## Safe-to-door binding

- **Safe Binding Key** — a small green USB key with a green name and a tooltip explaining its controls. An owned safe only accepts its owner or a player who has already unlocked it; legacy ownerless safes stay public.
- Sneak + right-click a safe to start or finish a binding session, then sneak + right-click closed doors within 32 blocks to link or unlink them.
- A safe can link several doors. A door belongs to at most one safe, but a door already controlled by a keypad or scanner keeps that binding; the safe link is additive and both systems remain respected.
- Both safes have a **Binding Activities** toggle, on by default. When on, the safe's lockout closes every linked door once. Turning it off prevents new binding sessions and pauses the lockout-door response without deleting existing links.
- Breaking a safe or a door clears the link.

## Documents Folder

- Carried folder item with a three-layer paper model, a full-height right page edge and a
  fully opaque 3D front face.
- Right-click opens a twenty-page editor styled as an open manila folder in the item's tan, grey and dark-red palette.
- Typed caret with click-to-place, arrows, Home/End, Delete/Backspace, Ctrl+V paste and word wrap.
- Enter starts a new line; press it twice for a blank paragraph gap.
- Bottom index tabs jump to any page; arrows, Page Up/Down and the mouse wheel also flip pages.
- Auto-saves on close, with no signing step. Pages, custom folder name and last page are stored in NBT and synchronised to the server.
- Reopens on the page you closed on.
- Top-right title is editable: click to rename, Enter saves, Esc cancels, clearing restores the default name.
- The top-right `DARK` / `LIGHT` button switches the writing field to `#3E434B` with white text and recolours the folder body, tabs and accents to a complementary dark palette. The choice is stored in the item NBT.
- The editor screen is scaled up 1.5x, with a fit guard for smaller windows.
- All editor text is drawn without the vanilla font drop shadow.
- Tooltip shows the number of pages written.

## Amnestic Pills

- **Amnestic Pills** — a 16x16 pill-bottle consumable, stackable to 16. Right-click consumes one pill instantly, with no eating animation.
- The pill grants the beneficial **Amnestisised** effect for two minutes. While it is active the player is immune to every Cognitive Dampener effect, including Chaos.
- Consuming a pill removes any active dampener effects immediately.
- Entering a dampener with Amnestisised shows the normal warning plus a green `Amnestics present` line. A full Security Shroud takes precedence and shows no amnestic line.
- The effect uses the supplied green status icon.

## Technical

- Minecraft **1.12.2**, Forge **14.23.5.2847+** (tested on 14.23.5.2864), Chisel **1.12.2-1.0.2.45**, CTM **1.12.2-1.0.2.31**
- OBJ/TESR rendering with per-group translation/rotation, clipping, and 3D inventory/hand/ground items
- 45 sound events
- All settings live in `config/NTM Doors/ntmdoors.cfg`, grouped under `ntmdoors` (Security Shroud and shared armor item lists), `ntmdoors-recipes` (recipe categories), `ntmdoors-void` (Stasis overlays), `ntmdoors-energy` (optional Energy system, disabled by default) and `ntmdoors-uhpc` (Ultra High Performance Concrete tuning). Legacy root-level `config/ntmdoors*.cfg` files migrate automatically on first launch. No NTM dependency.
- Existing 1.0.83 worlds load normally; clients and servers must both update to the same version
- Official CurseForge jar: `ntmdoors-1.0.101.jar` (higher numbers in project material such as `1.0.102`-`1.0.111` are internal development iterations, not official CurseForge jars)

## Credits

**HBM's Nuclear Tech Mod** — HBM (Bobcat) and contributors. Source of the ported door system, door models, textures, door movement sounds, geometry, animation, transition seal, screwdriver texture-swapping behaviour and the HBM-style door item renderer.

- GitHub: https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT
- CurseForge: https://www.curseforge.com/minecraft/mc-mods/hbms-nuclear-tech-mod
- License: GPL-3.0 (the repository `LICENSE` is GPL-3.0; the README also says LGPL-3.0; NTM Doors applies the stricter GPL-3.0 terms)

**HBM's Nuclear Tech Mod Community Edition (NTM CE)** — Warfactory-Official and contributors. Source of the concrete building set, including textures, block names, metadata, recipes and Über Concrete decay.

- GitHub: https://github.com/Warfactory-Official/Hbm-s-Nuclear-Tech-CE
- License: GPL-3.0 (README also says GPL-3.0 / LGPL-3.0)

**HL Blocks** — Neorussia's HL Blocks project. HL block assets and original block definitions, used under LGPL-3.0.

**Builder's Choice** is the HBM/NTM `concrete_colored_ext` concrete family, not a separate mod. Neorussia ported the Builder's Choice Concrete Deco Block family and contributed the HL1 Blacks.

Project credits:

- Lead Developer: Kyron04
- HL Blocks, Builder's Choice Concrete Deco Block Port & HL1 Blacks: Neorussia
- Initial port of the NTM Doors: Yordi111

The Test Door, Blast Shutter, Office Doors, Porthole Window Doors, Hangar Door, Bank Vault Door, Shroud Tech Artificial Gateway, Hidden Door, Barred Gate, Chain Link Fence Gate, 3 by 1 Chain Link Fence Gate, Vent, Deco Vent, Razor Wire, Safety Signs, Barred Fence set, Chain Link Fence set, Black Mesa Approved Armor Cage set, Wraith armor set, keycards, scanners, keypads and keypad model, safes, monitors, motion sensors, Emancipation Grill, Security Shroud, Project Stasis and the native security logic are original NTM Doors work. Razor Wire's model and textures and the Safety Sign generator, flat face OBJ, face textures, body glyph atlas/metrics and icons are original procedural assets; Industrial Renewal, the ISO/ANSI safety colour standards and the supplied CAUTION, WARNING, DANGER, NOTICE and EMERGENCY references were visual and palette references only. Safety sign header words, body glyphs and preview captions are rasterized from Open Sans Bold and ExtraBold (Copyright 2020 The Open Sans Project Authors, SIL OFL 1.1); the fonts and license are source-art-only and not packaged in the jar. The office-door models and textures are original recreations inspired by the Black Mesa/Half-Life office-door style; no Black Mesa or Half-Life game assets are included. The shared chain-link gate cue (`sounds/doors/door_chain_link_gate.ogg`) is a trim of `sound/ambient/levels/outland/ol12chainlinkopen.wav` from the Portal 2 public sound library (`sourcesounds/portal2`, Valve Corporation; third-party asset, not GPL-3.0). See `CREDITS.md` in the repository for the full ported/original split.

AI tools were used for the new, non-ported doors, signage, fence and armor-cage content, Project Stasis and the native security logic, plus documentation and housekeeping. The HBM-ported doors, NTM CE concrete set and HL Blocks/HL1 assets were not made with AI. Every feature was tested in singleplayer and on dedicated servers, quality assured, and reviewed by the maintainer. See `AI_DISCLOSURE.md` in the repository for the scope and the human review process.

Copyright (C) 2026 Kyron04 and the NTM Doors contributors.

NTM Doors is licensed under the **GNU General Public License, version 3 only (GPL-3.0-only)**. See [LICENSE](https://github.com/Kyron04/susy-ntmdoors/blob/main/LICENSE), [NOTICE](https://github.com/Kyron04/susy-ntmdoors/blob/main/NOTICE) and [CREDITS.md](https://github.com/Kyron04/susy-ntmdoors/blob/main/CREDITS.md) for the license text and attribution. The HL Blocks assets remain under LGPL-3.0; see [LICENSES/LGPL-3.0.txt](https://github.com/Kyron04/susy-ntmdoors/blob/main/LICENSES/LGPL-3.0.txt). Portal 2, Half-Life, Black Mesa and Aperture Science are properties of Valve Corporation and their respective owners. NTM Doors is not affiliated with or endorsed by HBM, NTM CE, Valve or the original authors.
