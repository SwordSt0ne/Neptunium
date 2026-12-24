package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import dev.neptunium.Neptunium;
import dev.neptunium.config.NeptuniumConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Not applied if Dynamic FPS is installed. */
@Mixin(FramerateLimitTracker.class)
abstract class FramerateLimitTrackerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
	private int neptunium$limitUnfocused(int limit) {
		int unfocusedFps = Neptunium.config().unfocusedFps;
		if (unfocusedFps == NeptuniumConfig.UNFOCUSED_UNLIMITED || this.minecraft.level == null || this.minecraft.isWindowActive()) {
			return limit;
		}

		return Math.min(limit, unfocusedFps);
	}
}
