NTM DOORS: 1.0.96 Pre Release
Minecraft 1.12.2 / Forge 14.23.5.2847

1.0.96 Pre Release
FEATURES
- Added the Extraction Relay Key using the supplied 16x16 sprite. It is not listed by the
  Undefined Relay Key picker. Sneak right-clicking a Keycard Scanner, Motion Sensor, Cognitive
  Dampener or Emancipation Grill with assigned private keys removes the key for a 30-second
  countdown; the player must stay within 6 blocks, after which the key returns carrying the
  device's private-key NBT. Empty devices refuse, and leaving range or losing the device returns
  the key unchanged. Logging out, death and duplicate active jobs are handled safely.
- The Extraction Relay Key now plays the existing button click on start, the Keycard Programmer
  backup bell loop throughout the countdown, the success chime on completion and the cancel chime
  when interrupted.
- Added the Keycard Reverse Engineering Station: a placeable block using the Keycard Programmer
  model and collision box in black, without the two front buttons and with a black screen showing
  a green Closedsecurity public relations message. Its right-click console takes an Extraction
  Relay Key in the top slot; Upload copies its stored private keys into a persistent scrolling
  list, and selecting a key and pressing Bind writes it onto a blank plain Relay Key in the lower
  slot as `Engineered <name>` with the original serial. It carries the tooltip
  `The main counter security option for bypassing security`. No crafting recipe yet.
- Added the Shroud Tech Artificial Gateway as a 3x3x1 multiblock door. The central 1x2 doorway is
  open and the two injector assemblies lower when the door is right-clicked.
- Added the gateway's client-side activation sequence: the ring energy fills, the injector cores
  glow as they seat, and a top-down doorway field materializes. Opening audio follows the same
  timeline: beep, ring power-up, bass drop and thunder, portal open, then the looping open hum.
  Closing plays the portal close and power-down layers.
- The doorway field is now a model plane at the frame threshold, rendered as an opaque,
  depth-writing black surface with a pure white outline, so nothing behind it shows through. The
  temporary injector glow overlays were removed.
- Entering the fully open Shroud Gateway portal now sends the player to their Stasis plot with the
  same fade as the Void Doors. The last position outside the gateway is saved as the return point,
  so the white Void Exit Door brings the player back outside the open portal.
- Added the gateway item tooltip describing its Stasis security role and closing message.
- Stasis plot allocation now keeps at least 1000 blocks of empty void between plot edges. Existing
  plots stay where they are; the guard applies to new allocations.
- Added the Void Keycard and IDEA Keycard as themed RFID cards using the supplied 16x16 sprites.
- The white Void Exit Door is now unbreakable in survival, and each Stasis plot receives one near
  its arrival platform when the player enters.
- Thermite Charges can now be lit by right-clicking them with any item or an empty hand; flint and
  steel still takes durability when used.
- Thermite Charges are now restricted to closed doors. Office doors and blast shutters are
  supported when closed; open or moving doors refuse placement.
FIXES
- Redstone Gates now drop their output before re-reading input, wait two ticks for attached
  redstone or red alloy wire to settle, and explicitly refresh every adjacent block. A wire
  powered by the gate can no longer latch it back on, and a gate turned off by a linked gate now
  turns off its own downstream devices.
- Thermite Charges can now be attached from both broad faces of a door panel; the invisible
  clearance dummy cells in front of office doors no longer block the front side.
- Redstone Gate links to Compact Cognitive Dampeners now apply immediately on a rising gate edge
  instead of waiting for the plate's one-second scan, and the plate no longer emits a block update
  when a linked gate changes. This keeps short gate pulses responsive and stops linked-device syncs
  from disturbing an inverted gate.
- Redstone Gates now ignore the neighbor updates raised by their own linked devices while applying
  an output edge, so `Invert operation` keeps working with gates, doors, grills, speakers and
  compact dampeners bound.
- Turning `Invert operation` off while `Stay active after signal` is on no longer leaves the gate
  powered by the old inverted state; it drops the output and only re-latches on a real input.
- Moved the Compact Cognitive Dampener's `Redstone Activities` toggle to the top of its settings
  page so gate control is visible without scrolling.
INTERNAL
- Removed the unused StasisPlots entry overloads left over from the door transition work. No
  behavior change.
- Repository audit cleanup: removed unused Java helpers, accessors and fields, refreshed stale
  placeholder comments, and updated source-art, attribution and standards notes. No behavior,
  registry, NBT or network change.

1.0.95 Pre Release
FEATURES
- Increased the door transition timings: a one-second fade-out, a longer fully covered hold before
  the teleport, a half-second hold after the destination loads, and a 1.5-second fade-in. This
  gives both worlds more time to load before the screen reveals.
- Door arrivals now face away from the door. Entering the black door places the player on the plot
  pad facing away from the entrance side; leaving through the white door returns the player to the
  saved threshold facing away from the black door.

1.0.94 Pre Release
FIXES
- Fixed the 1.0.93 launch failure: StasisDoorTransitions no longer registers the
  FMLServerStoppingEvent lifecycle event on the Forge event bus. Pending door transitions are
  cleared on player logout instead.

1.0.93 Pre Release
FEATURES
- Added a fade transition to the debug Void Doors. The black entrance fades to black and the
  white exit fades to white, the fade screen stays covered while the destination loads instead of
  showing the vanilla terrain-loading screen, and the screen then fades into the new dimension.
  No sound effects are played during the transition.

1.0.92 Pre Release
FIXES
- Replaced the rotated void door blockstate models with explicit per-facing models. The rendered
  panel and the collision box now use the same edge for every facing, so they cannot drift apart.
  The panel still sits on the edge opposite the door's facing, matching vanilla door placement.

1.0.91 Pre Release
FIXES
- Reworked the Void Door and Void Exit Door placement to use the vanilla door's actual three-pixel
  model and facing convention. The panel now sits on the edge opposite the door's stored facing,
  which is the side the placing player was on. Existing placed debug doors may need to be broken
  and replaced because they use the previous facing convention.

1.0.90 Pre Release
FIXES
- Changed the Void Door and Void Exit Door panels from a centred slab to a three-pixel slab
  flush with the side the placing player was on, like a vanilla door. Placement now requires the
  top face of a solid block, and the standing check also accepts the free space inside the door
  block on the far side of the panel.

1.0.89 Pre Release
FEATURES
- Added debug door transit. Standing in either block touching a broad face of the black Void Door
  and right-clicking it enters the player's own Stasis plot. The white Void Exit Door only works
  inside Stasis and returns the player to where they entered. Return points are saved in the
  Stasis world, so they survive server restarts. The admin /stasis command now uses the same
  transit path and persisted return points.

1.0.88 Pre Release
FIXES
- Moved the placeholder Void Door and Void Exit Door items into the door section of the creative
  tab instead of the void-device section.

1.0.87 Pre Release
FIXES
- Changed the placeholder Void Door and Void Exit Door textures to flat pure black and pure
  white, removing the frame, sheen and shadow gradients.

1.0.86 Pre Release
FEATURES
- Added the placeholder Void Door and Void Exit Door: 1x2 black and white panels for entering and
  leaving Project Stasis. Both render fullbright regardless of the world light level, so the black
  panel remains visible in the unlit void; only the white Void Exit Door emits light. Placing the
  item creates both halves, and breaking either half removes the pair. They have no opening
  animation or dimension transition yet.

1.0.85 Pre Release
FEATURES
- Added Project Stasis: a shared pocket void dimension (ID 1000) with a custom black sky and
  drifting white streaks, no sky light, no weather, and normal time. Each player owns a persistent
  5x5-chunk plot in a random free slot, separated by a 5-chunk gap. Plots have a 16x16 quartz
  arrival platform and a 2x2 Void Fabric centre pad. Crossing the current plot's 5x5-chunk edge or
  falling below y=0 returns the player to that plot's centre; a visitor stays in the owner's plot
  instead of being sent to their own.
- Added Void Fabric: a pure-black block. The generated locked pad is unbreakable, even in
  creative, and blast-resistant; player-placed Void Fabric is a normal breakable block.
- Void player rules: health is preserved, status effects are suspended on entry and restored on
  exit (the suspended list persists in Stasis world data across server restarts), natural healing
  is cancelled, hunger still runs and can kill, and eating works. Mobs and dropped items behave
  normally. Any form of fire or fluid placement is rejected: player items, dispensers, fluid flow
  and fluid sources are covered, fire/fluid-capable dispenser items are voided, and any fire/fluid
  block that still appears is removed. Fire spread is disabled. Building is allowed inside the
  current 5x5 plot only; visitors currently build like the owner.
- Added ntmdoors-void.cfg with toggles for F3 coordinates, the JourneyMap minimap, waypoints and
  screens, and the InGameInfoXML date/light/experience/ore/weather lines. The HUD text toggles are
  written to config/ntmdoors/void-*.txt for InGameInfoXML; all changes are limited to dimension
  1000.
- Added the admin /stasis and /stasis visit <player> commands for testing the void before the
  threshold/door system is added.

FIXES
- Fixed dedicated-server startup: weather clearing no longer calls the client-only
  World.setRainStrength/setThunderStrength methods; it updates WorldInfo instead.
- Fixed Cleanroom compatibility for block facing properties by using the Collection overload of
  PropertyDirection.create across all affected blocks.

1.0.84 Pre Release
FEATURES
- Added the Compact Cognitive Dampener: the regular Dampener's 14x14 front plate as a
  2-pixel-deep surface-mounted block. It mounts on walls, floors and ceilings and breaks
  normally. Its console, owner, assigned keys and IDs, and effect toggles match the full
  Dampener. Page three selects a 5x5 footprint projecting up to five blocks from the mounting
  surface, and its effects apply only while the player's model touches a selected box. Compact
  effects fade within roughly 1.5 seconds after contact ends. The owner can configure the console
  and bound area with the Cognitive Relay Key or an Operator Keycard. A new plate starts unbound
  and records its placer as owner. Its item tooltip describes the sonic pulse and 5x5x5 area.
  The compact-only **Redstone Activities** toggle (off by default) allows a Redstone Gate session
  to link the plate; a powered linked gate activates the CCD field, and an unpowered gate turns it
  off.
- Cognitive Dampener hazard and Amnestics feedback now stays on the action bar instead of
  spilling into the chat log.
- Added the Cognitive Relay Key sprite and item. It appears in the Undefined Relay Key
  picker; right-clicking a Compact Cognitive Dampener toggles the reddish-orange bound-area
  projection. Right-clicking a regular Cognitive Dampener, or shift + right-clicking a compact
  one, opens the console for its owner.

1.0.83 Pre Release
FEATURES
- Added the Bank Vault Door: a 5x5 doorway bulkhead with a straight 3x3 passage and sharp top
  corners, a 4.5-block circular leaf, a 360-degree wheel unlock followed by a 180-degree park, and
  four part textures. The leaf, hinge and hinge pillar are scaled 0.75 against the fixed 3x3
  passage, so the hardware stays larger than the threshold without dominating it. The old arch
  liner and separate threshold are gone. The door panel and backplate share a medium steel-grey
  bank-vault finish with very faint grain and no obvious noise. The base is flat, trimmed to the
  4.5-block leaf, with the twin feet removed and no protruding plates.
  The parking-side backplate, top cell row and dashed floor outline were removed; only the three
  rails remain on the floor. The rail beds/flanges are medium grey and the inner
  heads/grooves are darker grey, both with opaque noise. The 5x5 doorway footprint no longer
  claims the former backplate, top-row or rail-floor cells, so normal blocks can be placed there.
  The Bank Vault Door is registered in normal, locked and security forms; the security form opens
  only to a bound Keycard Scanner, the Creative Keycard, or an owner-enabled redstone/gate link.
