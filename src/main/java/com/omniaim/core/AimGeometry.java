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

	/**
	 * {dYaw, dPitch} from the look direction to the point of a hitbox nearest the crosshair, at the box's distance.
	 * At melee range a mob's centre can be 15°+ below the eye line, so near-misses must be measured to the box edge.
	 */
	public static double[] offsetToBox(double yaw, double pitch, double ex, double ey, double ez,
			double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
		double vx = -Math.sin(y) * Math.cos(p), vy = -Math.sin(p), vz = Math.cos(y) * Math.cos(p);
		double t = Math.sqrt(sq((minX + maxX) / 2 - ex) + sq((minY + maxY) / 2 - ey) + sq((minZ + maxZ) / 2 - ez));
		double qx = AimModel.clamp(ex + vx * t, minX, maxX);
		double qy = AimModel.clamp(ey + vy * t, minY, maxY);
		double qz = AimModel.clamp(ez + vz * t, minZ, maxZ);
		return offsetToTarget(yaw, pitch, qx - ex, qy - ey, qz - ez);
	}

	private static double sq(double v) {
		return v * v;
	}
}
