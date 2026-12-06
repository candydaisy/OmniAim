package com.omniaim.core;

/** Angle maths in Minecraft's convention: yaw 0 faces +z, +yaw turns right, +pitch looks down. */
public final class AimGeometry {
	private AimGeometry() {}

	/** Wraps to [-180, 180). */
	public static double wrapDegrees(double d) {
		return d - 360 * Math.floor((d + 180) / 360);
	}

	/** {dYaw, dPitch} in degrees from the look direction to (dx, dy, dz) = target centre minus eye position. */
	public static double[] offsetToTarget(double yaw, double pitch, double dx, double dy, double dz) {
		double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
		double targetPitch = -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		return new double[]{wrapDegrees(targetYaw - yaw), targetPitch - pitch};
	}
}
