package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThreadedLevelLightEngine.class)
abstract class ThreadedLevelLightEngineMixin {
	/**
	 * The light is marked as incorrect while it is being calculated. There is nothing to calculate if the chunk was
	 * saved with its light, so that would only mark the chunk as changed.
	 */
	@WrapWithCondition(
		method = "lightChunk",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;setLightCorrect(Z)V")
	)
	private boolean neptunium$keepCorrectLight(ChunkAccess chunk, boolean correct, @Local(argsOnly = true) boolean lighted) {
		return !lighted;
	}
}
