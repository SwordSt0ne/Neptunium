package dev.neptunium.compat;

import dev.neptunium.gui.NeptuniumOptionsScreen;
import net.caffeinemc.mods.sodium.api.config.ConfigEntryPoint;
import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Adds the options to Sodium's video settings, which replace the vanilla screen. */
public final class SodiumCompat implements ConfigEntryPoint {
	@Override
	public void registerConfigLate(ConfigBuilder builder) {
		builder.registerOwnModOptions().addPage(builder.createExternalPage()
			.setName(Component.translatable("neptunium.options.title"))
			.setScreenConsumer(parent -> Minecraft.getInstance().setScreen(new NeptuniumOptionsScreen(parent))));
	}
}