- Added Generic 1-4 wallpapers and the supplied Blob wallpaper to the monitor Display task. The
  Display grid uses five columns, grows to a third row, and sizes its tiles to fit smaller windows,
  giving thirteen built-in images alongside the Terminal tile.
- The Emancipation Grill now carries the four field-mode warning signs below the existing warning
  label, spaced evenly; the horizontal grill variants include the same labels.
- Added the Filter Toggles submenu to the Grill's page five. Isolate Whitelist makes the whitelist
  the allowlist; Isolate Blacklist removes only blacklisted items. The modes are mutually exclusive.
  Isolate Whitelist cannot be enabled with an empty whitelist, and turns itself off if the last
  whitelist entry is cleared. Players carrying an assigned key, assigned ID or Creative Keycard are
  skipped by Filter mode entirely; mobs, dropped items and nested container contents use the same
  rule.
- The Undefined Relay Key picker now includes the Emancipation Relay Key, and the Keycard Holder
  accepts it as a relay/utility key.
- Added the Aperture Science Keycard, a standard RFID card using the supplied orange/blue sprite.
  It shows "We're making science!" and behaves like the other colour cards, appearing in the
  creative tab and the 36-entry Keycard Programmer palette.
- Added `config/ntmdoors-recipes.cfg`, which lets pack authors enable or disable all mod recipes
  or the individual door, door-upgrade, device, monitor, component, card/key, tool and concrete
  categories. Every category defaults to enabled.
- Added the Cognitive Dampener, a light-grey speaker-cabinet block. It applies Blindness,
  Slowness, Mining Fatigue, Nausea, Weakness and Hunger to players in its chunk, with entry
  feedback and a Security Shroud bypass; creative and spectator players are unaffected. The placer
  owns it; its console assigns private keys and biometric IDs and exposes Enabled, Match user,
  Ignore private keys, Ignore biometric IDs and seven status-effect toggles: the six standard
  effects plus Chaos. Assigned keys and IDs bypass the field. Survival mining cannot remove it;
  the Breaker Relay Key and regular explosives can.
- Added Chaos, the Cognitive Dampener's seventh effect. It starts off. While enabled and a player
  stays in the chunk, it starts a one-shot 2-minute countdown; at zero the player dies with
  `was driven mad` unless the full Security Shroud is worn. Leaving the chunk resets the countdown,
  and turning the dampener or Chaos off cancels it. A subtle red HUD tint shows while Chaos is
  active. Milk does not cure it.
- Added Amnestic Pills (`ntmdoors:amnestic_pills`), a 16x16 pill-bottle consumable with the grey
  tooltip `Temporarily negates the effects of cognito hazards`. It stacks to 16 and is consumed
  instantly on right-click with no eating animation. It grants the beneficial Amnestisised effect
  for two minutes, which makes the player immune to every Cognitive Dampener effect including
  Chaos. Consuming a pill also removes active dampener effects immediately. Entering a dampener
  with Amnestisised shows the normal warning plus a green `Amnestics present` line; a full
  Security Shroud takes precedence and shows no amnestic line. The effect uses the supplied green
  status icon.
- Added KYN's Keycard (`ntmdoors:kyn_keycard`), a purple-named themed Creative Keycard with the
  tooltip `Your favorite security propagandist`. It inherits the Creative Keycard's bypass, console
  and viewer logic one-to-one.
FIXES
- Copying and pasting a multiblock door with WorldEdit now re-binds the copied cells to the
  pasted core. Breaking a pasted cell no longer dismantles the original door.
- Grill pairing now stops at the first grill along the facing line, and the placement snap refuses
  a candidate that is already paired. Placing a new grill behind an existing pair no longer creates
  a field through the old grill or joins the pair.
- QE sliding door glass now uses cutout alpha, so a closed panel no longer writes depth over the
  room behind it.
- Clipped door collision is now built in raw model space before the model offset. The 1x2 QE
  sliding panel therefore has a full-width collision box instead of half, so clicks cannot reach
  blocks or entities through the missing half.
- Closed doors now refuse right-click, left-click and entity interactions that would reach through
  the panel. The server re-traces to the target block's centre instead of trusting the client's
  hit vector.
- Resource locations are now read through their canonical string form, so the mod loads under
  Cleanroom's remapped runtime as well as the standard Forge development environment.
- The Cognitive Dampener console no longer reopens when the server resends its open packet while
  the player holds right-click, fixing the cursor recentering while the screen is open.
- The Keycard Scanner and Cognitive Dampener option lists now scroll all the way to the last row;
  the scroll clamp uses each page's own row height instead of the key-list row height.
CHANGES
- Relicensed the project to GPL-3.0-only to match the GPL-3.0 terms of HBM's Nuclear Tech Mod and
  NTM CE. Added the full `LICENSE`, moved the HL Blocks LGPL-3.0 text to
  `LICENSES/LGPL-3.0.txt`, and updated every Java and OBJ SPDX header.
- Added `CREDITS.md` and `docs/licensing.md`, rewrote `NOTICE`, and updated the README, CurseForge
  description, `mcmod.info` and repository standards. HBM's Nuclear Tech Mod by HBM (Bobcat) and
  contributors, NTM CE by Warfactory-Official and contributors, Neorussia's HL Blocks project,
  Yordi111 and the third-party audio contributors are now credited explicitly.
- Confirmed that Builder's Choice is the HBM/NTM `concrete_colored_ext` concrete family, not a
  separate mod; Neorussia ported the family into NTM Doors.
- Corrected the door provenance: 16 doors are HBM-ported; the Test Door, Blast Shutter, Office
  Doors and Bank Vault Door are original NTM Doors models and textures. The shared door movement
  sounds remain HBM-derived; `door_latch.ogg` is project-supplied.
- Recorded the Portal 2 fizzler sounds and the jeremayjimenez / 8footdino_on_scratch speaker-alarm
  sources as third-party assets outside the project's GPL-3.0-only grant. They need replacement or
  separate permission for a fully GPL-3.0-only jar; see `docs/licensing.md`.
- Corrected the mod credits: Kyron04 is credited as lead developer, Neorussia for the HL Blocks
  project, Builder's Choice Concrete Deco Block Port and HL1 Blacks, and Yordi111 for the initial
  port of the NTM Doors. The historical HL Blocks attribution below was corrected to Neorussia.
- Corrected `AI_DISCLOSURE.md`: the new, non-ported doors and the native security logic are
  AI-assisted; the HBM-ported doors, NTM CE concrete set and HL Blocks/HL1 assets are not.
- Removed the legacy `LICENSE.LESSER` pointer. The HL Blocks LGPL-3.0 text remains in
  `LICENSES/LGPL-3.0.txt`, and the historical license references now point there.
COMPATIBILITY
- Existing 1.0.82 worlds load unchanged; no registry IDs or existing saved NBT formats moved. The
  Aperture Science Keycard and the Generic display images are appended registrations and assets;
  Filter Toggles adds a new NBT byte with a safe NONE default.
- The new Bank Vault Door normal and locked blocks and items register after every existing block and
  item, so the existing security form and all saved numeric IDs keep their positions.
- `config/ntmdoors-recipes.cfg` defaults every category to enabled, so existing crafting behavior is
  unchanged.
- The `security_keycard` test name is remapped automatically; new worlds use
  `aperture_science_keycard`.
- Clients and servers must both update. Chisel 1.12.2-1.0.2.45 and CTM 1.12.2-1.0.2.31 are
  required; no NTM installation is required.

1.0.82 Pre Release
FEATURES
- Added the Security Shroud armor set: helmet, chestplate, leggings and boots with custom OBJ armor
  models, layer textures, creative-tab entries and armor-stand/crouch support. Each piece has 2500
  durability by default and the set is creative-only with no recipes.
- Added the per-piece Security Shroud effects: the helmet conceals name tags, the chestplate ignores
  Dead Man's Hand weapons-relay bindings, the leggings grant 1.5x normal movement speed and the
  boots prevent a lethal fall from taking the wearer below one heart.
- The boots' lethal-fall protection has a per-entity one-minute cooldown, configurable with
  `securityshroud.boots.FallProtectionCooldownTicks`. It starts only when a fall is actually capped;
  falls during the cooldown deal full damage. The boots tooltip shows the cooldown.
- Added the full-set Unity effect: Motion Sensors and Emancipation Grills ignore a full-set living
  entity, including players and armored mobs/enemies. The sensor skips detection and Match User
  events; the grill skips clearance, blocking, Lethal damage, Filter inventory scans and Match User
  signals. A player may use inventory pieces when `RequireWorn` is false; non-players must wear them.
- The armor uses rare (aqua) item names. Tooltips show current/max durability, each piece's damage
  resistance and the effective full-set total, capped at 20. Default protection is 3/8/6/3 for 20
  total armor points.
- Added `config/ntmdoors.cfg`, which controls durability, protection, every effect value and the item
  lists used for each armor slot. Other mods' armor pieces can be added to those lists and mixed into
  a full set.
- Emancipation Grill Solid and Wall fields now stop non-living entities and projectiles at the plane.
  Lethal with `Ignore Items` stops dropped items at the plane instead of erasing them.
- Confiscated Filter Mode items now show `Contraband confiscated` when the bound container accepts
  everything, or `Contraband eliminated` when any part is voided.
- Security terminals can now open a net-linked Emancipation Grill's full console from the Devices
  tab. The terminal session authorizes remote access without holding the Relay Key; key assignment
  still uses an Operator Keycard and contraband binding still uses a Relay Key in the inventory.
  Escape returns to the same net.
- Added Aperture Laboratories, G-Man and SCP wallpapers to the monitor Display task. The Display
  grid now uses five columns, giving eight built-in images alongside the Terminal tile.
- Motion Sensors can now link directly to Redstone Gates, doors, grills and speakers with the
  Redstone Relay Key, without an intermediate gate. A new `PULSE` control on the sensor's redstone
  page sets the event duration from 1 second to 5 minutes; persist-within and persist-out-of-bounds
  hold the direct targets as well as linked gates.
- Redstone Gates can now link speakers directly. A linked speaker sounds while a gate or sensor
  output is active and stops when it releases.
- Grills and speakers now have a receiver-side `Remain active after wireless signal` latch and an
  activation-duration timer in their redstone controls. Both start off; with the latch off, the
  timer keeps the field raised or the alarm sounding for 1 second to 5 minutes after the wireless
  signal ends. Turning the latch on holds it until the field or speaker is switched off.
- The Redstone Monocle now draws direct sensor links and speaker targets: amber for doors, cyan for
  grills, green for speakers and blue for device-to-gate links.
- Fixed the Emancipation field painting over glass and other translucent blocks. Nearby translucent
  geometry is depth-tested against its texture alpha before the field is drawn, so glass frames and
  opaque texels occlude the field while clear pane centres still show it.
FIXES
- The Redstone Relay Key now ends the binding session after each successful link. The new link stays
  in place, and the next click starts a fresh session, so another device or gate can be bound
  without first clearing the old session.
- Corrected the Security Shroud armor-stand head pivot and reset the shared body/arm pivots so
  armor-stand renderers and 3D inventory previews such as Obscure Tooltips align correctly.
