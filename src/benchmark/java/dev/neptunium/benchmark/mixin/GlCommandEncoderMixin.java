package dev.neptunium.benchmark.mixin;

import com.mojang.blaze3d.opengl.GlCommandEncoder;
import dev.neptunium.benchmark.Benchmark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlCommandEncoder.class)
abstract class GlCommandEncoderMixin {
	@Inject(method = {"executeDraw", "executeDrawMultiple"}, at = @At("HEAD"), cancellable = true)
	private void neptuniumBenchmark$skipDraw(CallbackInfo ci) {
		if (Benchmark.SKIP_DRAWS) {
			ci.cancel();
		}
	}
}
