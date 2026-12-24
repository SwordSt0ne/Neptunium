package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.neptunium.Neptunium;
import dev.neptunium.render.WorldScaler;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	/** Only the world is scaled. The hand is rendered after this, in full resolution. */
	@WrapOperation(
		method = "renderLevel",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"
		)
	)
	private void neptunium$scaleWorld(LevelRenderer levelRenderer, GraphicsResourceAllocator allocator, DeltaTracker deltaTracker,
			boolean renderBlockOutline, Camera camera, Matrix4f modelView, Matrix4f projection, Matrix4f cullingProjection,
			GpuBufferSlice fog, Vector4f fogColor, boolean renderSky, Operation<Void> original) {
		WorldScaler.render(this.minecraft, () -> original.call(levelRenderer, allocator, deltaTracker, renderBlockOutline, camera,
			modelView, projection, cullingProjection, fog, fogColor, renderSky));
	}

	@ModifyArg(
		method = "renderLevel",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/FogRenderer;setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;"
		)
	)
	private int neptunium$limitView(int renderDistance) {
		return Neptunium.fogDistance(renderDistance);
	}
}
