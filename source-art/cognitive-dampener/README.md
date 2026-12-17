# Cognitive Dampener textures

`generate_textures.ps1` derives the Cognitive Dampener part textures from the
speaker part textures. Each 16x16 speaker texture is converted to a light grey
luminance ramp and given deterministic per-pixel noise, so the cabinet keeps the
speaker's panel, cone, trim and screw detail without reusing its black finish.

Run from the repository root:

```powershell
powershell -ExecutionPolicy Bypass -File source-art/cognitive-dampener/generate_textures.ps1
```

The generated files are written to
`src/main/resources/assets/ntmdoors/textures/blocks/cognitive_dampener_*.png`.

`cognitive_dampener.bbmodel` is the Blockbench source project for the full
Dampener model. It is generated from the runtime Java model by
`export_bbmodel.ps1`:

```powershell
powershell -ExecutionPolicy Bypass -File source-art/cognitive-dampener/export_bbmodel.ps1
```

`generate_compact_models.ps1` derives the Compact Cognitive Dampener's blockstate,
block model and centred item model from the regular Dampener's front face:

```powershell
powershell -ExecutionPolicy Bypass -File source-art/cognitive-dampener/generate_compact_models.ps1
```

`impact.mp3` is the supplied source recording for the entry sound. The runtime
copy is the mono 44.1 kHz Ogg Vorbis file
`src/main/resources/assets/ntmdoors/sounds/cognitive_dampener/impact.ogg`.

`chaos.png` is the supplied 16x16 Chaos status icon. The runtime copy is
`src/main/resources/assets/ntmdoors/textures/gui/chaos.png`.

`stress_test.ps1` runs the disposable Forge dev-server benchmark and writes
`docs/stress/dampeners.md` plus a timestamped CSV in `docs/stress/`. It builds
the test-only chunk-ticket mod under `stress-mod/` into
`run/mods/ntmdoorsstress-1.0.jar`; neither the harness nor its test mod is
packaged in the mod jar. The recorded benchmark and method notes are in
`docs/stress/dampeners.md`.
