package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Benchmark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.device.GLRenderDevice$ImmediateDrawCommandList", remap = false)
abstract class SodiumDrawMixin {
	@Inject(method = "multiDrawElementsBaseVertex", at = @At("HEAD"), cancellable = true, require = 0)
	private void neptuniumBenchmark$skipDraw(CallbackInfo ci) {
		if (Benchmark.SKIP_DRAWS) {
			ci.cancel();
		}
	}
}
