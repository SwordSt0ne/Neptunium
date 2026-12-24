package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.neptunium.Neptunium;
import dev.neptunium.render.WorldScaler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@ModifyReturnValue(method = "getMainRenderTarget", at = @At("RETURN"))
	private RenderTarget neptunium$useScaledTarget(RenderTarget original) {
		RenderTarget override = WorldScaler.override();
		return override == null ? original : override;
	}

	@Inject(method = "runTick", at = @At("HEAD"))
	private void neptunium$beginFrame(boolean renderLevel, CallbackInfo ci) {
		Neptunium.beginFrame();
	}

	@Inject(
		method = "runTick",
		at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;updateDisplay(Lcom/mojang/blaze3d/TracyFrameCapture;)V")
	)
	private void neptunium$endFrame(boolean renderLevel, CallbackInfo ci) {
		Neptunium.endFrame((Minecraft) (Object) this);
	}
}
