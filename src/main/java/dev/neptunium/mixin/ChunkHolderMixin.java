package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.storage.LoadedChunk;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkHolder.class)
abstract class ChunkHolderMixin {
	@WrapOperation(
		method = "sectionLightChanged",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;markUnsaved()V")
	)
	private void neptunium$markLightChanged(ChunkAccess chunk, Operation<Void> original) {
		ChunkAccess target = chunk instanceof ImposterProtoChunk complete ? complete.getWrapped() : chunk;
		if (target instanceof LoadedChunk loaded) {
			loaded.neptunium$markLightChanged();
		} else {
			original.call(chunk);
		}
	}
}
