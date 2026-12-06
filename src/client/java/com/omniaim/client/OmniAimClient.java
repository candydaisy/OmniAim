package com.omniaim.client;

import com.omniaim.core.AimGeometry;
import com.omniaim.core.AimModel;
import com.omniaim.core.MotionHistory;
import com.omniaim.core.OmniAimConfig;
import com.omniaim.core.TrajectoryDetector;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

public final class OmniAimClient implements ClientModInitializer {
	public static OmniAimConfig CONFIG = new OmniAimConfig();
	public static AimModel MODEL = new AimModel(CONFIG);
	public static final MotionHistory HISTORY = new MotionHistory();
	public static final TrajectoryDetector DETECTOR = new TrajectoryDetector();

	public static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("omniaim.json");
	}

	public interface CandidateSink {
		/** off = crosshair to nearest hitbox point, in mouse space (+x right, +y down). */
		void accept(LivingEntity e, AABB box, double dist, double[] off);
	}

	/** Every living entity that could be the target of a swing, within targetRange. */
	public static void forEachCandidate(Minecraft mc, CandidateSink sink) {
		LocalPlayer player = mc.player;
		Vec3 eye = player.getEyePosition();
		boolean invX = mc.options.invertMouseX().get(), invY = mc.options.invertMouseY().get();
		for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(CONFIG.targetRange),
				e -> e != player && e.isAlive() && !e.isSpectator() && !e.isInvisible())) {
			AABB box = e.getBoundingBox();
			double dist = box.getCenter().distanceTo(eye);
			if (dist > CONFIG.targetRange) continue;
			double[] off = AimGeometry.offsetToBox(player.getYRot(), player.getXRot(), eye.x, eye.y, eye.z,
					box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
			// Slices follow the hand, so map the camera offset back into mouse space.
			if (invX) off[0] = -off[0];
			if (invY) off[1] = -off[1];
			sink.accept(e, box, dist, off);
		}
	}

	@Override
	public void onInitializeClient() {
		CONFIG = OmniAimConfig.load(configPath());
		MODEL = new AimModel(CONFIG);
		KeyMapping settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.omniaim.settings", InputConstants.KEY_O,
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath("omniaim", "main"))));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (settingsKey.consumeClick()) mc.gui.setScreen(new OmniAimScreen(mc.gui.screen()));
			if (!CONFIG.enabled || !"replay".equals(CONFIG.detector) || mc.player == null || mc.level == null) return;
			long now = Util.getMillis();
			forEachCandidate(mc, (e, box, dist, off) -> DETECTOR.record(now, e.getId(), off[0], off[1]));
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			DETECTOR.clear();
			CONFIG.save(configPath());
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CONFIG.save(configPath()));
	}
}