- Draw the armor double-sided like vanilla entity layers, so armor-stand previews no longer show the
  stand through the armor.
- Marked item tooltip overrides as client-only to avoid dedicated-server class-loading errors.
- Added the missing concrete metadata blockstate variants, including asbestos, brick, rebar,
  colored/hazard and ultra-high-performance concrete blocks.
INTERNAL
- Removed a duplicate door security check and stale comments; no behavior change.
COMPATIBILITY
- Existing 1.0.81 worlds load unchanged; no registry IDs or NBT formats moved. The Security Shroud
  items and the new redstone target lists, speaker wireless power and sensor `PULSE` setting are
  appended registrations or appended NBT keys. Grills and speakers start with `Remain active` off
  and a 1-second post-signal timer; enable `Remain active` on a grill to keep the previous latch.
- `config/ntmdoors.cfg` is generated on first launch. Keep it identical on the client and server so
  name-tag, speed, fall-protection and Unity behavior agree.
- Clients and servers must both update. Chisel 1.12.2-1.0.2.45 remains required; no NTM installation
  is required.

1.0.81
FEATURES
- Added Contraband Containment to Filter Mode. A valid container bound to the Grill receives the
  blacklisted stacks from player inventories, armor, offhand, nested container items, mob
  equipment and mob inventories.
- Added a sixth Grill console page for the containment toggle, container binding, container
  status and the Begin Binding Session button.
- The Emancipation Relay Key now carries a five-minute pending binding session. Starting at the
  Grill moves the key to the main hand with a safe inventory swap. The player selects a container
  within 8 chunks in the same dimension, returns to the original Grill and sneak + right-clicks it
  to confirm.
- Containers use Forge's item-handler capability. Vanilla chests, hoppers and furnaces work;
  automation-blocked containers, locked containers and blocks without a handler are rejected.
- Items are inserted up to the container's capacity. When no valid container is bound, or the
  container is full, missing, unloaded, out of range or in another dimension, the remainder is
  voided. Loose dropped items keep the normal Filter Mode void behavior.
COMPATIBILITY
- Existing 1.0.80 worlds load normally. The containment toggle defaults off and no container is
  bound until the player completes the confirmation.
- Clients and servers must both update for the new binding packets.

1.0.80
FEATURES
- Added Emancipation Grill field modes: Solid, Neutral and Lethal. Lethal disintegrates unauthorized
  players and destroys their inventory and armor unless Ignore Inventory is enabled.
- Added the grill console's toggles page: Solid/Neutral/Lethal mode, Match User, Ignore Private Key,
  Ignore Biometric ID, Enable Field, Disable Field, Ignore Inventory, Detect Players, Detect Hostile
  Mobs and Detect Neutral Mobs.
- Grill consoles can now be opened by an owner holding either an Operator Keycard or the Emancipation
  Relay Key. Creative Keycards still bypass ownership. Operator Keycard tooltips now list the
  private keys stored on the card.
- Creative Keycards can also open the grill console directly.
- Added Portal 2 fizzler start, loop and shutdown sounds for active fields, plus the material
  emancipation one-shot for lethal disintegration. The grill audio has a three-block radius, a lower
  mix, and an Audio toggle on the console.
- Added an Ignore Items toggle. Lethal still erases dropped items by default, but leaves them alone
  when this is enabled. Lethal mob deaths play the disintegration one-shot once per death.
- Emancipation Grills can now be bound to Security terminals and Redstone Gates. Terminal device
  toggles raise/drop the field, and the Events page has net-wide Drop all fields / Raise all fields
  actions. Linking a grill to an off gate drops the field once so the console can be configured.
  Afterwards gate activation can raise the field, but gate deactivation never drops it, and the
  grill's own signal pulses do not feed back into the field.
- The grill console's third page controls redstone event outputs. Linked Redstone Gates emit a
  one-tick pulse when an authorized player passes a Solid field, when an unauthorized entity is
  blocked, when a Lethal field kills a player or mob, and when a Match User check succeeds or fails.
  The five signals default to off and persist in NBT.
- Added a horizontal Emancipation Grill variant. Its 3x1x1 bar runs left/right along the wall,
  pairs with another horizontal bar, and shares the console, Redstone, terminal, ownership and field
  logic. Its paired field is a horizontal sheet at the emitter line.
- Added Wall Mode to the grill console. It blocks detected players and mobs with no clearance checks,
  no killing and no item erasure. Detect Players / Hostile / Neutral still decide who can be blocked.
- The field now scans all living entities, not just players. Solid stops unauthorized mobs and
  Lethal disintegrates them; the detection toggles match the Motion Sensor's player/hostile/neutral
  categories.
- Lethal fields now also erase non-living entities that touch or cross the plane, including dropped
  items, arrows and other projectiles, minecarts, boats, item frames, XP orbs and armor stands.
- Added the console's field colour page with red, green and blue palettes.
- Added Filter Mode. It lets everyone pass regardless of clearance and applies page-five whitelist
  and blacklist patterns to player inventories, mob equipment and inventories, dropped items and
  nested containers. Whitelist wins, blacklisted stacks are voided, and each void plays the
  disintegration one-shot.
- Page five configures two 9x6 grids (54 patterns each). JEI/HEI dragging sets a pattern,
  right-click clears it, and clicking a slot does not take the held hotbar item. JEI/HEI is optional;
  the overlay only loads when present.
- Filter mode checks the main inventory, armor and offhand, plus villager, horse/donkey/llama and
  standard mob inventories. Nested containers are scanned through Forge's item-handler capability
  and the standard `Items` NBT layout; creative and spectator players are skipped.
FIXES
- Fixed the Emancipation field being overwritten by doors and devices when the TESR order put them
  after the grill. The translucent plane is now collected during the TESR pass and drawn in the
  world-last pass with depth testing, so it blends over things behind it and is hidden by things in
  front.
- Device special renderers now start and end on a known GL baseline. A tile entity rendered earlier
  in the frame can no longer leave a tinted colour, disabled lighting, or a changed depth/cull
  state that makes the keypad, scanner, programmer, monitor, motion sensor or door change shade or
  pick up a red tint as the visible render order changes.
- Matched the Emancipation Grill's Redstone page heading, row hover and ON/OFF pill colours to the
  other device Redstone pages.
- Gates linked to a grill from the gate side now also receive that grill's Redstone event pulses,
  without needing a second reverse link.
- The Redstone Relay Key now refuses to start a binding session on an owned grill unless the player
  is its owner. Non-owners cannot change the grill's Redstone links.
COMPATIBILITY
- Existing 1.0.79 worlds load normally. The Grill and filter lists default safely.
- Clients and servers must both update for the Grill console packet changes.

1.0.79
FIXES
- Fixed the monitor Notepad dark mode reverting to light after a moment. The client applies the
  toggle immediately and the desk sync confirms it, so the page and physical screen stay dark.

1.0.78
FEATURES
- Added a dark mode toggle to the Documents Folder and the monitor Notepad.
- The dark writing field uses #3E434B with white text. The folder also uses a complementary dark
  palette; the Notepad casing, sidebar and buttons keep their existing colours.
- The folder stores its theme in item NBT. The Notepad stores it on the desk, shares it with
  everyone using that terminal, and mirrors it on the physical monitor screen.

1.0.77
CHANGES
- Both Silo Hatch recipes now use iron blocks instead of vanilla iron doors, with the center slot
  left empty.
- The Fire Door recipe now uses iron ingots in place of glass.
INTERNAL
- Prepared the 1.0.77 CurseForge release changelog and updated the public recipe and Documents
  Folder notes.

1.0.76
FEATURES
- Added crafting recipes for the remaining twelve doors: Vault Door, Sliding Blast Door, Fire
  Door, Secure Access Door, Round Airlock Door, both Silo Hatches, Large Vehicle Door,
  QE Containment, Blast Door, Transition Seal and Test Door.
- All 27 doors now have normal, locked and security recipes. The large doors use iron blocks,
  iron bars, glass and pistons around vanilla iron-door cores.

1.0.75
FEATURES
- Added crafting recipes for the Blast Shutter, Water Door, Sliding Seal, Cargo Door and both
  QE sliding doors. Each is built around vanilla iron doors with iron bars, ingots, glass, iron
  blocks and pistons.
- Locked and security variants of those doors are shapeless upgrades from the normal door using
  two redstone or two ID Chips.

1.0.74
FEATURES
- Added crafting recipes for all Office Door 1/2/3 single, 2x2 double and 3x3 forms, including
  their locked and security variants.
- Each office door is built around a vanilla door. Office Doors 1 and 3 use a wood-plank frame
  with an iron or wooden door core; Office Door 2 uses a red concrete frame around an iron door
  core. Locked recipes replace the two module slots with redstone, and security recipes replace
  them with ID Chips.

1.0.73
FIXES
- Filled the two transparent corner pixels used by the Documents Folder's 3D front face and
  limited the page-edge UVs to opaque pixels, removing the missing corner on the held model.

1.0.72
FIXES
- The Vault-Tec door's closing scrape now starts on the first tick of the close instead of 30
  ticks in, so the beginning of the closing movement is no longer silent.
- The Documents Folder's right-side page-edge strip now spans the full height of the folder,
  filling the small notch at the top and bottom corners when the item is held.

1.0.71
FIXES
- The Documents Folder and Notepad editors now draw all interface text without the vanilla font
  drop shadow. The Documents heading is a single flat label instead of a dark offset layer.

1.0.70
FEATURES
- Added the O5 Keycard. It uses the supplied 16x16 black card sprite byte-for-byte, carries the
  tooltip "For the 13 most powerful beings in the Foundation", and behaves as an ordinary RFID
  card in the creative tab and Keycard Programmer palette.

1.0.69
FIXES
- The Safe Binding Key now requires the safe's owner or a player who has already unlocked it
  before starting a binding session. Legacy ownerless safes remain public. This closes an
  access-control gap on owned safes.

1.0.68
FEATURES
- Added crafting recipes for the decorative monitor-only blocks: a Single Monitor uses a Monitor
  Screen, a Circuit Board and an iron ingot, and the 1x2 and 1x3 versions combine two or three
  Single Monitors.
FIXES
- Monitor-only blocks now use the same half-depth monitor collision as the monitor desks, leaving
  the front half of the cell walkable.
- The 1x2 and 1x3 Desk item icons now show the desk-only model instead of a keyboard and mouse,
  and the oversized item models are gone.
- The Keycard Holder now rejects invalid offhand swaps as well as invalid hotbar swaps.
INTERNAL
- Removed UTF-8 BOMs from 13 model JSON files.
- Removed unused Keycard Holder count helpers and two unused imports.
- Corrected the SCP card level labels, the Keycard Programmer recipe note, the scanner and flat-icon
  documentation, and stale item and Keycard Holder comments. Updated the AI disclosure for the
  current feature set.

1.0.67
FEATURES
- Reworked the Keycard Holder into two 4x4 sections: 16 keycards and 16 relay/utility keys.
  Relay keys use their own empty-slot ghost, both sections have separate counts, and the tooltip
  now includes "Also holds Relay Keys".

1.0.66
FIXES
- Breaker Relay Key sneak-clicks now claim the high-priority block interaction event, so clicking
  a door cell opens the confirmation screen instead of being consumed by the door.

1.0.65
FIXES
- The Breaker Relay Key can now break ownerless security doors. Security doors with an owner
  remain restricted to that owner; doors owned by another player ignore the key entirely.

