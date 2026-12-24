package dev.neptunium.mixin;

import dev.neptunium.Neptunium;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	/** Vanilla picks 1334 random blocks around the player every tick and lets them spawn particles and play sounds. */
	@ModifyConstant(method = "animateTick", constant = @Constant(intValue = 667))
	private int neptunium$limitAmbientTicks(int ticks) {
		return Neptunium.ambientTicks(ticks);
	}
}
