package dev.neptunium.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Nullable
	private RenderTarget entityOutlineTarget;

	/** Outlines of glowing entities have their own target, which has to be as large as the one the world is rendered to. */
	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void neptunium$matchOutlineSize(CallbackInfo ci) {
		RenderTarget main = this.minecraft.getMainRenderTarget();
		RenderTarget outline = this.entityOutlineTarget;
		if (outline != null && (outline.width != main.width || outline.height != main.height)) {
			outline.resize(main.width, main.height);
		}
	}
}
