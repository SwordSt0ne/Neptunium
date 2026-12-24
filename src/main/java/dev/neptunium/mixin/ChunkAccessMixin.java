package dev.neptunium.mixin;

import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkAccess.class)
abstract class ChunkAccessMixin {
	@Shadow
	private volatile boolean isLightCorrect;

	/** Doesn't mark the chunk as changed if nothing changes. */
	@Inject(method = "setLightCorrect", at = @At("HEAD"), cancellable = true)
	private void neptunium$skipIfUnchanged(boolean correct, CallbackInfo ci) {
		if (this.isLightCorrect == correct) {
			ci.cancel();
		}
	}
}
