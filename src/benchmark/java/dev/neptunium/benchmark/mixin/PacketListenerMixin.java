package dev.neptunium.benchmark.mixin;

import dev.neptunium.benchmark.Stage;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class PacketListenerMixin {
	@Inject(method = "updateLevelChunk", at = @At("HEAD"))
	private void neptuniumBenchmark$beginChunk(CallbackInfo ci) {
		Stage.CHUNK_DATA.begin();
	}

	@Inject(method = "updateLevelChunk", at = @At("RETURN"))
	private void neptuniumBenchmark$endChunk(CallbackInfo ci) {
		Stage.CHUNK_DATA.end();
	}
}
