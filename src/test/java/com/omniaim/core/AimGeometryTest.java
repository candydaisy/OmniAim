package com.omniaim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AimGeometryTest {
	@Test void straightAheadIsZero() { // yaw 0 faces +z
		assertArrayEquals(new double[]{0, 0}, AimGeometry.offsetToTarget(0, 0, 0, 0, 5), 1e-9);
	}
	@Test void targetToTheRight() { // +yaw turns toward -x
		assertEquals(90, AimGeometry.offsetToTarget(0, 0, -5, 0, 0)[0], 1e-9);
	}
	@Test void targetBelowIsPositivePitch() {
		assertEquals(45, AimGeometry.offsetToTarget(0, 0, 0, -5, 5)[1], 1e-9);
	}
	@Test void wrapsAcrossSeam() { // player yaw 170, target at yaw -170: 20° to the right
		double t = Math.toRadians(-170);
		assertEquals(20, AimGeometry.offsetToTarget(170, 0, -Math.sin(t), 0, Math.cos(t))[0], 1e-6);
	}
	@Test void nearMissAtMeleeRangeIsSmall() {
		// Zombie box 2.5 blocks ahead; looking level, half a block to its side. The box centre is ~22° away,
		// but the nearest edge is ~10.5°, which must fall inside the 12° target cone.
		double[] off = AimGeometry.offsetToBox(0, 0, 0.8, 1.62, 0, -0.3, 0, 2.2, 0.3, 1.95, 2.8);
		assertEquals(10.48, off[0], 0.01); // t = |centre - eye| = 2.703, atan(0.5 / 2.703)
		assertEquals(0, off[1], 1e-9);
	}
	@Test void lookingThroughBoxIsZero() {
		double[] off = AimGeometry.offsetToBox(0, 0, 0, 1.62, 0, -0.3, 0, 2.2, 0.3, 1.95, 2.8);
		assertArrayEquals(new double[]{0, 0}, off, 1e-9);
	}
	@Test void wrapDegreesRange() {
		assertEquals(-170, AimGeometry.wrapDegrees(190), 1e-9);
		assertEquals(-180, AimGeometry.wrapDegrees(180), 1e-9);
		assertEquals(10, AimGeometry.wrapDegrees(-710), 1e-9);
	}
}
