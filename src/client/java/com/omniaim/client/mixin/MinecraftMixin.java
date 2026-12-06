package com.omniaim.client.mixin;

import com.omniaim.client.OmniAimClient;
import com.omniaim.core.AimGeometry;
import com.omniaim.core.OmniAimConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Reports each real attack swing to the aim model as a hit or a miss. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "startAttack", at = @At("HEAD"))
	private void omniaim$onAttack(CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = (Minecraft) (Object) this;
		LocalPlayer player = mc.player;
		// Same early-outs as vanilla: these swings never happen, so they are not misses.
		if (player == null || mc.level == null || mc.hitResult == null || mc.missTime > 0
				|| player.isHandsBusy() || player.isSpectator()) return;
		// Smooth camera lags the input, so targets always look "ahead": learning would only ever speed up.
		if (mc.options.smoothCamera) return;

		OmniAimConfig cfg = OmniAimClient.CONFIG;
		double[] m = OmniAimClient.HISTORY.sumWithin(cfg.historyMs, Util.getMillis());
		if (mc.hitResult.getType() == HitResult.Type.ENTITY) {
			OmniAimClient.MODEL.onHit(m[0], m[1]);
			OmniAimClient.HISTORY.clear();
			return;
		}

		double[] best = null;
		AABB bestBox = null;
		double bestDist = 0;
		double bestAngle = Double.MAX_VALUE;
		Vec3 eye = player.getEyePosition();
		for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(cfg.targetRange),
				e -> e != player && e.isAlive() && !e.isSpectator() && !e.isInvisible())) {
			AABB box = e.getBoundingBox();
			Vec3 d = box.getCenter().subtract(eye);
			if (d.length() > cfg.targetRange) continue;
			double[] off = AimGeometry.offsetToBox(player.getYRot(), player.getXRot(), eye.x, eye.y, eye.z,
					box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
			double angle = Math.hypot(off[0], off[1]);
			if (angle <= cfg.targetCone && angle < bestAngle) {
				bestAngle = angle;
				best = off;
				bestBox = box;
				bestDist = d.length();
			}
		}
		if (best == null) return; // swinging at nothing: nothing to learn
		// Crosshair already on the target: out of reach, not an aim miss.
		if (bestBox.clip(eye, eye.add(player.getViewVector(1).scale(cfg.targetRange))).isPresent()) return;
		// A block in front of the target took the swing (mining, mob behind cover): not an aim miss.
		if (mc.hitResult.getType() == HitResult.Type.BLOCK && mc.hitResult.getLocation().distanceTo(eye) < bestDist) return;

		// Slices follow the hand, so map the camera offset back into mouse space.
		if (mc.options.invertMouseX().get()) best[0] = -best[0];
		if (mc.options.invertMouseY().get()) best[1] = -best[1];
		OmniAimClient.MODEL.onMiss(best[0], best[1], m[0], m[1]);
		OmniAimClient.HISTORY.clear();
	}
}
