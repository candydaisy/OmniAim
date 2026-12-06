package com.omniaim.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/** Settings plus learned per-slice state, stored as config/omniaim.json. */
public final class OmniAimConfig {
	private static final System.Logger LOG = System.getLogger("omniaim");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final OmniAimConfig DEFAULTS = new OmniAimConfig();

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
	/** Off: plain vanilla mouse, nothing learned. Learned values are kept. */
	public boolean enabled = true;
	public boolean learning = true;
	/** "swing": judge at the moment of the swing (A). "replay": replay the last 500 ms of aim path (B). */
	public String detector = "swing";
	public double[] mult;
	public double[] step;

	public OmniAimConfig() {
		resetArrays();
	}

	/** Never throws: a missing or broken file gives defaults. */
	public static OmniAimConfig load(Path p) {
		OmniAimConfig c = null;
		if (Files.exists(p)) {
			try {
				c = GSON.fromJson(Files.readString(p), OmniAimConfig.class);
			} catch (Exception e) {
				LOG.log(System.Logger.Level.WARNING, "OmniAim: unreadable " + p + ", using defaults; old file kept as .bak", e);
				backup(p);
			}
		}
		if (c == null) c = new OmniAimConfig();
		c.sanitize();
		return c;
	}

	/** Writes a temp file then moves it into place, so a crash mid-write can't corrupt learning. */
	public void save(Path p) {
		try {
			sanitize();
			Files.createDirectories(p.toAbsolutePath().getParent());
			Path tmp = p.resolveSibling(p.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(this));
			try {
				Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			LOG.log(System.Logger.Level.WARNING, "OmniAim: could not save " + p, e);
		}
	}

	/** Keeps a broken file so a typo doesn't throw away learned values when defaults get saved over it. */
	private static void backup(Path p) {
		try {
			Files.copy(p, p.resolveSibling(p.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LOG.log(System.Logger.Level.WARNING, "OmniAim: could not back up " + p, e);
		}
	}

	public void sanitize() {
		if (slices < 4 || slices > 64 || Integer.bitCount(slices) != 1) {
			LOG.log(System.Logger.Level.WARNING, "OmniAim: slices must be a power of two from 4 to 64, got " + slices + ", using 8");
			slices = 8;
		}
		if (!"swing".equals(detector) && !"replay".equals(detector)) detector = "swing";
		if (historyMs < 10 || historyMs > 2000) historyMs = DEFAULTS.historyMs;
		targetRange = positive(targetRange, DEFAULTS.targetRange);
		targetCone = positive(targetCone, DEFAULTS.targetCone);
		refAngle = positive(refAngle, DEFAULTS.refAngle);
		baseStep = positive(baseStep, DEFAULTS.baseStep);
		minStep = positive(minStep, DEFAULTS.minStep);
		minMult = positive(minMult, DEFAULTS.minMult);
		maxMult = positive(maxMult, DEFAULTS.maxMult);
		if (!(hitDecay > 0 && hitDecay < 1)) hitDecay = DEFAULTS.hitDecay;
		if (minMult >= maxMult) {
			minMult = DEFAULTS.minMult;
			maxMult = DEFAULTS.maxMult;
		}
		if (minStep > baseStep) {
			minStep = DEFAULTS.minStep;
			baseStep = DEFAULTS.baseStep;
		}
		if (mult == null || step == null || mult.length != slices || step.length != slices) resetArrays();
		for (int i = 0; i < slices; i++) {
			mult[i] = AimModel.clamp(Double.isFinite(mult[i]) ? mult[i] : 1.0, minMult, maxMult);
			step[i] = AimModel.clamp(Double.isFinite(step[i]) ? step[i] : baseStep, minStep, baseStep);
		}
	}

	/** Changes the slice count, carrying learning over: each new slice takes the old slice its centre falls in. */
	public void setSlices(int n) {
		if (n < 4 || n > 64 || Integer.bitCount(n) != 1 || n == slices) return;
		double[] m = new double[n], st = new double[n];
		for (int i = 0; i < n; i++) {
			double a = 2 * Math.PI * i / n;
			int old = AimModel.sliceOf(Math.cos(a), Math.sin(a), slices);
			m[i] = mult[old];
			st[i] = step[old];
		}
		slices = n;
		mult = m;
		step = st;
	}

	private static double positive(double v, double fallback) {
		return Double.isFinite(v) && v > 0 ? v : fallback;
	}

	void resetArrays() {
		mult = new double[slices];
		step = new double[slices];
		Arrays.fill(mult, 1.0);
		Arrays.fill(step, baseStep);
	}
}
