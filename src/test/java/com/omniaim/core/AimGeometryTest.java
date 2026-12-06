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
	@Test void wrapDegreesRange() {
		assertEquals(-170, AimGeometry.wrapDegrees(190), 1e-9);
		assertEquals(-180, AimGeometry.wrapDegrees(180), 1e-9);
		assertEquals(10, AimGeometry.wrapDegrees(-710), 1e-9);
	}
}
