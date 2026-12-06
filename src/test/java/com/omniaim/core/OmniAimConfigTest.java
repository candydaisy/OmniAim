package com.omniaim.core;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OmniAimConfigTest {
	@TempDir Path dir;

	@Test void changingSlicesKeepsLearning() { // 8 -> 16: each new slice takes the old slice its centre falls in
		var c = new OmniAimConfig();
		c.mult[0] = 1.4;
		c.mult[2] = 0.7;
		c.setSlices(16);
		assertEquals(16, c.mult.length);
		assertEquals(1.4, c.mult[0], 1e-9);
		assertEquals(0.7, c.mult[4], 1e-9); // straight down: slice 2 of 8, slice 4 of 16
		c.setSlices(4);
		assertEquals(1.4, c.mult[0], 1e-9);
		assertEquals(0.7, c.mult[1], 1e-9);
	}
	@Test void badSliceCountIgnored() {
		var c = new OmniAimConfig();
		c.setSlices(6);
		assertEquals(8, c.slices);
	}
	@Test void unknownDetectorFallsBackToSwing() {
		var c = new OmniAimConfig();
		c.detector = "foo";
		c.sanitize();
		assertEquals("swing", c.detector);
	}
	@Test void replayDetectorKept() {
		var c = new OmniAimConfig();
		c.detector = "replay";
		c.sanitize();
		assertEquals("replay", c.detector);
	}
	@Test void missingFileGivesDefaults() {
		var c = OmniAimConfig.load(dir.resolve("x.json"));
		assertEquals(8, c.slices);
		assertEquals(8, c.mult.length);
	}
	@Test void corruptFileGivesDefaults() throws Exception {
		Files.writeString(dir.resolve("c.json"), "{nope");
		assertEquals(8, OmniAimConfig.load(dir.resolve("c.json")).slices);
	}
	@Test void corruptFileIsBackedUp() throws Exception {
		Files.writeString(dir.resolve("c.json"), "{\"slices\": 8.5}");
		OmniAimConfig.load(dir.resolve("c.json"));
		assertEquals("{\"slices\": 8.5}", Files.readString(dir.resolve("c.json.bak")));
	}
	@Test void wrongTypesGiveDefaults() throws Exception {
		Files.writeString(dir.resolve("c.json"), "{\"slices\": \"lots\"}");
		assertEquals(8, OmniAimConfig.load(dir.resolve("c.json")).slices);
	}
	@Test void emptyFileGivesDefaults() throws Exception {
		Files.writeString(dir.resolve("c.json"), "");
		assertEquals(8, OmniAimConfig.load(dir.resolve("c.json")).mult.length);
	}
	@Test void partialFileKeepsOtherDefaults() throws Exception {
		Files.writeString(dir.resolve("c.json"), "{\"slices\": 16}");
		var c = OmniAimConfig.load(dir.resolve("c.json"));
		assertEquals(16, c.mult.length);
		assertEquals(0.5, c.minMult);
	}
	@Test void roundTrip() {
		var c = new OmniAimConfig();
		c.mult[3] = 1.4;
		c.save(dir.resolve("c.json"));
		assertEquals(1.4, OmniAimConfig.load(dir.resolve("c.json")).mult[3], 1e-9);
	}
	@Test void saveCreatesMissingDir() {
		new OmniAimConfig().save(dir.resolve("sub/c.json"));
		assertTrue(Files.exists(dir.resolve("sub/c.json")));
	}
	@Test void badSliceCountFallsBackTo8() {
		var c = new OmniAimConfig();
		c.slices = 12;
		c.sanitize();
		assertEquals(8, c.slices);
		assertEquals(8, c.mult.length);
	}
	@Test void sliceChangeResetsArrays() {
		var c = new OmniAimConfig();
		c.mult[0] = 1.7;
		c.slices = 16;
		c.sanitize();
		assertEquals(16, c.mult.length);
		assertEquals(1.0, c.mult[0]);
	}
	@Test void nanAndReversedLimitsSanitized() {
		var c = new OmniAimConfig();
		c.minMult = 3;
		c.maxMult = 1;
		c.refAngle = Double.NaN;
		c.mult[2] = Double.NaN;
		c.sanitize();
		assertEquals(0.5, c.minMult);
		assertEquals(2.0, c.maxMult);
		assertEquals(5.0, c.refAngle);
		assertEquals(1.0, c.mult[2]);
	}
	@Test void multOutOfRangeClamped() {
		var c = new OmniAimConfig();
		c.mult[1] = 9;
		c.sanitize();
		assertEquals(2.0, c.mult[1]);
	}
	@Test void badStepAndDecaySanitized() {
		var c = new OmniAimConfig();
		c.hitDecay = 1.5;
		c.minStep = 0.2;
		c.historyMs = 0;
		c.step[0] = -1;
		c.sanitize();
		assertEquals(0.9, c.hitDecay);
		assertEquals(0.01, c.minStep);
		assertEquals(0.05, c.baseStep);
		assertEquals(150, c.historyMs);
		assertEquals(0.01, c.step[0]);
	}
}
