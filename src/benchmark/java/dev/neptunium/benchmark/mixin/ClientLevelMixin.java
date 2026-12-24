package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Stage;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Inject(method = "pollLightUpdates", at = @At("HEAD"))
	private void neptuniumBenchmark$beginLight(CallbackInfo ci) {
		Stage.LIGHT_QUEUE.begin();
	}

	@Inject(method = "pollLightUpdates", at = @At("RETURN"))
	private void neptuniumBenchmark$endLight(CallbackInfo ci) {
		Stage.LIGHT_QUEUE.end();
	}
}
