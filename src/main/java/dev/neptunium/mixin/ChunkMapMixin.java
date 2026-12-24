package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.storage.LoadedChunk;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** See {@link SerializableChunkDataMixin}. */
@Mixin(ChunkMap.class)
abstract class ChunkMapMixin {
	@Shadow
	@Final
	ServerLevel level;

	@WrapMethod(method = "upgradeChunkTag(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;")
	private CompoundTag neptunium$markUpgraded(CompoundTag tag, Operation<CompoundTag> original) {
		boolean current = NbtUtils.getDataVersion(tag, -1) == SharedConstants.getCurrentVersion().dataVersion().version();
		CompoundTag result = original.call(tag);
		if (!current) {
			result.putBoolean("neptunium:upgraded", true);
		}

		return result;
	}

	@WrapOperation(
		method = "save",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;tryMarkSaved()Z")
	)
	private boolean neptunium$skipUnchanged(ChunkAccess chunk, Operation<Boolean> original) {
		return original.call(chunk)
			&& (!(chunk instanceof LoadedChunk loaded) || loaded.neptunium$needsSaving(this.level.getChunkSource().getLightEngine()));
	}
}
