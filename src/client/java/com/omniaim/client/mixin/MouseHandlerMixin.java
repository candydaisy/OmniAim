package com.omniaim.client.mixin;

import com.omniaim.client.OmniAimClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scales the raw mouse delta by its direction's multiplier before vanilla turns the player. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow private double accumulatedDX;
	@Shadow private double accumulatedDY;

	@Inject(method = "turnPlayer", at = @At("HEAD"))
	private void omniaim$scale(double mousea, CallbackInfo ci) {
		double dx = accumulatedDX, dy = accumulatedDY;
		if (dx == 0 && dy == 0) return;
		long now = Util.getMillis();
		// Slice from ~30 ms of recent motion too, so it matches the direction learning blames.
		double[] recent = OmniAimClient.HISTORY.sumWithin(30, now);
		double m = OmniAimClient.MODEL.multiplierFor(dx, dy, recent[0], recent[1]);
		accumulatedDX = dx * m;
		accumulatedDY = dy * m;
		OmniAimClient.HISTORY.add(dx * m, dy * m, now);
	}
}
