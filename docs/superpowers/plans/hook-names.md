# Verified Minecraft 26.3 names (from genSources, 2026-12-06)

- `net.minecraft.client.MouseHandler`
  - `private void turnPlayer(final double mousea)`: called from `handleAccumulatedMovement()` only when the mouse is grabbed and `player != null`.
  - `private double accumulatedDX`, `private double accumulatedDY`: raw deltas, reset after each `handleAccumulatedMovement()`.
  - `turnPlayer` applies `invertMouseX()` **and** `invertMouseY()` (26.3 has both).
- `net.minecraft.client.Minecraft`
  - `private boolean startAttack()`: returns early if `missTime > 0`, `hitResult == null`, `player.isHandsBusy()`, or spectator.
  - public fields: `@Nullable HitResult hitResult`, `int missTime`, `@Nullable LocalPlayer player`, `@Nullable ClientLevel level`, `Options options`.
- `net.minecraft.client.Options`: `OptionInstance<Boolean> invertMouseX()`, `invertMouseY()` (read with `.get()`).
- `net.minecraft.util.Util.getMillis()`
- `Entity`: `getYRot()`, `getXRot()`, `getEyePosition()`, `getBoundingBox()`, `isSpectator()`, `isInvisible()`.
