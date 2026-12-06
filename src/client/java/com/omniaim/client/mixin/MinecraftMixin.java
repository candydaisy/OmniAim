package com.omniaim.client.mixin;

import com.omniaim.client.OmniAimClient;
import com.omniaim.core.AimModel;
import com.omniaim.core.OmniAimConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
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
		if (mc.options.smoothCamera || !OmniAimClient.CONFIG.enabled) return;

		OmniAimConfig cfg = OmniAimClient.CONFIG;
		long now = Util.getMillis();
		double[] m = OmniAimClient.HISTORY.sumWithin(cfg.historyMs, now);
		if (mc.hitResult.getType() == HitResult.Type.ENTITY) {
			OmniAimClient.MODEL.onHit(m[0], m[1]);
			forget();
			return;
		}

		LivingEntity[] best = {null};
		double[][] bestOff = {null};
		double[] bestDist = {0}, bestAngle = {Double.MAX_VALUE};
		OmniAimClient.forEachCandidate(mc, (e, box, dist, off) -> {
			double angle = Math.hypot(off[0], off[1]);
			if (angle <= cfg.targetCone && angle < bestAngle[0]) {
				bestAngle[0] = angle;
				best[0] = e;
				bestOff[0] = off;
				bestDist[0] = dist;
			}
		});
		if (best[0] == null) return; // swinging at nothing: nothing to learn
		Vec3 eye = player.getEyePosition();
		// Crosshair already on the target: out of reach, not an aim miss.
		if (best[0].getBoundingBox().clip(eye, eye.add(player.getViewVector(1).scale(cfg.targetRange))).isPresent()) return;
		// A block in front of the target took the swing (mining, mob behind cover): not an aim miss.
		if (mc.hitResult.getType() == HitResult.Type.BLOCK && mc.hitResult.getLocation().distanceTo(eye) < bestDist[0]) return;

		double[] e = bestOff[0];
		if ("replay".equals(cfg.detector)) {
			int id = best[0].getId();
			OmniAimClient.DETECTOR.record(now, id, e[0], e[1]); // the exact swing-time sample, not the last tick's
			if (Math.hypot(m[0], m[1]) >= AimModel.MIN_MOTION) {
				double err = OmniAimClient.DETECTOR.judge(id, m[0], m[1], now);
				if (!Double.isNaN(err)) OmniAimClient.MODEL.applyMiss(AimModel.sliceOf(m[0], m[1], cfg.slices), err);
			}
		} else {
			OmniAimClient.MODEL.onMiss(e[0], e[1], m[0], m[1]);
		}
		forget();
	}

	/** After a judged swing, so rapid clicks don't count the same motion twice. */
	private static void forget() {
		OmniAimClient.HISTORY.clear();
		OmniAimClient.DETECTOR.clear();
	}
}
