# Safety sign configuration

Client rendering for placed safety signs lives in the `ntmdoors-signs` section of
`config/NTM Doors/ntmdoors.cfg`. Values are read once during pre-init; changing the file requires
a game restart.

| Category / key | Default | Meaning |
|---|---:|---|
| `render.RenderDistance` | `48` | Maximum distance in blocks (0-512) at which placed safety signs render, including their face and player text. Set to `0` to render at any distance. |

The limit is a client-side render cutoff applied through Forge's tile-entity render dispatcher
before any lightmap, lighting, GL state or geometry work is done. Signs beyond the distance are
skipped entirely; their block, stored lines and text scale are not unloaded or changed, and they
reappear when you move back within range. It affects both blank and written signs in the world;
the editor preview, inventory icons, item models, collision and interaction are unaffected.
At the default 48 blocks, body text is already sub-pixel and unreadable while the plate is still
identifiable. Lower values reduce per-frame sign work further on dense sign walls; higher values
suit large builds where sign plates must stay visible from farther away.

Example:

```ini
ntmdoors-signs {
    render {
        I:RenderDistance=48
    }
}
```
