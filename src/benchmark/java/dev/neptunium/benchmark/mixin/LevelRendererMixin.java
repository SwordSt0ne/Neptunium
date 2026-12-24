package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Benchmark;
import dev.neptunium.benchmark.Stage;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
	@Inject(method = "cullTerrain", at = @At("HEAD"))
	private void neptuniumBenchmark$beginCull(CallbackInfo ci) {
		Stage.TERRAIN.begin();
	}

	@Inject(method = "cullTerrain", at = @At("RETURN"))
	private void neptuniumBenchmark$endCull(CallbackInfo ci) {
		Stage.TERRAIN.end();
	}

	@Inject(method = "compileSections", at = @At("HEAD"))
	private void neptuniumBenchmark$beginCompile(CallbackInfo ci) {
		Stage.TERRAIN.begin();
	}

	@Inject(method = "compileSections", at = @At("RETURN"))
	private void neptuniumBenchmark$endCompile(CallbackInfo ci) {
		Stage.TERRAIN.end();
	}

	@Inject(method = "onChunkReadyToRender", at = @At("HEAD"))
	private void neptuniumBenchmark$count(CallbackInfo ci) {
		Benchmark.onChunkReady();
	}
}
