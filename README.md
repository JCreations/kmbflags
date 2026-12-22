# KMB Flags

**KMB Flags** is a lightweight Fabric 26.4 mod adding customizable, blocky 3D waving flags, stackable vertical & horizontal flagpoles, slanted residential wall flags, ceremonial indoor flag stands, global weather-driven wind physics, PNG/JPEG image support, and an in-game Flag Designer.

## Features

- **Blocky 3D Waving Flags (5 Sizes)**: Rendered as stepped 3D voxel strips with a soft woven fabric finish in `Small (1.5×1)`, `3×5`, `6×10`, `9×15`, and `12×20` blocks. Larger flags wave slower and droop more heavily with organic gust/lull physics.
- **Global Wind Direction & Weather Speed**: Server-synced 8-way compass wind (`N`, `NE`, `E`, `SE`, `S`, `SW`, `W`, `NW`) that shifts every 5–30 minutes. Wind speed scales droop and flapping dynamically—settling into natural left-right S-folds in calm air and surging to 80–90%+ during rain and thunderstorms.
- **Stackable Flagpoles, Hoisting & Redstone Lighting**:
  - Vertical flagpoles auto-connect with base collars, shafts, and gold finials.
  - Bare-hand right-click any vertical pole block to drop the flag down and hoist it back up block by block.
  - Power any block of a flagpole column with redstone to light up a glowing beacon finial (light level 15) at the top.
- **Horizontal Crossbars & Flag Code Hanging Banners**: Place flagpoles sideways to create indoor/hallway crossbars. Placing a flag on a horizontal bar automatically centers it along the pole-set and hangs it vertically following Flag Code (top-left honor spot preserved on both sides).
- **Slanted Wall Flags**: Dedicated residential 45° wall-mounted flag block with dark-iron bracket, auto-scaled mahogany pole & gold finial, 3 residential sizes, and gravity-draped slow waving.
- **Ceremonial Indoor Flag Stands**: Dedicated brass-pedestal mahogany stand (~2.3 blocks tall) with gold eagle finial and a sleek, draped blocky ceremonial flag.
- **In-Game Flag Designer & Custom PNG/JPEG Support**:
  - Right-click in the air with a **Flag** item (or run `/kmbflags draw`) to paint on a `24×16` canvas with 20 colors, brush, flood-fill, eyedropper, and quick templates.
  - Or drop any `.png`, `.jpg`, or `.jpeg` into `config/kmb_flags/flags/` and run `/kmbflags reload`—automatically synced to all connected players.

## Controls & Commands

- **Bare-hand right-click a Flag / Horizontal Bar / Wall Flag**: Cycle size
- **Shift + bare-hand right-click**: Cycle flag texture
- **Bare-hand right-click a Vertical Flagpole**: Lower flag to bottom, then raise block by block
- **Bare-hand right-click an Indoor Stand**: Rotate mounted flag 90°
- **Right-click in air with a Flag**: Open the in-game Flag Designer

### Commands
- `/kmbflags draw [name]` — Open the Flag Designer GUI
- `/kmbflags list` — List all loaded flags
- `/kmbflags reload` — Reload `.png`/`.jpg`/`.jpeg` files from `config/kmb_flags/flags/` and sync to all players
- `/kmbflags give <flag> [size]` — Give a flag item (`small`, `3x5`, `6x10`, `9x15`, `12x20`)
- `/kmbflags set <flag>` / `/kmbflags size <size>` — Modify the flag you're looking at
- `/kmbflags wind [n|ne|e|se|s|sw|w|nw|random]` — Check or set wind direction
- `/kmbflags wind speed <0-100|auto>` — Set wind speed or return to automatic weather-driven wind

## Requirements
- **Minecraft**: `26.4`
- **Fabric Loader**: `0.20.0+`
- **Fabric API**: Required on both client and server
- **Java**: `25+`

## License
MIT License — see [LICENSE](LICENSE).