1.0.64
FEATURES
- Added the Breaker Relay Key. Sneak + right-click a security door or safe you placed to open a
  confirmation screen. The server revalidates ownership and reach before breaking it; other owners
  are refused.
- Security doors drop their door item. Safes drop the safe item and all stored contents regardless
  of the Void on Destroy setting.
- Code and biometric safes now record their placer as owner. Legacy ownerless safes refuse the
  Breaker.

1.0.63
FIXES
- Tooltips in the Keycard Programmer, Safe, Keycard Holder, Terminal Backup and Documents Folder
  now draw inside a scoped GL state save/restore. Hovering a slot no longer leaks lighting, depth,
  blend, alpha or rescale state into the next frame.
- The shared GUI baseline reset now also restores alpha testing and the standard GUI blend
  function.

1.0.62
FIXES
- Right-aligned the Keycard Programmer page-two `CARD STYLE` label so it no longer overlaps the
  `RFID Card` heading.

1.0.61
FIXES
- Reworked Keycard Programmer page two: the RFID card slot is now at the top-left, the card-style
  palette occupies the right side, and the palette shows six columns by four rows instead of two
  rows. The remaining styles scroll as before.

1.0.60
FEATURES
- Added Yellow, Blue and Red UAC Keycards. They are ordinary RFID cards with the supplied
  16x16 sprites, normal private-key storage, the standard card viewer, scanner support and
  Keycard Programmer palette entries.

1.0.59
FIXES
- The Redstone Monocle overlay now only draws links whose two endpoints are within four
  chunks of the player. This is a rendering limit only; link behaviour and range are unchanged.
- Non-door devices newly confirmed into a Security net now start with their enabled toggle off.
  Existing links and doors keep their current state; use the monitor's ON/OFF switch to enable a
  device.

1.0.58
FEATURES
- Added decorative monitor-only blocks: Single Monitor (1x1), 1x2 Monitor and 1x3 Monitor.
  They reuse the monitor desk's monitor geometry without the desk, terminal or tile entity.
  The 1x2 and 1x3 versions place as one multi-block structure and break as one.

1.0.57
FEATURES
- Added crafting recipes for the new components, keycards, keys, tools, security machines, monitor
  desks and decorative desks.
- Doors, relay keys, programmer-made RFID card colours, the Creative Keycard, Developer Keycard and
  Spatial Disrupter remain recipe-free.

1.0.56
FEATURES
- Added the RFID Chip crafting component, in the same end-of-tab crafting section.
CHANGES
- Replaced the ID Chip, Monitor Screen, Uncased USB, Circuit Board and Card Reader textures with
  the supplied 16x16 sprites, copied byte-for-byte.

1.0.55
FEATURES
- Added the Uncased USB, Circuit Board and Card Reader crafting components. They are plain items
  with no logic and sit in the same end-of-tab crafting section as ID Chip and Monitor Screen.

1.0.54
FEATURES
- Added the ID Chip and Monitor Screen crafting components. They are plain items with no logic.
- Added decorative desk-only blocks: Single Desk (1x1), 1x2 Desk and 1x3 Desk. They reuse the
  monitor desk's desk geometry without monitors, terminals or tile entities. The 1x2 and 1x3
  versions place as multi-block bottom rows.
- All five new items are appended to the existing NTM Doors creative tab.

1.0.53
FIXES
- Added the Undefined Relay Key to the mod's fixed creative-tab list. It was registered and
  usable, but the custom NTM Doors tab does not use registry order, so it was not visible there.

1.0.52
FEATURES
- Added the Undefined Relay Key. Sneak + Right Click opens a key-type picker; choosing a type
  replaces the held programming key with a fresh blank key of that type.
- The picker covers the six relay keys plus the Safe Binding Key and Terminal Backup Key.
- The Undefined Relay Key is creative-only for now; a recipe can be added later. No recipes were
  added for the target keys.

1.0.51
CHANGES
- Removed the monitor's custom URL wallpaper import. The Display page now offers only the packaged
  built-in images, so clients no longer make outbound HTTP requests for monitor content.
- Monitor terminal actions now require a server-side session created by a successful password
  check or by opening a passwordless desk. Direct action packets sent without unlocking are
  ignored.
COMPATIBILITY
- The feature set is otherwise unchanged from 1.0.50. Existing worlds load normally.
- Clients and servers must both update; older jars keep the old behavior.

1.0.50
This entry is the complete feature changelog for 1.0.50. The first part lists what changed in this
build; the rest is the full feature inventory for players upgrading from 1.0.44 or earlier.

RELEASE HIGHLIGHTS

### Office doors
- Added Office Door 1, Office Door 2 and Office Door 3 as 1x2 swing doors.
- Added the 2x2 double version of each office door.
- Added the 3x3 double version of each office door. They reuse the 2x2 models at 1.5x scale and use
  a two-cell-deep front footprint so the longer open leaves keep working collision. The existing
  2x2 doubles are unchanged, so both sizes are available.
- Office Door 1 is the Black Mesa-style metal door with straight front/back levers and a dark
  frame. Office Door 2 is the red painted office door with a wire-glass window. Office Door 3 is
  the brown wood office door with straight levers.
- Added screwdriver colour skin cycles:
  - Office Door 1: original plus dark blue, olive, taupe and black.
  - Office Door 2: original plus dark red, charcoal, green, yellow, light grey and black.
  - Office Door 3: original plus light grey, red, blue and black.
  - The double and 3x3 variants inherit the same skin sets.
- Office Door 1 handles are split into separate groups (Handle on the single door, HandleLeft /
  HandleRight on the doubles) so the leaf and hidden edge faces can be recoloured without tinting
  the metal hardware.
- Office door textures are now 32x64, reducing their pixel count by 75%. The original 64x128
  atlases remain in source-art/office-doors/64x128/.
- Added proper inventory/hotbar item models for every 3x3 office door.

### Test Door
- The 3x3 red/white containment Test Door is shipped and documented as the 27th public door. It
  has normal, locked and security variants like every other door.

### Door fixes
- Added a placement guard that refuses block placement inside the swept volume of an open or moving
  door panel. Fully closed doors do not reserve their future sweep, so normal building next to
  closed doors still works.
- Open doors now count as passable for mob pathing; the large silo hatch also passes falling blocks.
- Fixed a server-side NullPointerException in the door selection-box code when a core position was
  not loaded.
- Fixed an empty-cell selection crash on doors.

### Rendering and data fixes
- Removed the monitor's custom URL wallpaper import. The Display page now offers only the packaged
  built-in images, so clients no longer make outbound HTTP requests for monitor content.
- Monitor terminal actions now require a server-side session created by a successful password
  check or by opening a passwordless desk. Direct action packets sent without unlocking are
  ignored.
- Fixed the Redstone Monocle overlay leaking GL state into the next frame. The overlay now restores
  depth, cull, texture and blend state in a finally block, preventing missing-chunk-looking visual
  corruption.
- Removed UTF-8 BOMs from 45 block/item model and blockstate JSON files. Some model loaders
  rejected the BOM and left items with placeholder icons.
- Excluded stale .bak files from packaged resources.

### Internal
- New doors register after every existing block and item, so saved numeric block and item IDs do
  not shift.
- Monitor terminal display state is stored per physical screen in a ScreenState value object; the
  Display page was extracted into GuiMonitorDisplayController. One screen's page, net, tab or
  scroll position can no longer affect another screen.
- The jar contains no .bak files or UTF-8 BOMs.

FULL FEATURE SET

### Doors
The 17 classic HBM doors:
- Vault-Tec Blast Door: 5x5 rolling gear door with an extended side track.
- Sliding Blast Door: 7x4 double-panel blast door.
- Roller Blast Door: 1x7 roller shutter.
- Blast Shutter: 3x3 vertical steel shutter, mounted flush to the wall behind it.
- Secure Access Door: 5x5 rising security door.
- Fire Door: 4x3 roller/fire door.
- QE Sliding Door: 2x2 double panel.
- QE Sliding Door, 1x2 Column: single-column version.
- QE Containment Door: 3x3 rising shield.
- Sliding Seal Door: 1x2 pocket door.
- Round Airlock Door: 4x4 split iris.
- Cargo Door: 3x3 two-stage lift.
- Large Vehicle Door: 7x6 split vehicle door.
- Water Door: 3x3 swinging watertight door.
- Silo Hatch: 5x5 tilting hatch.
- Large Silo Hatch: 7x7 tilting hatch.
- Transition Seal: huge 24-second keyframed opening sequence.

The 10 additional public doors:
- Test Door: 3x3 red/white containment door.
- Office Door 1: 1x2 Black Mesa-style swing door.
- Office Door 2: 1x2 red painted office door with a wire-glass window.
- Office Door 3: 1x2 brown wood office door with straight levers.
- Office Door 1 (Double): 2x2 mirrored-leaf version.
- Office Door 2 (Double): 2x2 mirrored-leaf version.
- Office Door 3 (Double): 2x2 mirrored-leaf version.
- Office Door 1 (3x3): 3x3 scaled double with a two-cell-deep front footprint.
- Office Door 2 (3x3): 3x3 scaled double with a two-cell-deep front footprint.
- Office Door 3 (3x3): 3x3 scaled double with a two-cell-deep front footprint.

Common door behaviour:
- Places in one click, faces the player, and is removed as one structure.
- Core tile entity state machine: CLOSED / OPENING / OPEN / CLOSING, synced to clients.
- Every moving part animates with the original HBM timings, easing, clipping and sounds.
- State-dependent collision and selection boxes follow the animation continuously: walk through
  when open, click the remaining frame and gaps.
- Responds to redstone from any door cell (edge-triggered) and to right-click.
- Every door is registered as a normal door, a redstone-only <door>_locked twin, and a
  <door>_security twin. All 27 door types have all three forms.
- Security doors only open to a keycard scanner or the Creative Keycard by default. They record the
  player who placed them as their owner; that owner can sneak + right-click with the Redstone
  Monocle to allow redstone and Redstone Gate links. Security doors placed before owner tracking
  have no recorded owner and cannot be enabled until replaced.
- Security doors take three real hours of continuous mining with any tool and resist explosions.
  Normal and locked doors keep their original break times.
- Keypads can bind and drive normal and locked doors. Security doors are off limits to keypads, and
  a door is never driven by both a keypad and a scanner.
- Doors render their 3D item form in the inventory, hand and on the ground from the same OBJ model.
- The creative tab lists normal, locked and security forms, with each 3x3 office door placed next to
  its 2x2 counterpart.

Door skins (screwdriver + sneak + right-click):
- Vault-Tec: seven plate/label combinations.
- Secure Access: nine: red, yellow, green, blue, grey, black with white text, HBM yellow, white with
  black text, orange with white text.
- Sliding Seal: six: default, clean, trefoil, plain white, plain red, plain grey. The plain skins
  have no markings.
- Fire Door: five: default, black, orange, yellow, trefoil.
- Round Airlock: four: worn, clean, green, space, all keeping the grey concrete frame.
- Sliding Blast: three: default, black, grey.
- QE Sliding Door / Column: default and white.
- QE Containment: plain, trefoil, yellow trefoil.
- Water Door: default and clean.
- Office Door 1: original plus dark blue, olive, taupe and black.
- Office Door 2: original plus dark red, charcoal, green, yellow, light grey and black.
- Office Door 3: original plus light grey, red, blue and black.

