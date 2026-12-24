package dev.neptunium.benchmark.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.benchmark.Stage;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Targets the call instead of the method, because the server uses the same class. */
@Mixin(LevelRenderer.class)
abstract class LevelLightEngineMixin {
	@WrapOperation(
		method = "renderLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/lighting/LevelLightEngine;runLightUpdates()I")
	)
	private int neptuniumBenchmark$measure(LevelLightEngine engine, Operation<Integer> original) {
		Stage.LIGHT_ENGINE.begin();
		int result = original.call(engine);
		Stage.LIGHT_ENGINE.end();
		return result;
	}
}
