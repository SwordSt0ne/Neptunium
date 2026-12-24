package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Benchmark;
import dev.neptunium.benchmark.Stage;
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

	@Inject(
		method = "runTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V")
	)
	private void neptuniumBenchmark$beginPackets(boolean renderLevel, CallbackInfo ci) {
		Stage.PACKETS.begin();
	}

	@Inject(
		method = "runTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V", shift = At.Shift.AFTER)
	)
	private void neptuniumBenchmark$endPackets(boolean renderLevel, CallbackInfo ci) {
		Stage.PACKETS.end();
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void neptuniumBenchmark$beginTick(CallbackInfo ci) {
		Stage.TICK.begin();
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void neptuniumBenchmark$endTick(CallbackInfo ci) {
		Stage.TICK.end();
	}
}