The screwdriver also starts a keypad code reset, cycles an unused keypad's binding mode, and plays
button9 for every interaction it handles so nearby players hear the tool being used.

### Keypad
A wall-mounted code panel that binds to the door it touches:
- 1-6 digit codes, physical buttons, LCD prompts, leading zeros preserved.
- A second keypad on the same door shares its code. Placing one next to an already-bound door
  auto-syncs and shows purple Code synced.
- The binding stays on the door if the keypad is broken, until the door itself is destroyed.
- R closes an open door when the pad's code matches the door.
- Screwdriver reset: confirm, enter the current code, and the door plus all linked pads are cleared.
- Sneak + screwdriver cycles binding modes while the pad is unused:
  - Distance: link one closed door within 32 blocks.
  - Multi: link up to 9 doors, adjacent or remote, all on one shared code.
- After linking, Confirm Door Bounding? is shown and E accepts; the pad then shows Input code /
  Input multi code.
- Once a pad has a code or any link, its mode is locked and the screwdriver can only reset it.
- Keypads have a separate GUI security code in addition to the normal door code.
- Redstone Relay Key: normal right-click starts or finishes a wireless gate-binding session.
- Redstone Relay Key: sneak + right-click opens a security-code screen, then a two-page keypad
  screen. Page one sets the first door code; page two has On fail / On success gate outputs plus
  Reset Code, Override Door Locks and Force Close.
- Every key press clicks, and each result chimes at the pad: granted for an accepted code, set or
  reset code, or auto-synced code; denied for a wrong code or an impossible binding.

### Keycard access control
- Keycard Scanner: wall-mounted reader with an LCD, security stripe and green/yellow/red indicator
  lenses. Sneak + right-click with the screwdriver starts a binding session, then link up to nine
  closed doors within 32 blocks and confirm. Normal, locked and security doors can all be bound.
  Cards only open a scanner when they carry one of its assigned private keys, and the Creative
  Keycard opens everything. Bound doors close again after ten seconds.
- Keycard Programmer: desk console with a card slot, live screen and three GUI pages:
  - Page one binds a Relay Key's private key onto an Operator Keycard or a coloured RFID card.
  - Page two restyles a card from the 31-entry palette: seven colours, five themed cards, six SCP
    clearance cards, the Googa card and the Level 1-12 access cards. Operator, Creative, Biometric
    and Developer cards are excluded.
  - Page three is the Legacy Backup Programmer: Relay -> Relay, Relay -> Operator and
    Operator -> Operator are allowed; Operator -> Relay is not. It uses a five-frame, ten-second
    progress bar.
- RFID cards: blank plus red, violet, green, blue, black, orange and yellow variants.
- Themed keycards: Keycard with Blue Marking, Labyrinth, Engine Room, Terminal and Terragroup Labs
  Access, each with its own sprite and flavour line.
- SCP access cards: SCP Level 0-5 clearance cards, plus the Googa security keycard with its gold
  name and Security is goog tooltip.
- Level 1-12 Access Keycards: numbered cards that can be programmed and used like normal RFID cards
  and are available from the programmer's card palette.
- Developer Keycard: gold-named card for pack developers. It behaves like a normal RFID card, but
  displays stored private keys and biometric IDs as Unknown. Excluded from the programmer's card
  palette.
- Operator Keycard: aimed at a bound scanner, opens its security code screen; aimed at a Redstone
  Gate, opens its settings screen. Elsewhere it shows its private keys. The Biometric Operator
  Keycard does the same.
- Creative Keycard: bypasses card checks on bound doors, opens every scanner, opens both safes, and
  sneak + right-clicking a scanner opens its full console without a code or bound doors. It also
  opens the Redstone Gate screen.
- Relay Key and Biometric Relay Key: create named private keys; the biometric version captures the
  holder's identity instead. A Relay Key name can be up to 32 characters, and confirming it
  generates a ten-digit serial on the server. A key can be created once and never reset.
- Biometric Keycard and Biometric Operator Keycard: carry an identity, show the owner in the
  tooltip, and work with the scanner's Match biometric holder option. The Operator version also
  lists its stored private keys in the tooltip.
- Keycard Holder: carried 3x4 case for twelve keycards, with its own NBT storage, empty-slot ghosts
  and shift-click transfer. Stored cards survive inventory moves, death drops and world saves.
- Keycard Viewer: sneak-right-click a card to read every private key stored on it. The Creative
  Keycard shows the joke entry THE ENTIRE LIBRARY OF BABEL under
  You have access to EVERYTHING!!!!!.

Scanner security code and assignment:
- Security code screen: set a 1-6 digit code with one entry; later visits repeat it. Correct and
  wrong codes show SUCCESS!!! / FAILED!!! cards.
- Key assignment screen: ASSIGNED KEYS on the left, NON-ASSIGNED KEYS from the held Operator
  Keycard on the right, with click-to-move rows and wheel scrolling.
- Options: Match biometric holder, Lockdown mode, Lockout mode, Ignore private keys, Ignore
  biometric IDs, Override door locks, Force close and Reset security code.
- Lockdown closes every bound door and refuses cards, codes, keypads and redstone until it is
  lifted.
- Lockout shuts the reader for five minutes after three bad cards or codes; the Biometric Operator
  Keycard can still reach the code screen.
- Scanner audio: button3 on insert/success, button8 on denial and a looping bell1 while scanning.

### Safes
- Code Safe: a 1x1x1 steel safe with a keypad front. The first accepted 1-6 digit code becomes its
  code; later entries must match. There is no owner restriction, so anyone who knows the code can
  open it. A correct code shows the SUCCESS!!! card and then opens a 27-slot container.
- Biometric Safe: the same shell and 27-slot container, opened by a bound Biometric Operator Keycard
  or the Creative Keycard. A newly placed safe records the placer's biometric ID, and only a card
  carrying that ID can open it. Safes placed before this change stay unowned and accept any valid
  biometric card. Match user restricts access to the card's enrolled holder; with it off, any bound
  biometric operator card carrying the safe owner's ID opens the safe.
- Both safes save their contents and settings, show full item names and NBT tooltip lines in the
  container, and keep their slots hidden from hoppers and logistics automation.
- Both safes take three real hours of continuous mining with any tool and resist explosions.
- Each safe has a second options page:
  - Code Safe: Binding Activities, Lockout mode, Reset code and Void on destroy.
  - Biometric Safe: Match user, Binding Activities, Lockout mode and Void on destroy.
- Lockout mode stops access for five minutes after three failed codes or cards. Reset code clears
  the code so the next entry sets a new one.
- Void on destroy starts on: breaking the safe voids the safe item and everything inside it.
  Switching it off makes the broken safe drop its contents again.

Safe-to-door binding:
- Safe Binding Key: a small green USB key with a green name and a tooltip explaining its controls.
- Sneak + right-click a safe to start or finish a binding session, then sneak + right-click closed
  doors within 32 blocks to link or unlink them.
- A safe can link several doors. A door belongs to at most one safe, but a door already controlled
  by a keypad or scanner keeps that binding; the safe link is additive and both systems remain
  respected.
- Both safes have a Binding Activities toggle, on by default. When on, the safe's lockout closes
  every linked door once. Turning it off prevents new binding sessions and pauses the lockout-door
  response without deleting existing links.
- Breaking a safe or a door clears the link.

### Monitor desks and security terminal
Desks:
- 6 Monitor Setup (ntmdoors:monitor_setup, 3x3x1): six monitors, a keyboard, mouse and mousepad.
  The bottom row is solid, while the two upper rows use a half-depth collision wall over the
  monitors so the player can stand and jump on the front half of the desk but cannot walk through
  the screens.
- 3 Monitor Setup (ntmdoors:triple_monitor_setup, 3x2x1).
- Dual Monitor Setup (ntmdoors:dual_monitor_setup, 3x2x1, with the open right-middle cell left free).
- Dual Monitor Setup (short table) (ntmdoors:dual_monitor_setup_2x2, 2x2x1).
- Monitor (ntmdoors:single_monitor_setup, 2x2x1).
- All five place as one item, face the player, reserve their full footprint, and break as one
  structure when any cell is broken.
- Every monitor cell opens the same password-gated terminal. The desk and keyboard row stays inert,
  and sneak-right-click still lets blocks be placed against the monitors.
- The 6-monitor desk is split into nine cell models so every element stays inside the 1.12 model
  limits. The supplied 15-degree side-monitor yaw is rounded to 22.5 degrees, the closest legal JSON
  angle.
- Three block types (bottom/middle/top) each carry three columns, so the part and facing fit in the
  four metadata bits. The bottom core carries the terminal tile entity.

Terminal access:
- The first open offers to set a per-desk password; later opens require it. Passwords are stored as
  SHA-256 hashes on the desk core, checked server-side, and never sent to clients.
- The unlocked task menu lists Security, Opencomputers, Factory, Display, Notepad and Terminal
  Backup. Opencomputers and Factory are reserved menu entries and do not open a page yet; the other
  four are fully implemented.
- Every page has an EXIT control and uses the supplied mouse-click sound for buttons and rows; the
  Notepad's EXIT sits in its title bar.
- Physical monitor screens mirror the live terminal page. Each physical screen keeps its own page,
  selected Security net, tab and scroll position, so using one screen never changes the others.
  This per-screen state is the 1.0.50 ScreenState / GuiMonitorDisplayController refactor.

Security nets:
- Security is organised into named Security nets with per-desk device lists. The landing page lists
  each net with its device count; an Add security net row sits beneath them.
- Adding a net prompts for a name and uses Security net N when the name is left blank.
- Each net page has a Terminal Relay Key slot: hold a key, click the slot, then press Bind to link
  the key to that net. Rename changes the linked key's display name and Unlink clears the link.
  Delete net asks for confirmation, then removes the net and its device list and unlinks its key.
- A Devices / Events tab row switches between the device list and per-net event controls.
- Terminal Relay Key: sneak + right-click a monitor desk to start a binding session, then sneak +
  right-click doors, keypads, keycard scanners, motion sensors, Redstone Gates and speakers to add
  them, with a naming prompt for each device. Return to the same desk and sneak + right-click it
  again to confirm the whole list. Starting at a different desk discards an unconfirmed session.
- Door rows carry Open and Close buttons that control that door directly, including doors with no
  scanner or keypad binding; the terminal bypasses those local locks.
- Every other device row has an ON / OFF switch: off makes a keypad or scanner ignore input, stops
  a motion sensor detecting, forces a Redstone Gate output low, and mutes a speaker. The switch
  state is saved on the device.
- Events: System Shutdown idles every device in the net; System Lockdown closes all net doors and
  keeps them shut; Trigger Alarms sounds every speaker; Disable Keypads, Disable Scanners, Disable
  Sensors and Disable Redstone Gates switch off those device families. Close all doors and Open all
  doors are one-shot actions.
- Event state is stored in the world save and stays enforced while the desk chunk is unloaded.
  Toggling an event never changes device bindings.
- A key links to one net at a time and a net accepts one key. Starting a linked key at another desk
  reports Key is already linked.
- Remote access: clicking a linked device opens its screen while the player remains at the terminal.
  The session requires the player to stay within reach of the desk and the device to remain in the
  confirmed net; it expires after ten minutes of inactivity. Keypads and scanners still ask for
  their security codes. A linked door opens the first loaded scanner controlling it, or reports No
  scanner. Escape returns to that net's linked-device list.
- Each physical screen renders a passive SECURITY status panel with net and device counts plus the
  active event state. Clicking any screen opens the normal terminal GUI.

