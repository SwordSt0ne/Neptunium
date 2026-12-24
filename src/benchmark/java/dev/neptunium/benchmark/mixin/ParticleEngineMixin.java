package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Benchmark;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
	@Inject(method = "extract", at = @At("HEAD"))
	private void neptuniumBenchmark$begin(CallbackInfo ci) {
		Benchmark.beginParticles();
	}

	@Inject(method = "extract", at = @At("TAIL"))
	private void neptuniumBenchmark$end(CallbackInfo ci) {
		Benchmark.endParticles();
	}
}
