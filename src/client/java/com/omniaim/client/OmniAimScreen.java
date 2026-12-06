package com.omniaim.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** In-game settings: on/off, slice count, detector, learning. Saved when closed. */
public final class OmniAimScreen extends Screen {
	private final @Nullable Screen parent;

	public OmniAimScreen(@Nullable Screen parent) {
		super(Component.translatable("omniaim.settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		var cfg = OmniAimClient.CONFIG;
		int x = width / 2 - 100, y = height / 4, w = 200, h = 20, gap = 24;
		addRenderableWidget(CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, cfg.enabled)
				.create(x, y, w, h, Component.translatable("omniaim.enabled"), (b, v) -> cfg.enabled = v));
		addRenderableWidget(CycleButton.<Integer>builder(v -> Component.literal(String.valueOf(v)), cfg.slices)
				.withValues(4, 8, 16, 32, 64)
				.create(x, y + gap, w, h, Component.translatable("omniaim.slices"), (b, v) -> cfg.setSlices(v)));
		addRenderableWidget(CycleButton.<String>builder(v -> Component.translatable("omniaim.detector." + v), cfg.detector)
				.withValues("swing", "replay")
				.create(x, y + 2 * gap, w, h, Component.translatable("omniaim.detector"), (b, v) -> cfg.detector = v));
		addRenderableWidget(CycleButton.booleanBuilder(CommonComponents.OPTION_ON, CommonComponents.OPTION_OFF, cfg.learning)
				.create(x, y + 3 * gap, w, h, Component.translatable("omniaim.learning"), (b, v) -> cfg.learning = v));
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(x, y + 5 * gap, w, h).build());
	}

	@Override
	public void onClose() {
		OmniAimClient.DETECTOR.clear(); // old paths may belong to the other detector or slice layout
		OmniAimClient.HISTORY.clear();
		OmniAimClient.CONFIG.save(OmniAimClient.configPath());
		minecraft.gui.setScreen(parent);
	}
}