Display wallpapers:
- A per-screen Display task: five built-in wallpapers plus a Terminal tile that restores the normal
  terminal page.
- Selecting a tile applies it immediately to the screen that was clicked.
- Only packaged images are offered; custom URL import is not supported, so a monitor never makes an
  outbound network request.
- The choice is stored on the desk and survives restarts. Built-in source images live in
  source-art/display/ and are packaged under assets/ntmdoors/textures/display/.

Notepad:
- A shared multi-document editor stored on the desk: up to 16 documents of 8,192 characters each.
- The sliding left sidebar lists documents, creates new ones, and renames or deletes the selected
  document.
- Notes open as a blank paper page with keyboard editing, wrapped lines and scrolling. Save is at
  the bottom right and EXIT is in the title bar.
- Closing or switching documents with unsaved changes offers Save, Discard and Cancel.
- Leaving the terminal with EXIT keeps the current document and the document list displayed on the
  physical monitor screen. A saved wallpaper steps aside while the notebook is shown and returns on
  the task menu.
- Documents are stored in the desk's world NBT and shared by everyone using that terminal. Holding
  a key repeats typing.

Terminal backup:
- Terminal Backup Key: a black and red USB key. A blank key shows no data; an uploaded key lists its
  saved net and document counts in the tooltip.
- Initiate backup: put a Terminal Backup Key in the left slot and press Upload to write every
  Security net, device binding, event state, Notepad document, wallpaper, saved screen page, next ID
  and the terminal password hash onto that key. Put a blank Terminal Backup Key in the right slot
  and press Backup; the copy takes ten seconds and uses the same progress bar, loop and completion
  chime as the keycard programmer's legacy backup.
- Restore backup: opens the same console with a single key slot. Press Restore to overwrite the
  current terminal with the key's saved data. The key is not consumed. Backups made before password
  support keep the target terminal's current password.

### Speaker
- A 1x1x1 black-ash cabinet with a woofer, tweeter and bass reflex port.
- Shift-right-click with any item or an empty hand opens a safe-style toggle screen with Enabled,
  four selectable sounds (Air Raid, Facility, Industrial, EAS), a 1-64 block range slider and a
  0-100% volume slider. Anyone may use it.
- While enabled and receiving redstone power, it loops the selected alarm until the signal or
  Enabled is removed. The alarm uses a client-side loop, so switching off redstone or Enabled stops
  it immediately instead of letting a long alarm ring out.
- The alarm is mixed at the listener, so looking toward or away from the speaker does not change its
  loudness; only distance inside the configured range fades it.
- The sound, range, volume and enabled state are saved with the block.
- A normal right-click with the Redstone Relay Key starts or finishes a wireless binding session, and
  starting the alarm pulses every linked Redstone Gate.

### Motion Sensor
- A compact 8x8x1.375 surface-mounted PIR sensor with an off-white ABS housing, charcoal bezel,
  ringed concentric Fresnel lens and a status light.
- It can be placed on floors, walls and ceilings; the clicked face becomes the lens direction. The
  collision and selection boxes follow the lens direction.
- It scans the cells selected inside a 5x5 footprint that projects five blocks away from the
  mounting surface along the sensor's facing, and checks every card in a player's inventory against
  the private keys and biometric IDs assigned through its console. Detection goes through walls.
- A normal right-click with the Motion Relay Key opens the console. Page three is a 5x5 grid:
  left-click adds one block of depth to a column, right-click removes one, and opacity shows the
  selected depth. The centre cell keeps the green sensor dot. Sneak + right-click the sensor toggles
  a client-side transparent blue projection of the selected cells; sneak + right-click again hides
  it.
- Page two has Detect players, Detect hostile mobs and Detect neutral mobs; all three start on, so
  every living entity type is covered. Non-player living entities are always unauthorized
  intruders, while players use the card rules above.
- Persist within bounds is also on page two: when on, a linked gate stays powered while any entity
  matching an enabled entry event remains inside, and releases as soon as the area is empty. Persist
  out of bounds is the inverse and mutually exclusive with it: the gate is powered while the area is
  empty and the hold drops as soon as anything steps in. When several out-of-bounds sensors share
  one gate, every one of them must be empty.
- Status light: green means idle, blue means authorised players are inside, red means any
  unauthorized player or mob is inside, and yellow means the sensor is disabled or has no area
  bound. Creative right-click cycles the light for preview.
- Page four is the red REDSTONE page with Authorized entry, Unauthorized entry, Sensor disabled and
  Sensor enabled event switches. Sneak + right-click the sensor with the Redstone Relay Key to start
  or finish a gate-binding session, then sneak + right-click gates to link them. With both
  persistence modes off, each enabled event pulses every linked gate on the matching entry edge.

### Redstone and wireless control
- Redstone Gate: a full-cube redstone component with separate off and on textures. It starts off,
  turns on while it receives redstone power or a wireless pulse, and emits a full-strength signal
  while on. Redstone dust sitting on top is refreshed when the gate switches, so it cannot stay
  latched after the signal or a hold is removed.
- A wireless event keeps the gate powered for its configured duration; another event extends the
  pulse. The settings screen has Stay active after signal, Invert operation, and activation duration
  controls from 1 second to 5 minutes using +1/+5/+10/+20 second and matching subtract buttons. Both
  plain and Biometric Operator Keycards, and the Creative Keycard, open the screen.
- A gate can also be the start of a relay-key session: link other gates and doors to its output, and
  they follow it on and off. Links are directional, work in the same dimension, and a link that
  would close a feedback loop is refused.
- Redstone Relay Key: a red-named creative key. Sneak + right-click a safe, scanner or motion sensor
  to start or finish a wireless binding session, then sneak + right-click a Redstone Gate to link or
  unlink it. On a keypad or speaker, a normal right-click starts or finishes the session; sneak +
  right-click opens the keypad screen, while the speaker uses shift-right-click for its own screen.
  Sneak + right-click a gate to start or finish a gate session, then sneak + right-click other gates
  to relay the signal or doors to open and close them with that gate. Devices and gates can be
  linked many-to-many in the same dimension. Doors are driven by gate sessions only, breached doors
  refuse the link, and security doors accept it only after their owner enables Redstone access with
  the Monocle.
- Redstone Monocle: a red-named creative diagnostic item. While held in either hand it draws the
  loaded wireless links through walls: red for gate-to-gate, amber for gate-to-door, and blue for
  device-to-gate. Sneak + right-click a security door as its owner to toggle whether that door
  accepts redstone and gate links; other players are refused.
- Weapons Relay Key: a red creative key. Sneak + right-click opens a mode screen: Regular Bounding
  links any explosive block to Redstone Gates (a powered gate triggers it immediately), and Dead
  Man's Hand hard-locks the explosive so anyone without the matching key sets it off by
  right-clicking, left-clicking, breaking it, or placing/breaking a block next to it. The key holder
  can mine it safely. Works with any explosive block, not only ICBM.
- Both safes and the keycard scanner have a third Redstone page with a red panel tint and scrolling.
  Event toggles start off and pulse every linked gate for that gate's configured activation duration
  when enabled:
  - Code Safe: Code fail, Code success, Binding activities, Lockout.
  - Biometric Safe: Scan fail, Scan success, Match holder fail, Match holder success, Lockout.
  - Keycard Scanner: Scan fail, Scan success, Match holder fail, Match holder success, Private key
    fail, Private key success, Biometric fail, Biometric success, Lockout.
  - Keypad (Redstone Relay Key screen): On fail, On success.
- Safe-to-door, scanner-to-door, keypad and safe-binding links are untouched. Breaking a safe,
  scanner, keypad, gate or linked door clears its reciprocal wireless links.

### Breaching and demolition
- Thermite Charge: a framed breaching charge with a flat 16x16 item sprite and a 3D placed model. It
  mounts flush to the clicked block or door face in all six directions and sits on the door's hitbox
  surface. Silo hatches, the transition seal, the roller blast door and the Vault-Tec door refuse
  placement.
- Flint and steel lights a five-second fuse with a beep countdown, smoke, flame particles and a
  supplied explosion sound. While it burns, the attached door ignores hand clicks, redstone,
  keypads, scanners, safes, security nets and the screwdriver; breaking the charge defuses it.
- Detonation breaches a supported door: the animated moving panel and its collision are removed
  while every static frame cell and frame box stays, and the door becomes permanently unusable.
  Breached doors count as open for mob pathing.
- A charge on a normal block destroys that block; unbreakable blocks are left alone. A burning
  charge that loses its support or attached door detonates instead of dropping.

### Building sets
Concrete:
- The full NTM CE concrete building set: plain, smooth, 16 dyed, Builder's Choice, concrete bricks,
  pillar, rebar, asbestos, Über Concrete and Moldy Debris.
- 61 placeable block ids plus 6 technical double slabs, covering 142 texture/metadata variants.
  Creative and HEI list 127 of them; Über Concrete stages 1-15 are deliberately hidden and remain
  reachable by metadata.
- Cubes are one block id per family; metadata selects the texture. Stairs stay one block id per
  texture because BlockStairs already uses its metadata bits for facing and half. Slabs use one
  block id per family with variant and half, plus a technical _double_slab block for the double
  form.
- Über Concrete decays through sixteen stages on random ticks; the last stage crumbles into Moldy
  Debris that falls like sand or gravel.
- Concrete has crafting recipes, including half-scale crafting-table stand-ins for CE's chemical
  plant and crystallizer steps. Smooth, asbestos and rebar concrete use clay, string and iron bars
  respectively. Blocks make slabs and stairs, never the reverse.
- Every concrete cube, stair and single slab is registered under concrete; full cubes are also under
  blockConcrete.
- The concrete families are registered as flat Chisel carving groups: concrete, concrete_stairs,
  concrete_slabs, concrete_colored, concrete_colored_stairs, concrete_colored_slabs,
  concrete_bricks, concrete_bricks_stairs and concrete_bricks_slabs. Pillar, rebar, asbestos and
  Über Concrete are not registered.
- Shift + scroll cycles a held concrete stack through its texture family. The cycle modifier is
  rebindable under Controls -> HL Blocks.

HL Blocks:
- The included HL Blocks set: three simple blocks and seven metadata groups: freezer, fifties,
  crete, duct, lab, tunnel and generic.
- Every included HL block is registered under the blockhl ore dictionary entry.
- HL Blocks are creative-only and are listed in the NTM Doors creative tab. Shift + scroll also
  cycles their metadata families.

Ultra High Performance Concrete:
- Ultra High Performance Concrete: six grayscale shades: original, light gray, gray, dark gray,
  charcoal and black. Every variant takes three real hours of continuous mining with any tool.
- Blast resistance is an explicit allow-list: only ICBM Classic nuclear, antimatter and red matter
  warheads can damage it. Thermobaric, TNT, creepers and every other explosion are fully resisted.
  The hard set reports iron as its material so ICBM's exothermic/endothermic terrain beams skip it.
- UHPC Panel: a decorative set with the same six textures and vanilla-concrete hardness, so it
  breaks and blasts apart normally.
- The hard set carries the GBU-57 not included tooltip; the soft panels do not.
- Both sets register under concrete and blockConcrete, are creative-only and are not registered in
  a Chisel group.

### Documents Folder
- A carried folder item drawn as three stacked sheet layers, 3 px deep in total, with only the
  middle layer's page edge protruding.
