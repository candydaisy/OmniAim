package com.omniaim.core;

import java.util.Arrays;

/** Settings plus learned per-slice state, stored as config/omniaim.json. */
public final class OmniAimConfig {
	public int slices = 8;
	public int historyMs = 150;
	public double targetRange = 6.0;
	public double targetCone = 12.0;
	public double refAngle = 5.0;
	public double baseStep = 0.05;
	public double minStep = 0.01;
	public double hitDecay = 0.9;
	public double minMult = 0.5;
	public double maxMult = 2.0;
	public boolean learning = true;
	public double[] mult;
	public double[] step;

	public OmniAimConfig() {
		resetArrays();
	}

	void resetArrays() {
		mult = new double[slices];
		step = new double[slices];
		Arrays.fill(mult, 1.0);
		Arrays.fill(step, baseStep);
	}
}
