package dev.neptunium.gui;

import dev.neptunium.Neptunium;
import dev.neptunium.config.NeptuniumConfig;
import dev.neptunium.config.Preset;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class NeptuniumOptionsScreen extends OptionsSubScreen {
	public static final Component OPEN = Component.translatable("neptunium.options.open");

	private final Screen parent;

	public NeptuniumOptionsScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable("neptunium.options.title"));
		this.parent = parent;
	}

	@Override
	protected void addOptions() {
		NeptuniumConfig config = Neptunium.config();

		this.list.addHeader(Component.translatable("neptunium.options.presets"));
		this.list.addSmall(this.presetButton(Preset.QUALITY), this.presetButton(Preset.BALANCED));
		this.list.addSmall(this.presetButton(Preset.POTATO), null);

		this.list.addHeader(Component.translatable("neptunium.options.adaptive"));
		this.list.addSmall(
			toggle("adaptiveQuality", config.adaptiveQuality, value -> config.adaptiveQuality = value),
			slider("targetFps", 4, 48, 5, config.targetFps, NeptuniumOptionsScreen::fps, value -> config.targetFps = value)
		);

		this.list.addHeader(Component.translatable("neptunium.options.resolution"));
		this.list.addSmall(
			slider("maxRenderScale", 5, 20, 5, config.maxRenderScale, NeptuniumOptionsScreen::percent, value -> config.maxRenderScale = value),
			slider("minRenderScale", 5, 20, 5, config.minRenderScale, NeptuniumOptionsScreen::percent, value -> config.minRenderScale = value),
			toggle("sharpen", config.sharpen, value -> config.sharpen = value)
		);

		this.list.addHeader(Component.translatable("neptunium.options.details"));
		this.list.addSmall(
			slider("entityDistance", 5, 20, 5, config.entityDistance, NeptuniumOptionsScreen::percent, value -> config.entityDistance = value),
			slider("blockEntityDistance", 2, 8, 8, config.blockEntityDistance,
				value -> Component.translatable("neptunium.options.blocks", value), value -> config.blockEntityDistance = value),
			slider("maxParticles", 0, 64, 250, config.maxParticles, value -> Component.literal(Integer.toString(value)),
				value -> config.maxParticles = value),
			slider("ambientParticles", 0, 10, 10, config.ambientParticles, NeptuniumOptionsScreen::percent,
				value -> config.ambientParticles = value),
			slider("unfocusedFps", 0, 12, 5, config.unfocusedFps,
				value -> value == NeptuniumConfig.UNFOCUSED_UNLIMITED ? CommonComponents.OPTION_OFF : fps(value), value -> config.unfocusedFps = value)
		);
	}

	@Override
	public void removed() {
		Neptunium.configChanged();
	}

	private Button presetButton(Preset preset) {
		String key = "neptunium.options.preset." + preset.name().toLowerCase(Locale.ROOT);
		return Button.builder(Component.translatable(key), button -> {
			preset.apply(Neptunium.config());
			this.minecraft.setScreen(new NeptuniumOptionsScreen(this.parent));
		}).tooltip(Tooltip.create(Component.translatable(key + ".tooltip"))).build();
	}

	private static OptionInstance<Boolean> toggle(String name, boolean value, Consumer<Boolean> setter) {
		return OptionInstance.createBoolean(key(name), OptionInstance.cachedConstantTooltip(tooltip(name)), value, setter);
	}

	/** A slider over the multiples of {@code step} from {@code min * step} to {@code max * step}. */
	private static OptionInstance<Integer> slider(String name, int min, int max, int step, int value, IntFunction<Component> label,
			IntConsumer setter) {
		return new OptionInstance<>(
			key(name),
			OptionInstance.cachedConstantTooltip(tooltip(name)),
			(caption, steps) -> Component.translatable("options.generic_value", caption, label.apply(steps * step)),
			new OptionInstance.IntRange(min, max),
			Math.clamp(Math.round((float) value / step), min, max),
			steps -> setter.accept(steps * step)
		);
	}

	private static String key(String name) {
		return "neptunium.options." + name;
	}

	private static Component tooltip(String name) {
		return Component.translatable(key(name) + ".tooltip");
	}

	private static Component percent(int value) {
		return Component.translatable("neptunium.options.percent", value);
	}

	private static Component fps(int value) {
		return Component.translatable("options.framerate", value);
	}
}
