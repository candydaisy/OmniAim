package com.omniaim.client;

import com.omniaim.core.AimModel;
import com.omniaim.core.MotionHistory;
import com.omniaim.core.OmniAimConfig;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class OmniAimClient implements ClientModInitializer {
	public static OmniAimConfig CONFIG = new OmniAimConfig();
	public static AimModel MODEL = new AimModel(CONFIG);
	public static final MotionHistory HISTORY = new MotionHistory();

	public static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("omniaim.json");
	}

	@Override
	public void onInitializeClient() {
		CONFIG = OmniAimConfig.load(configPath());
		MODEL = new AimModel(CONFIG);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CONFIG.save(configPath()));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CONFIG.save(configPath()));
	}
}
