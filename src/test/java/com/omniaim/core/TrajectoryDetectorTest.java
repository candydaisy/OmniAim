package com.omniaim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TrajectoryDetectorTest {
	final TrajectoryDetector d = new TrajectoryDetector();
	final long now = 10_000;

	/** Records target 1 with offX = xs[i], offY = 0, 50 ms apart, ending at now. */
	void feed(double... xs) {
		for (int i = 0; i < xs.length; i++) d.record(now - 50L * (xs.length - 1 - i), 1, xs[i], 0);
	}

	@Test void stoppedShortReturnsGap()  { feed(8, 5, 3, 3); assertEquals(3, d.judge(1, 1, 0, now), 1e-9); }
	@Test void passedAndCameBack()       { feed(6, 1, -4, -2); assertEquals(-4, d.judge(1, 1, 0, now), 1e-9); }
	@Test void zigzagIgnored()           { feed(5, -2, 3, -1); assertTrue(Double.isNaN(d.judge(1, 1, 0, now))); }
	@Test void tooFewSamplesIgnored()    { feed(5, 2); assertTrue(Double.isNaN(d.judge(1, 1, 0, now))); }
	@Test void oldSamplesOutsideWindow() { d.record(now - 900, 1, -50, 0); feed(8, 5, 3); assertEquals(3, d.judge(1, 1, 0, now), 1e-9); }
	@Test void unknownTargetIgnored()    { feed(8, 5, 3); assertTrue(Double.isNaN(d.judge(2, 1, 0, now))); }
	// Inside the hitbox the edge offset reads 0; passing through it is still one crossing.
	@Test void passThroughBoxIsOvershoot() { feed(6, 0, -3, -2); assertEquals(-3, d.judge(1, 1, 0, now), 1e-9); }
	@Test void movingAwayIgnored()       { feed(8, 5, 3); assertTrue(Double.isNaN(d.judge(1, -1, 0, now))); } // moving left, target always right
	@Test void clearForgets()            { feed(8, 5, 3); d.clear(); assertTrue(Double.isNaN(d.judge(1, 1, 0, now))); }
	@Test void manyTargetsEvictOldest() {
		for (int id = 0; id < 17; id++) for (int i = 0; i < 3; i++) d.record(now - 50L * (2 - i), id, 5, 0);
		assertTrue(Double.isNaN(d.judge(0, 1, 0, now)));
		assertEquals(5, d.judge(16, 1, 0, now), 1e-9);
	}
}
