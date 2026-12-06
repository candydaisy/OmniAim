package com.omniaim.core;

/**
 * Per-direction mouse speed. Mouse space: +x right, +y down.
 * Misses move a slice's multiplier (fell short: up, overshot: down); hits make that slice change less.
 */
public final class AimModel {
	/** Below this much recent mouse motion (mouse units) a swing has no direction to blame. */
	public static final double MIN_MOTION = 2.0;

	private final OmniAimConfig cfg;

	public AimModel(OmniAimConfig cfg) {
		this.cfg = cfg;
	}

	/** Slice of a direction, slice 0 centred on "right"; -1 for a zero vector. */
	public static int sliceOf(double x, double y, int n) {
		if (x == 0 && y == 0) return -1;
		return Math.floorMod((int) Math.round(Math.atan2(y, x) / (2 * Math.PI / n)), n);
	}

	public double multiplierFor(double dx, double dy) {
		int s = sliceOf(dx, dy, cfg.slices);
		return s < 0 || !cfg.enabled ? 1.0 : cfg.mult[s];
	}

	/**
	 * Picks the slice from the current delta plus recent motion (rx, ry), so slow diagonals that arrive
	 * as single axis-aligned counts at high FPS use the same slice that learning updates.
	 */
	public double multiplierFor(double dx, double dy, double rx, double ry) {
		return multiplierFor(dx + rx, dy + ry);
	}

	/**
	 * A miss: (ex, ey) is the offset from crosshair to target, (mx, my) the recent motion.
	 * Returns true if it counted.
	 */
	public boolean onMiss(double ex, double ey, double mx, double my) {
		double len = Math.hypot(mx, my);
		if (!learns() || len < MIN_MOTION) return false;
		return applyMiss(sliceOf(mx, my, cfg.slices), (ex * mx + ey * my) / len);
	}

	/** along > 0: fell short (speed up). along < 0: overshot (slow down). */
	public boolean applyMiss(int s, double along) {
		if (!learns() || s < 0) return false;
		double delta = cfg.step[s] * clamp(along / cfg.refAngle, -1, 1);
		cfg.mult[s] = clamp(cfg.mult[s] * (1 + delta), cfg.minMult, cfg.maxMult);
		cfg.step[s] = Math.min(cfg.baseStep, cfg.step[s] / cfg.hitDecay);
		return true;
	}

	public void onHit(double mx, double my) {
		if (!learns() || Math.hypot(mx, my) < MIN_MOTION) return;
		int s = sliceOf(mx, my, cfg.slices);
		cfg.step[s] = Math.max(cfg.minStep, cfg.step[s] * cfg.hitDecay);
	}

	private boolean learns() {
		return cfg.enabled && cfg.learning;
	}

	static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
