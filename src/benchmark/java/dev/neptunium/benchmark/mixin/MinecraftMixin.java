package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Benchmark;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "runTick", at = @At("TAIL"))
	private void neptuniumBenchmark$onFrame(boolean renderLevel, CallbackInfo ci) {
		Benchmark.onFrame((Minecraft) (Object) this);
	}
}
