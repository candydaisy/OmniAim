package com.omniaim.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Approach B: replays the last 500 ms of crosshair-to-target offsets to tell "stopped short" from
 * "passed the target and came back". Offsets are relative to the target, so its own movement is included.
 */
public final class TrajectoryDetector {
	static final long WINDOW_MS = 500;
	static final int SAMPLES = 64;
	static final int MAX_TARGETS = 16;

	private static final class Track {
		final long[] t = new long[SAMPLES];
		final double[] x = new double[SAMPLES], y = new double[SAMPLES];
		int head, size;
	}

	// Access order, so the target seen least recently is the one evicted.
	private final Map<Integer, Track> tracks = new LinkedHashMap<>(32, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<Integer, Track> e) {
			return size() > MAX_TARGETS;
		}
	};

	public void record(long nowMs, int targetId, double offX, double offY) {
		Track k = tracks.computeIfAbsent(targetId, id -> new Track());
		k.t[k.head] = nowMs;
		k.x[k.head] = offX;
		k.y[k.head] = offY;
		k.head = (k.head + 1) % SAMPLES;
		if (k.size < SAMPLES) k.size++;
	}

	/** Signed along-error for {@link AimModel#applyMiss}: > 0 fell short, < 0 overshot, NaN = unclear, ignore. */
	public double judge(int targetId, double mx, double my, long nowMs) {
		Track k = tracks.get(targetId);
		double len = Math.hypot(mx, my);
		if (k == null || len == 0) return Double.NaN;
		double ux = mx / len, uy = my / len;
		int n = 0, changes = 0, firstSign = 0, lastSign = 0;
		boolean allAhead = true;
		double last = 0, min = Double.MAX_VALUE;
		for (int i = 0; i < k.size; i++) { // oldest first
			int j = Math.floorMod(k.head - k.size + i, SAMPLES);
			if (nowMs - k.t[j] > WINDOW_MS) continue;
			double a = k.x[j] * ux + k.y[j] * uy;
			n++;
			last = a;
			min = Math.min(min, a);
			if (a <= 0) allAhead = false;
			int s = (int) Math.signum(a); // 0 = crosshair inside the hitbox: not a side of it
			if (s != 0) {
				if (firstSign == 0) firstSign = s;
				else if (s != lastSign) changes++;
				lastSign = s;
			}
		}
		if (n < 3) return Double.NaN;
		if (changes == 0 && allAhead) return last;
		if (changes == 1 && firstSign > 0) return min; // ahead, then behind
		return Double.NaN;
	}

	public void clear() {
		tracks.clear();
	}
}
