# OmniAim

A client-side Fabric mod for Minecraft 26.3 that gives each mouse direction its own speed,
and learns those speeds from your missed and landed hits.

Most people don't aim equally well in every direction. You might flick left accurately but
always stop short when flicking right. OmniAim splits mouse movement into direction slices
(4, 8, 16, 32 or 64), and each slice has its own speed multiplier:

- **Fell short** (the target was still ahead of your crosshair): that direction gets a bit faster.
- **Overshot** (you went past the target): that direction gets a bit slower.
- **Hit**: that direction is about right, so it changes less from then on.

Over time each direction settles on the speed you actually aim well with.

> OmniAim never moves the camera by itself. It only scales your own mouse movement, the same way
> a sensitivity setting does. It is not aim assist.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20.1 or newer for Minecraft 26.3.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
3. Download `omniaim-x.y.z.jar` from [Releases](https://github.com/candydaisy/OmniAim/releases)
   and put it in your `mods` folder.

Requires Java 25. The mod is client-only, so servers don't need it.

## Settings

Press **O** in game to open the settings. You can rebind the key under
Controls → Key Binds → OmniAim.

| Setting | Choices | What it does |
|---|---|---|
| OmniAim | On / Off | Off gives a plain vanilla mouse and stops learning. Learned speeds are kept for when you turn it back on. |
| Direction slices | 4 / 8 / 16 / 32 / 64 | How finely directions are split. Changing it keeps what's been learned. |
| Miss check | At swing / Aim replay | How a miss is judged (see below). |
| Learning | On / Off | Off keeps applying the learned speeds but stops changing them. |

Settings save when you close the screen.

### Miss checks

- **At swing:** compares the direction you were moving with where the target was, at the moment
  you clicked. It's simple, but noisy against moving targets. If you click while still swinging
  toward a target, the target is always "ahead", so this check leans toward speeding things up.
- **Aim replay:** looks back over the last half second of your aim path, measured relative to
  the target.
  - It stopped before the target: **fell short**.
  - It passed the target and came back: **overshot**.
  - Anything unclear: ignored.

  Aim replay handles strafing mobs and players better.

### What counts as a miss

A swing only counts as a miss when there was a living mob or player within 6 blocks and
within 12° of your crosshair. These swings are ignored:

- swinging at nothing, or mining a block that is closer than the target
- a target that is just out of reach while your crosshair is already on it
- attack cooldown, or when you're a spectator
- while Smooth Camera (cinematic camera) is on
- when your mouse barely moved before the swing

## Config file

Everything is stored in `config/omniaim.json`, including the learned values. **Delete the file to
reset learning.** It also has settings the menu doesn't show:

| Key | Default | Meaning |
|---|---|---|
| `targetRange` | 6.0 | How far away (in blocks) a target can be. |
| `targetCone` | 12.0 | How far off the crosshair (in degrees) a target can be. |
| `refAngle` | 5.0 | How big a miss (in degrees) counts as full size. |
| `baseStep` / `minStep` | 0.05 / 0.01 | Largest and smallest change per miss (5% and 1%). |
| `hitDecay` | 0.9 | How much each hit shrinks the step size. |
| `minMult` / `maxMult` | 0.5 / 2.0 | Speed limits for any direction. |
| `historyMs` | 150 | How much recent mouse movement decides "which direction you were moving". |

If the file can't be read, OmniAim starts from defaults and keeps the broken file as
`omniaim.json.bak`.

## Multiplayer

- Works on any server. Nothing is sent to the server, and the server only sees you turning.
- Other players count as targets. Use **Aim replay** for PvP.
- Hits and misses are judged on your screen, so lag can occasionally mislabel a swing.
- **Some servers forbid client mods. Check the rules before using it.** To be safe, turn
  OmniAim off with O.

## Known limits

- Learning is saved when you leave a world or close the game. A crash loses that session's learning.
- Hitting non-living entities (item frames, boats) counts as a hit.
- The settings screen has no title text, only its buttons.

## Building

```sh
./gradlew build       # jar in build/libs/, runs the unit tests
./gradlew runClient   # starts a dev client with the mod
```

The maths lives in `src/main/java/com/omniaim/core` (plain Java, unit-tested). The game hooks are
in `src/client/java/com/omniaim/client`. The design is in
[`docs/superpowers/specs/2026-12-06-omniaim-design.md`](docs/superpowers/specs/2026-12-06-omniaim-design.md).

## License

MIT
