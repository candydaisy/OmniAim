package com.omniaim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AimModelTest {
	OmniAimConfig cfg;

	@BeforeEach void setUp() { cfg = new OmniAimConfig(); }

	AimModel model() { return new AimModel(cfg); }

	@Test void sliceZeroIsRight()       { assertEquals(0, AimModel.sliceOf(1, 0, 8)); }
	@Test void sliceDownIsQuarter()     { assertEquals(2, AimModel.sliceOf(0, 1, 8)); } // +y = down
	@Test void sliceLeftWrapsToHalf()   { assertEquals(4, AimModel.sliceOf(-1, 0, 8)); }
	@Test void sliceUpIsThreeQuarters() { assertEquals(6, AimModel.sliceOf(0, -1, 8)); }
	@Test void zeroVectorHasNoSlice()   { assertEquals(-1, AimModel.sliceOf(0, 0, 8)); }
	@Test void boundaryIsDeterministic() { // exactly 22.5° with N=8 rounds to slice 1 every time
		double a = Math.toRadians(22.5);
		assertEquals(1, AimModel.sliceOf(Math.cos(a), Math.sin(a), 8));
	}
	@Test void sixteenSlices()          { assertEquals(4, AimModel.sliceOf(0, 1, 16)); }

	@Test void fellShortSpeedsUp() { // moving right, target still to the right by refAngle
		var m = model();
		assertTrue(m.onMiss(5, 0, 10, 0));
		assertEquals(1.05, cfg.mult[0], 1e-9);
	}
	@Test void overshotSlowsDown() { // moving right, target behind (left) by refAngle
		model().onMiss(-5, 0, 10, 0);
		assertEquals(0.95, cfg.mult[0], 1e-9);
	}
	@Test void smallMissScalesStep()   { model().onMiss(2.5, 0, 10, 0); assertEquals(1.025, cfg.mult[0], 1e-9); }
	@Test void hugeMissIsCapped()      { model().onMiss(50, 0, 10, 0); assertEquals(1.05, cfg.mult[0], 1e-9); }
	@Test void onlyMovedSliceChanges() { model().onMiss(5, 0, 10, 0); assertEquals(1.0, cfg.mult[2], 1e-9); }
	@Test void tinyMotionIgnored() {
		assertFalse(model().onMiss(5, 0, 1, 0));
		assertEquals(1.0, cfg.mult[0]);
	}
	@Test void multClampsAtMax() {
		var m = model();
		for (int i = 0; i < 200; i++) m.onMiss(5, 0, 10, 0);
		assertEquals(2.0, cfg.mult[0], 1e-9);
	}
	@Test void multClampsAtMin() {
		var m = model();
		for (int i = 0; i < 200; i++) m.onMiss(-5, 0, 10, 0);
		assertEquals(0.5, cfg.mult[0], 1e-9);
	}
	@Test void learningOffFreezes() {
		cfg.learning = false;
		var m = model();
		m.onMiss(5, 0, 10, 0);
		m.onHit(10, 0);
		assertEquals(1.0, cfg.mult[0]);
		assertEquals(0.05, cfg.step[0]);
	}
	@Test void scaleUsesSliceMult() { cfg.mult[0] = 1.5; assertEquals(1.5, model().multiplierFor(3, 0), 1e-9); }
	@Test void scaleUsesRecentDirection() { // slow diagonal arriving as a lone (1,0) count still uses the diagonal slice
		cfg.mult[1] = 1.5;
		assertEquals(1.5, model().multiplierFor(1, 0, 5, 5), 1e-9);
	}
	@Test void scaleOfZeroIsOne()   { assertEquals(1.0, model().multiplierFor(0, 0)); }

	@Test void hitShrinksStep()  { model().onHit(10, 0); assertEquals(0.045, cfg.step[0], 1e-9); }
	@Test void hitStepFloor() {
		var m = model();
		for (int i = 0; i < 100; i++) m.onHit(10, 0);
		assertEquals(0.01, cfg.step[0], 1e-9);
	}
	@Test void missGrowsStepBackToBase() {
		var m = model();
		m.onHit(10, 0);
		m.onMiss(5, 0, 10, 0);
		assertEquals(0.05, cfg.step[0], 1e-9);
	}
	@Test void hitNeverChangesMult() { model().onHit(10, 0); assertEquals(1.0, cfg.mult[0]); }
	@Test void hitWithoutMotionIgnored() { model().onHit(0.5, 0); assertEquals(0.05, cfg.step[0]); }

	@Test void disabledIsPlainMouse() {
		cfg.mult[0] = 1.5;
		cfg.enabled = false;
		var m = model();
		assertEquals(1.0, m.multiplierFor(3, 0), 1e-9);
		assertFalse(m.onMiss(5, 0, 10, 0));
		m.onHit(10, 0);
		assertEquals(1.5, cfg.mult[0]);
		assertEquals(0.05, cfg.step[0]);
	}
}
