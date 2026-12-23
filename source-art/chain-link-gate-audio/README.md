# Chain Link Gate Audio

Shared short open/close chain-link rattle cue for the **Chain Link Fence Gate** and the **3 by 1
Chain Link Fence Gate**.

## Source and license

- **Sound:** `sound/ambient/levels/outland/ol12chainlinkopen.wav` from the Portal 2 public sound
  library `sourcesounds/portal2`.
- **Source page:** https://github.com/sourcesounds/portal2
- **Source file:** `ol12chainlinkopen.wav` (10.138 s, mono PCM WAV, 22.05 kHz), saved alongside
  this README as `source-art/chain-link-gate-audio/ol12chainlinkopen.wav`.
- **License:** Portal 2 is a property of Valve Corporation. The repository obtained the file from
  a public sound library, but public availability is not by itself a license for GPL-3.0
  redistribution. The converted cue is treated as a third-party asset, excluded from the
  project's GPL-3.0-only grant, and documented alongside the Portal 2 fizzler sounds and Shroud
  Gateway audio in `NOTICE`, `CREDITS.md` and `docs/licensing.md`. No endorsement is implied.

## Files

| File | Purpose |
|---|---|
| `ol12chainlinkopen.wav` | Portal 2 public library source recording (10.138 s mono 22.05 kHz chain-link gate opening with continuous rattle) |
| `convert_audio.ps1` | Trims the opening 1.20 s chain-link rattle and converts it to the runtime mono 44.1 kHz Ogg Vorbis cue |
| `README.md` | Source, license and conversion notes |

Generated runtime asset (written by the script):

| Runtime asset | Contents |
|---|---|
| `sounds/doors/door_chain_link_gate.ogg` | 1.20 s mono 44.1 kHz Ogg Vorbis cue (`13,063` bytes, mean volume about -20.9 dB, peak about -4.5 dB) |

## Conversion

The source opens with the chain-link gate clank and continuous rattle, then keeps rattling for
about nine seconds, so the cue takes the first 1.20 s and keeps it short for the 30-tick gate
swing:

- Trim: **0.00-1.20 s** -> **1.20 s**.
- Level: **+3.0 dB** (mean about -20.9 dB, peak about -4.5 dB, matching the level of the other
  short gate cues).
- Fades: **20 ms** fade-in and **200 ms** fade-out.
- Format: mono, 44.1 kHz, Ogg Vorbis (`libvorbis -q:a 4`).

Rebuild the runtime asset:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File source-art/chain-link-gate-audio/convert_audio.ps1
```

## Mod use

- `DoorDecls.SND_CHAIN_LINK_GATE = DoorDecl.sound("door_chain_link_gate")` is appended after
  `SND_BARRED_GATE` (the previous last sound declaration), so every previously saved sound registry
  ID keeps its position.
- `sounds.json` maps `door_chain_link_gate` to `ntmdoors:doors/door_chain_link_gate` with category
  `block`.
- Both `CHAIN_LINK_FENCE_GATE` and `CHAIN_LINK_FENCE_GATE_3X1` use
  `.sounds(SND_CHAIN_LINK_GATE, null, null)`, playing the short cue at the start of both opening
  and closing in place of the previous shared latch clicks.
