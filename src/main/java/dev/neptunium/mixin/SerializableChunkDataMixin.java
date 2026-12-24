package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.neptunium.storage.LoadedChunk;
import dev.neptunium.storage.SavedLight;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Restoring a chunk marks it as changed, so the game saves every chunk again right after it was loaded. Encoding and
 * compressing it takes more time and memory than loading it.
 *
 * <p>This only affects complete chunks that are the same as on the disk. If there is any doubt, they are saved. Any
 * change after loading marks the chunk as changed again, as usual.
 */
@Mixin(SerializableChunkData.class)
abstract class SerializableChunkDataMixin {
	@Shadow
	@Final
	private ChunkPos chunkPos;
	@Shadow
	@Final
	private UpgradeData upgradeData;
	@Shadow
	@Final
	private Map<Heightmap.Types, long[]> heightmaps;
	@Shadow
	@Final
	private boolean lightCorrect;
	@Shadow
	@Final
	private List<CompoundTag> entities;
	@Shadow
	@Final
	private List<SerializableChunkData.SectionData> sectionData;
	@Unique
	private boolean neptunium$upgraded;

	@ModifyReturnValue(method = "parse", at = @At("RETURN"))
	private static @Nullable SerializableChunkData neptunium$rememberUpgrade(@Nullable SerializableChunkData data, LevelHeightAccessor height,
			PalettedContainerFactory factory, CompoundTag tag) {
		if (data != null) {
			((SerializableChunkDataMixin) (Object) data).neptunium$upgraded = tag.contains("neptunium:upgraded");
		}

		return data;
	}

	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private ProtoChunk neptunium$markUnchanged(ProtoChunk chunk, ServerLevel level, PoiManager poiManager, RegionStorageInfo storage, ChunkPos pos) {
		if (chunk instanceof ImposterProtoChunk complete
				&& !this.neptunium$upgraded
				&& this.upgradeData.isEmpty()
				&& this.lightCorrect
				&& this.entities.isEmpty()
				&& this.chunkPos.equals(pos)
				&& this.heightmaps.keySet().containsAll(chunk.getPersistedStatus().heightmapsAfter())) {
			LevelLightEngine engine = level.getChunkSource().getLightEngine();
			SavedLight light = new SavedLight(engine.getMinLightSection(), engine.getLightSectionCount());
			for (SerializableChunkData.SectionData section : this.sectionData) {
				light.set(LightLayer.BLOCK, section.y(), section.blockLight());
				light.set(LightLayer.SKY, section.y(), section.skyLight());
			}

			((LoadedChunk) complete.getWrapped()).neptunium$setUnchanged(light);
		}

		return chunk;
	}
}