- Right-click opens a twenty-page editor styled as an open manila folder in the item's tan, grey and
  dark-red palette, with the writing sheet in white behind a thin ink border.
- Typed caret with click-to-place, arrows, Home/End, Delete/Backspace, Ctrl+V paste and word wrap.
- Enter starts a new line; press it twice for a blank paragraph gap.
- Bottom index tabs jump to any page; arrows, Page Up/Down and the mouse wheel also flip pages.
- Auto-saves on close, with no signing step. Pages, custom folder name and last page are stored in
  NBT and synchronised to the server.
- Reopens on the page you closed on. The top-right title is editable: click to rename, Enter saves,
  Esc cancels, clearing restores the default name.
- The editor screen is scaled up 1.5x, with a fit guard for smaller windows. The tooltip shows the
  number of pages written.

### Rendering, sounds and compatibility
- OBJ/TESR door rendering with per-group translate/rotate animations, X/Y/Z clipping and shared door
  sound events. 28 sound entries cover doors, alarms, scanners, keypads and machines.
- 3D door item rendering in the inventory, hand and on the ground from the same OBJ model, matching
  HBM's door item renderer.
- Minecraft 1.12.2, Forge 14.23.5.2847+ (tested on 14.23.5.2860).
- Requires Chisel 1.12.2-1.0.2.45. No NTM installation is required. Every model, texture and sound
  is bundled.
- No configs and no NTM dependency. The mod adds no global worldgen.
- New blocks and items register after the existing entries, so saved numeric IDs keep their
  positions. Existing 1.0.44 worlds load normally.
- The screwdriver and the concrete set have crafting recipes. Doors, keypads, scanners, programmers,
  safes, cards, holders, folders, monitors, redstone devices, speakers, sensors, Thermite Charges,
  Spatial Disrupters and UHPC are creative-only unless a pack adds its own recipes.
- All doors, tools, cards, machines, monitors, concrete and HL Blocks are listed in the NTM Doors
  creative tab.

### Credits and license

NTM Doors is a standalone Minecraft 1.12.2 port of the door system and related security equipment
from HBM's Nuclear Tech Mod. It is not affiliated with the original authors, and no endorsement is
implied.

Credits:
- HBM's Nuclear Tech Mod and contributors: original door system, door models, textures, sounds and
  reference behaviour. GitHub: https://github.com/HbmMods/Hbm-s-Nuclear-Tech-GIT
  CurseForge: https://www.curseforge.com/minecraft/mc-mods/hbms-nuclear-tech-mod
- HBM's Nuclear Tech Mod Community Edition (NTM CE): concrete assets and reference behaviour.
- Neorussia's HL Blocks: HL Blocks assets and original block definitions.
- Office-door assets: original recreations inspired by the Black Mesa/Half-Life office-door style.
  They are not extracted from Black Mesa or Half-Life game files. Black Mesa and Half-Life are
  properties of their respective owners; no endorsement is implied.
- Developers of the port: Lead Developer KYN4; Advisors and Contributors Oliver509, Unitazer,
  Yordi111 and mxobxx; and an Unknown third party.
- Playtesters: Neeyo, Creg2, SuperObama, Juniper Kynour and Gloo.

License:
- The project code and original assets are released under the GNU Lesser General Public License,
  version 3 (LGPL-3.0). See LICENSES/LGPL-3.0.txt for the full license text.
- HBM-derived door models, textures, sounds and behaviour are used under the LGPL-3.0. The concrete
  set is derived from NTM CE, and the HL Blocks set is derived from Neorussia's HL Blocks project,
  both under the LGPL-3.0. See NOTICE for the exact file lists and attribution.
- Office-door models and textures are original recreations and are released under this project's
  LGPL-3.0 license. The door latch sound was supplied by the project owner.
- AI assistance: AI tools were used during development for code work and some asset variants, under
  human review and testing. See AI_DISCLOSURE.md for the exact scope. All features were tested in
  singleplayer and on dedicated servers, quality assured, and reviewed before release.

1.0.44
FEATURES
- Security doors now record the player who placed them as their owner. By default they still
  require a keycard scanner or the Creative Keycard; the owner can opt a security door in to
  redstone and Redstone Gate links by sneak + right-clicking it with the Redstone Monocle. Other
  players are refused, and security doors placed before owner tracking have no recorded owner and
  cannot be enabled until replaced.
- Added the Redstone Monocle, a red-named creative diagnostic item. While held in either hand it
  draws loaded wireless Redstone links through walls (red: gate to gate, amber: gate to door,
  blue: device to gate). Sneak + right-click an owned security door with it to toggle Redstone
  access.
- The Redstone Relay Key can start a binding session from a Redstone Gate (sneak + right-click),
  then link other gates to relay its signal or link doors to open/close with that gate. Links are
  directional, same-dimension, and refuse feedback loops. Breached doors refuse gate-door links;
  security doors accept them only after owner-enabled Redstone access. Existing device/gate and
  safe/scanner/keypad links are unchanged.
- Added the Developer Keycard (gold name) for pack developers integrating security systems into
  structures. It behaves like a normal RFID card but displays stored private keys and biometric
  IDs as Unknown. Excluded from the keycard programmer card page.
- Added Level 1-12 Access Keycards, programmable/usable numbered keycards available from the
  keycard programmer card page.

1.0.43
FEATURES
- Added the Thermite Charge, a framed breaching charge with a flat 16x16 item sprite and a
  supplied 3D placed model. It mounts flush to the clicked block or door face in all six
  directions and sits on the door's hitbox surface. Silo hatches, the transition seal, the
  roller blast door and the Vault-Tec door refuse placement.
- Flint and steel lights a five-second fuse with a beep countdown, smoke, flame particles and a
  supplied explosion sound. While it burns, the attached door ignores hand clicks, redstone,
  keypads, scanners, safes, security nets and the screwdriver; breaking the charge defuses it.
- Detonation breaches a supported door: the animated moving panel and its collision are removed
  while every static frame cell and frame box stays, and the door becomes permanently unusable.
  Breached doors count as open for mob pathing. A charge on a normal block destroys that block;
  unbreakable blocks are left alone. A burning charge that loses its support or attached door
  detonates instead of dropping.
FIXES
- The Spatial Disrupter can now be broken in creative mode while remaining unbreakable in
  survival.

1.0.42
FEATURES
- Added Ultra High Performance Concrete: six grayscale shades (original plus five darker tones),
  three-hour mining time, and blast resistance that only allows ICBM nuclear, antimatter and red
  matter warheads through.
- Added the decorative UHPC Panel set with the same textures and vanilla-concrete hardness.
- Added the Weapons Relay Key: Regular Bounding links any explosive to Redstone Gates; Dead Man's
  Hand hard-locks an explosive so anyone without the matching key sets it off by interacting with
  it, while the key holder can mine it safely.
- Added the Spatial Disrupter: a bedrock-hard decorative machine that, when activated, converts
  every hard UHPC block in a 16x16 chunk area into the soft UHPC Panel and then consumes itself.
FIXES
- Removed the hard set's tooltip from the soft UHPC Panel.
- Moved the Blast Shutter flush against the blocks behind it, with matching collision and
  selection boxes.
- Fixed the Spatial Disrupter self-destruct to remove its block outside the tile-entity tick loop,
  avoiding a server-side ConcurrentModificationException.

1.0.36
CHANGES
- Pressed the Motion Sensor front assembly flush against the back plate, reducing its depth from
  2.25 to 1.375 pixels.
- Updated the collision and selection boxes and the centred inventory model to the new depth.

1.0.35
CHANGES
- Pressed the Motion Sensor's front assembly into the back plate, reducing its depth from 4.5 to
  2.25 pixels.
- Updated the collision and selection boxes and the centred inventory model to the new depth.
- Kept the 8x8 footprint, ringed lens and status-light behaviour.

1.0.34
CHANGES
- Reduced the Motion Sensor to a smoke-detector-sized 8x8 footprint and 4.5 pixel depth.
- Rebuilt the lens with a defined metal border and concentric Fresnel rings, removing the central
  cross.
- Added a separate centred model for the inventory icon so the shallow housing does not sit
  off-centre in the GUI.

1.0.33
CHANGES
- Scaled the Motion Sensor housing down to a 10x10 footprint and 10.5 pixel depth.
- Rebuilt the lens from the supplied rounded reference, with noise and a symmetrical
  four-quadrant Fresnel pattern.
- The Motion Sensor can now be placed on floors, walls and ceilings. The clicked face becomes the
  lens direction, and the collision and selection boxes follow it.
- The status light now lives on the tile entity and is applied through the actual block state, so
  all four colours work with six-way facing. Creative right-click cycles the preview.

1.0.32
FEATURES
- Added the Motion Sensor block with a 16x16 wall-mounted PIR model, a symmetrical Fresnel lens
  and four status-light textures: green for idle, blue for authorised personnel, yellow for
  maintenance and red for motion. Detection logic is not wired yet.
- Added the Motion Sensor to the NTM Doors creative tab.

## Internal development history

The public 1.0.31 release was the cumulative build of the internal 1.0.31-1.0.47 changes. Entries
below are internal build numbers, not public releases; the public 1.0.32-1.0.44 notes above are
cumulative release builds with different content.

Internal 1.0.47
FIXES
- Concrete and HL Blocks now appear in the NTM Doors creative tab. The separate NTM Concrete tab
  and the vanilla Building Blocks placement were removed.
- Renamed the SCP access cards from levels 1-6 to 0-5, including their registry names, models,
  textures and display names. Existing level 6 cards are remapped to level 5 when an old world
  loads; the shared 1-5 registry names remain valid.

Internal 1.0.46
FEATURES
- Added the NTM CE concrete building set: plain, smooth, 16 dyed, Builder's Choice, bricks,
  pillar, rebar, asbestos, Über Concrete and Moldy Debris.
- Added the included HL Blocks: three simple blocks and seven metadata groups.
- Added metadata families for concrete cubes and slabs, flat Chisel carving groups, shift-scroll
  cycling, recipes and `concrete` / `blockConcrete` / `blockhl` ore dictionary entries.
- Added the single-slab blockstate key-order fix.
CHANGES
- Chisel 1.12.2-1.0.2.45 is now required.
- Concrete and HL Blocks register after all existing blocks and items, so saved numeric IDs do not
  move.
- Chisel stairs and slabs register one canonical state per texture instead of every orientation, so
  carving no longer cycles through stair facings or slab halves.
FIXES
- Fixed the concrete slab model lookup by writing blockstate keys in the order Forge uses.

Internal 1.0.45
FEATURES
- The Speaker now offers four selectable alarms: Air Raid, Facility, Industrial and EAS.
- Added an independent 0-100% volume slider next to the range slider.
- Speaker alarms now use a client-side loop, so switching off redstone or Enabled stops the
  selected sound immediately instead of letting a long alarm ring out.

Internal 1.0.44
FEATURES
- Added a 1-64 block range slider to the Speaker screen, defaulting to 32. The range controls how
  far the alarm is heard; the value is saved with the block.
- Speakers can now join the Redstone Gate network. A normal right-click with the Redstone Relay Key
  starts/finishes the speaker's binding session, then gates are linked as usual. Starting the alarm
  pulses every linked gate.

Internal 1.0.43
FEATURES
- The Speaker is now functional. Shift-right-click (any held item or empty hand) opens a
  safe-style toggle screen with Enabled and Sound; anyone may use it. While enabled and receiving
  redstone power, it loops the existing lockout alarm until the signal or Enabled is removed.
  The alarm is the first placeholder sound; the selected sound is saved with the block.

