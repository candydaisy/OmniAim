# OmniAim design

Date: 2026-12-06
Target: Minecraft 26.3, Fabric (Loader 0.19.x, Loom 1.17, Gradle 9.6), client-side only.

## Intent

Mouse speed that adapts to the player, per direction. The circle of mouse motion is split
into N slices (4, 8, 16, ...), each with its own speed multiplier. When the player swings at a
mob or player and misses, the mod works out whether they *fell short* or *overshot* in the
direction they were moving, and nudges that slice's multiplier up or down. Over time each
direction settles on the speed the player actually aims well with.

## Goals

- Per-direction speed multiplier applied to raw mouse input, N slices configurable.
- Learn from misses: fell short -> faster in that slice, overshot -> slower (approach A).
- Learn from hits: a hit means that slice is about right, so it becomes less jumpy (approach C).
- Learned values persist across sessions.
- Core maths is plain Java with unit tests; game hooks stay thin.

## Non-goals (for now)

- Settings screen (key O, rebindable): on/off, slice count (learning carried over), miss check, learning. Deleting the JSON file resets learning.
- No reset button yet.
- No learning from block breaking or attacking with no target nearby.
- No spreading a change to neighbouring slices.
- Trajectory replay (approach B) is a later phase, see the end of this doc.

## Anti-goals (a failure even if it "works")

- The mod must never move the camera on its own. It only scales the player's own input. It is
  not aim assist.
- Aim must never feel unpredictable: changes are small per miss and bounded overall.
- One noisy miss must not wreck a direction.

## Approaches considered

- **A. Swing-time check:** at a miss, compare the recent mouse motion direction with the
  direction from the crosshair to the nearest target. Simple, testable; noisy on moving targets.
- **B. Trajectory replay:** keep ~0.5 s of crosshair and target history, detect "passed the
  target and came back" (overshoot) vs "stopped before it" (short). More accurate, ~3x code,
  needs tuning. **Deferred to phase 2.**
- **C. Learn from hits:** hits calm a slice so learning settles down.

**Picked by the user: A + C now, B later.**

## How it works

### 1. Slices

- `N` from config, a power of two from 4 to 64 (default 8). Any other value -> fall back to 8
  and log a warning. *(Builder's call: power of two matches "4, 8, 16, ...".)*
- Mouse space: `+x` = right, `+y` = down (GLFW screen coordinates, same signs that vanilla turns
  into +yaw / +pitch when Y is not inverted).
- Slice index of a vector `(x, y)`: `angle = atan2(y, x)`, slice 0 centred on "right",
  `index = floorMod(round(angle / (2π/N)), N)`. A zero vector has no slice.

### 2. Applying speed

- Hook the point where the client turns accumulated mouse deltas into player rotation
  (vanilla `MouseHandler` turn logic). Before vanilla applies sensitivity, multiply the raw
  delta `(dx, dy)` by `mult[slice(dx, dy)]`. Uniform scaling keeps the direction and changes
  only the speed.
- Only while in game with no screen open (vanilla already only turns the player then).
- Record each *scaled* delta with a timestamp in a short history (default window 150 ms).

### 3. Detecting a miss

- Hook the client attack action (vanilla `Minecraft` start-attack path). A swing is a miss
  when the crosshair hit result is not an entity (air or block).
- Find a target: the closest living entity (not the player, not spectators, not invisible)
  within `targetRange` (default 6 blocks) whose hitbox edge nearest the crosshair is within `targetCone` degrees of the look
  direction (default 12°). None -> ignore the swing.
- Recent motion `m` = sum of history deltas in the window. If `|m|` is below a small threshold,
  ignore the swing (no direction to blame).

### 4. Fell short or overshot (A)

- `e` = angular offset from look direction to the point of the target's hitbox nearest the crosshair, as
  `(Δyaw, Δpitch)` in degrees, wrapped to [-180, 180]. This is in the same space as mouse motion
  (+yaw = right, +pitch = down).
- `along = e · unit(m)`: how far the target lies along the direction the player was moving.
  - `along > 0`: target still ahead -> **fell short** -> speed up slice `s = slice(m)`.
  - `along < 0`: target behind -> **overshot** -> slow down slice `s`.
- If the player has "Invert Mouse" on, flip the sign of `e.y` first, so `e` stays in physical
  mouse space (slices are about the hand's direction). *(Builder's call.)*
- After any swing is evaluated (hit or counted miss), clear the motion history, so the same
  motion is not counted twice by rapid clicking. *(Builder's call.)*
- Step: `delta = step[s] * clamp(along / refAngle, -1, 1)`, where `refAngle` (default 5°) is how
  big a miss counts as "full size".
- `mult[s] = clamp(mult[s] * (1 + delta), minMult, maxMult)`. Defaults: min 0.5, max 2.0.

### 5. Learning from hits (C)

Each slice has its own step size `step[s]` (start `baseStep`, default 0.05).
- **Hit** (attack landed on an entity) with recent motion `m`: `step[s] = max(minStep, step[s] * hitDecay)`.
  Defaults: `hitDecay` 0.9, `minStep` 0.01. The slice is working, so it changes less.
- **Miss** that counted (section 4): `step[s] = min(baseStep, step[s] / hitDecay)`. The slice
  still has something to learn, so it changes faster again.
- Hits never change `mult` directly.

### 6. Config and persistence

`config/omniaim.json` (Fabric config dir):
```json
{
  "slices": 8,
  "historyMs": 150,
  "targetRange": 6.0,
  "targetCone": 12.0,
  "refAngle": 5.0,
  "baseStep": 0.05, "minStep": 0.01, "hitDecay": 0.9,
  "minMult": 0.5, "maxMult": 2.0,
  "learning": true,
  "mult": [1.0, ...], "step": [0.05, ...]
}
```
- Missing or unreadable file -> defaults (log, never crash). Array length != `slices` -> reset
  both arrays to defaults.
- Saved when leaving a world and when the client stops. *(Builder's call: avoids writing to disk
  on every swing.)*
- `learning: false` freezes the multipliers but still applies them.

## Code layout (builder may adjust)

- `AimModel` (pure Java): slices, multipliers, steps, `sliceOf`, `scale`, `onMiss(e, m)`,
  `onHit(m)`. Covered by JUnit tests.
- `MotionHistory` (pure Java): timestamped ring buffer, `sumWithin(ms, now)`. Tested.
- `OmniAimConfig`: load/save JSON with Gson (ships with Minecraft).
- Two thin mixins: mouse turn (scale and record) and attack (hit/miss -> model).
- `OmniAimClient` entrypoint: load config, register save on disconnect and client stop.

## Left to the builder

- Exact 26.3 class and method names for the mouse turn and attack paths (check the 26.3 source).
- The motion threshold value, and whether target selection uses angle or distance as tie-breaker.

## Phase 2 (later): trajectory replay (B)

Replaces the swing-time check in section 4. Everything else stays.
- Record per tick: crosshair direction (yaw, pitch) and the direction to each candidate target,
  for the last ~500 ms.
- At a miss, pick the target as now, then project the crosshair path onto the axis toward the
  target:
  - The path crossed the target (the offset changed sign) and came back -> **overshot**, size =
    peak distance past it.
  - The path approached and stopped short with no crossing -> **fell short**, size = remaining gap.
  - Mixed or unclear -> ignore the swing.
- Measuring the offset relative to the moving target fixes A's weakness with moving targets.
- Same step, clamp and C rules. Enable with a config switch (`"detector": "swing" | "replay"`) so
  both can be compared in play.
