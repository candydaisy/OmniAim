package com.omniaim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MotionHistoryTest {
	final MotionHistory h = new MotionHistory();

	@Test void sumsInsideWindow() {
		h.add(3, 1, 1000);
		h.add(2, -1, 1100);
		assertArrayEquals(new double[]{5, 0}, h.sumWithin(150, 1120), 1e-9);
	}
	@Test void dropsOldEntries() {
		h.add(9, 9, 800);
		h.add(1, 0, 1100);
		assertArrayEquals(new double[]{1, 0}, h.sumWithin(150, 1120), 1e-9);
	}
	@Test void clearEmpties() {
		h.add(5, 5, 1000);
		h.clear();
		assertArrayEquals(new double[]{0, 0}, h.sumWithin(150, 1000), 1e-9);
	}
	@Test void ringOverwrites() {
		for (int i = 0; i < 300; i++) h.add(1, 0, 1000);
		assertArrayEquals(new double[]{256, 0}, h.sumWithin(150, 1000), 1e-9);
	}
}