Internal 1.0.42
FIXES
- The Speaker now uses the safe's non-opaque, non-full-cube rendering/support setup, so its
  recessed front and shallow driver/trim details are not culled by neighbouring blocks.

Internal 1.0.41
FEATURES
- Added the decorative Speaker block (`ntmdoors:speaker`). It is a 1x1x1 cabinet with a woofer,
  tweeter and bass reflex port, faces the player when placed, and has no tile entity or behaviour.

Internal 1.0.40
INTERNAL
- Removed unused Redstone Gate and Redstone Binding accessors.
- Cached each door's normalized item-model bounds instead of recalculating them every frame.
- Door rendering now skips redundant texture binds when consecutive groups share a texture.
- Removed the stale version-specific CurseForge 1.0.30 notes; the changelog and current
  CurseForge description are the maintained release documents.

Internal 1.0.39
FEATURES
- Keypads now have a separate GUI security code. Sneak + right-click with the Redstone Relay Key
  opens a code screen: the first entry sets the code, later entries must match before the keypad
  screen opens. The normal door code remains a separate code.
- The Redstone Gate screen now has Stay active after signal, Invert operation, and activation
  duration controls: +1/+5/+10/+20 seconds and -1/-5/-10/-20 seconds, clamped to 1 second - 5
  minutes. Both the plain and Biometric Operator Keycard can open the gate screen.
- Inverted gates are powered without input and switch off while a signal is present, including
  wireless pulses and connected redstone.

FIXES
- Added the missing item models for the security silo hatches, and limited the silo item preview
  to the hatch lid so both silo variants render correctly in hand.

Internal 1.0.38
FEATURES
- Keypads now work with the Redstone Relay Key. A normal click starts/finishes the wireless gate
  session; sneak + right-click opens a two-page keypad screen. Page one sets the first code, and
  page two has the On fail / On success gate toggles plus Reset Code, Override Door Locks and Force
  Close actions.
- Added security variants for both silo hatches. All 16 doors now have a `_security` form.
- Safes and security doors now take three real hours of continuous mining with any tool to break,
  and their blast resistance is raised so explosions cannot shortcut that.
- Normal and locked doors keep their existing break times.

Internal 1.0.37
FIXES
- The whole redstone network attached to a Redstone Gate now settles after a wireless pulse.
  The gate ignores input for one tick while it is forced off, so lines beyond the first dust
  drop to 0 and the gate cannot latch itself back on.

Internal 1.0.36
FIXES
- Fixed the Redstone Gate latching on when redstone dust sits on top of it. The pulse expiry
  now forces the gate off before it checks for real external power, so the dust can no longer
  feed the gate's own output back in as an input.

Internal 1.0.35
FEATURES
- The Creative Keycard now opens the scanner console directly on sneak + right-click, with no
  security code and even when the scanner has no bound doors.
- The Redstone Gate now has a screen, opened by sneak + right-clicking it with a Biometric
  Operator Keycard or the Creative Keycard. It uses the scanner's red page and is intentionally
  empty for now, ready for gate-specific controls.
- Wireless events now keep the gate powered for a full 20 ticks using an absolute expiry, so the
  pulse cannot lose a tick depending on tile-entity update order. Further events extend it.

Internal 1.0.34
FIXES
- Fixed Redstone Relay Key binding on Keycard Scanners. The scanner right-click guard
  canceled any held item except its allow-list, and the Redstone Relay Key was missing.
- Safes no longer expose their slots to hoppers or logistics automation. Their sided
  inventory is empty and their item-handler capability exposes zero slots.

Internal 1.0.33
FIXES
- Fixed the Redstone Relay Key not starting a binding session on sneak + right-click. Vanilla
  skips block activation while sneaking, so the Redstone binding now runs from the key's
  item-use path, matching the Safe Binding Key.

Internal 1.0.32
REDSTONE NETWORK
- Both safes and the keycard scanner have a third Redstone page with scrolling and a red
  panel tint. The safe page does not show the player inventory.
- Safe event toggles: Code fail, Code success, Binding activities and Lockout on the code
  safe; Scan fail, Scan success, Match holder fail, Match holder success and Lockout on the
  biometric safe.
- Scanner event toggles: Scan fail, Scan success, Match holder fail, Match holder success,
  Private key fail, Private key success, Biometric fail, Biometric success and Lockout.
- Event toggles are off by default. Enabled events pulse every linked Redstone Gate for 20
  ticks.
- Sneak + right-click a safe or scanner with the Redstone Relay Key to start/finish binding,
  then sneak + right-click a Redstone Gate to link or unlink it. Devices and gates can be
  linked many-to-many, in the same dimension, with no range limit.
- Breaking a safe, scanner or gate clears its reciprocal links. Existing safe-door,
  scanner-door, keypad and safe-binding links are untouched.

Internal 1.0.31
REDSTONE
- Normal and locked doors now both respond to redstone. Security doors still require a
  keycard scanner or the Creative Keycard, and lockdown still blocks redstone edges.
- Added the Redstone Relay Key. It has a red menu name and the tooltip "Allows Keypads,
  Keycard Scanners, and Safes to be bound to the Redstone Gate". The binding logic is not
  implemented yet.
- Added the Redstone Gate. It has a red menu name, starts off, switches to its on texture
  while receiving redstone, and emits a full-strength signal while on. The bound-activity
  logic is not implemented yet.

Internal 1.0.30
SAFE BINDING
- The Safe Binding Key now has a green name and lists its sneak + right-click controls in the
  tooltip. Sneak right-click a safe to start or finish a binding session, then sneak right-click
  closed doors to link or unlink them.
- A safe can link several doors. A door belongs to at most one safe, and can still be controlled
  by its keypad or scanner; those bindings are left untouched.
- Both safes have a Binding Activities toggle on the options page. When on, the safe's lockout
  closes every linked door once. Turning it off pauses linking and the lockout-door response
  without deleting existing links. Breaking a safe or door clears the link.

Internal 1.0.29
SAFES
- Code Safe: a 1x1x1 steel safe with a keypad front. The first accepted 1-6 digit code becomes
  the safe's code; later entries must match. There is no owner restriction, so anyone who knows
  the code can open it.
- The safe container has 27 slots and a second page with Lockout mode and Reset code. Lockout
  mode stops code entry for five minutes after three wrong codes; Reset code clears the code so
  the next entry sets a new one.
- Biometric Safe: the same shell and 27-slot container, opened by a bound Biometric Operator
  Keycard or the Creative Keycard. Its second page has Match user and Lockout mode.
- Both safes save their contents and settings, drop their inventory when broken, and show full
  item names and NBT tooltip lines in the container.
- The Creative Keycard opens both safes and every scanner directly.

CARDS
- SCP Level 1-6 access keycards, with Level 1-6 clearance tooltips.
- Googa security keycard, with the tooltip Security is goog and a gold name.
- The Biometric Operator Keycard lists its stored private keys in the tooltip.

FIXES
- The Biometric Relay Key now records the player UUID and name on dedicated servers. The old
  right-click check called a client-only ray trace and crashed the server.
- Operator Keycard scanner lookup uses the same server-safe ray trace.

Internal 1.0.28
Everything below is new since the 1.0.26 CurseForge release. The 1.0.26 jar contained
the doors, keypad and screwdriver only; 1.0.28 added the full keycard access-control layer
and the Documents Folder.

KEYCARD ACCESS CONTROL
- Keycard Scanner: wall-mounted reader with an LCD, security stripe and green/yellow/red
  lenses. Bind up to nine closed doors within 32 blocks using the screwdriver; bound
  doors close again after ten seconds. Cards only open a scanner when they carry one of
  its assigned private keys, and the Creative Keycard opens everything.
- Keycard Programmer: desk console with a card slot, live screen and three GUI pages.
  Bind Relay Keys to Operator Keycards and RFID cards, recolour cards with seven colour
  options, and run the Legacy Backup Programmer with its five-stage progress bar.
- RFID cards: blank plus red, violet, green, blue, black, orange and yellow variants.
- Themed keycards: Keycard with Blue Marking, Labyrinth, Engine Room, Terminal and
  Terragroup Labs Access.
- Operator Keycard: aimed at a bound scanner, opens its security code screen; elsewhere
  it shows its private keys.
- Creative Keycard: bypasses card checks on bound doors.
- Relay Key and Biometric Relay Key: create named private keys; the biometric version
  captures the holder's identity instead.
- Biometric Keycard and Biometric Operator Keycard: carry an identity, show the owner in
  the tooltip, and work with the scanner's Match biometric holder option.
- Keycard Holder: carried 3x4 case for twelve keycards, with its own NBT storage,
  empty-slot ghosts and shift-click transfer.
- Keycard Viewer: sneak-right-click a card to read every private key stored on it.
- Security door variants: fourteen doors now have a _security version that only a
  scanner (or the Creative Keycard) can open. The two silo hatches have no security
  variant.
- Keypads can bind and drive locked doors; security doors stay off limits, and a door is
  never driven by both a keypad and a scanner.

SCANNER CONTROL
- Security code screen: set a 1-6 digit code with one entry; later visits repeat it.
  Correct and wrong codes show SUCCESS!!! / FAILED!!! cards.
- Key assignment screen: ASSIGNED KEYS on the left, NON-ASSIGNED KEYS from the held
  Operator Keycard on the right, with click-to-move rows and wheel scrolling.
- Options: Match biometric holder, Lockdown mode, Lockout mode, Ignore private keys,
  Ignore biometric IDs, Override door locks and Force close.
- Lockdown closes every bound door and refuses cards, codes, keypads and redstone until
  it is lifted.
- Lockout shuts the reader for five minutes after three bad cards or codes; the
  Biometric Operator Keycard can still reach the code screen.
- Scanner audio: button3 on insert/success, button8 on denial and a looping bell1 while
  scanning.

DOCUMENTS FOLDER
- New carried folder item with a three-layer paper model.
- Right-click opens a twenty-page editor styled as an open manila folder in the item's
  tan, grey and dark-red palette.
- Typed caret with click-to-place, arrows, Home/End, Delete/Backspace, Ctrl+V paste and
  word wrap.
- Enter starts a new line; press it twice for a blank paragraph gap.
- Bottom index tabs jump to any page; arrows, Page Up/Down and the mouse wheel also flip
  pages.
- Auto-saves on close, with no signing step. Pages, custom folder name and last page are
  stored in NBT and synchronised to the server.
- Reopens on the page you closed on.
- Top-right title is editable: click to rename, Enter saves, Esc cancels, clearing
  restores the default name.
- The editor screen is scaled up 1.5x, with a fit guard for smaller windows.
- Tooltip shows the number of pages written.

FIXES
- Fixed multiplayer access holes and kept scanner/keycard state in sync.
- Tightened keypad/scanner access tiers and restored keypad control of locked doors.
- Fixed keypad binding, reset scope, model caching and collision-box clipping.
- Door lighting and collision fixes: each side lights from its own room, glass QE doors
  pass light, the opened vault panel is solid, cargo doors opt out of light sealing, and
  doors stay lit when a block is placed against them.
- Fixed scanner and programmer item models and held transforms; programmer tooltips stay
  above JEI and keep their light rig.
- Halved the programmer backup loop volume.
- Added keypad success and failure sounds.
- Added item tooltips and card name colours.
- Version reset to 1.0.28 for the previous release (the CurseForge build before it: 1.0.26).
