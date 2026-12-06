package com.omniaim.core;

/** Recent mouse deltas with timestamps. Render thread only. */
public final class MotionHistory {
	private static final int SIZE = 256;
	private final double[] xs = new double[SIZE];
	private final double[] ys = new double[SIZE];
	private final long[] times = new long[SIZE];
	private int head;
	private int count;

	public void add(double dx, double dy, long nowMs) {
		xs[head] = dx;
		ys[head] = dy;
		times[head] = nowMs;
		head = (head + 1) % SIZE;
		count = Math.min(count + 1, SIZE);
	}

	/** Sum of deltas newer than windowMs, as {x, y}. */
	public double[] sumWithin(long windowMs, long nowMs) {
		double x = 0, y = 0;
		for (int i = 0; i < count; i++) {
			int j = Math.floorMod(head - 1 - i, SIZE);
			if (nowMs - times[j] > windowMs) break;
			x += xs[j];
			y += ys[j];
		}
		return new double[]{x, y};
	}

	public void clear() {
		count = 0;
	}
}
