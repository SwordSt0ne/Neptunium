package dev.neptunium.storage;

import java.util.Arrays;
import java.util.zip.CRC32C;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.jspecify.annotations.Nullable;

/** A fingerprint of the light that a chunk has on the disk. */
public final class SavedLight {
	private static final long EMPTY = 0L;
	private static final LightLayer[] LAYERS = LightLayer.values();

	private final int minSection;
	private final long[][] hashes;

	public SavedLight(int minSection, int sectionCount) {
		this.minSection = minSection;
		this.hashes = new long[LAYERS.length][sectionCount];
	}

	public void set(LightLayer layer, int section, @Nullable DataLayer data) {
		int index = section - this.minSection;
		if (index >= 0 && index < this.hashes[layer.ordinal()].length) {
			this.hashes[layer.ordinal()][index] = hash(data);
		}
	}

	public boolean matches(LightLayer layer, int section, @Nullable DataLayer data) {
		return this.hashes[layer.ordinal()][section - this.minSection] == hash(data);
	}

	/** Whether the chunk still has the same light. */
	public boolean matches(LevelLightEngine engine, ChunkPos chunk) {
		for (LightLayer layer : LAYERS) {
			var listener = engine.getLayerListener(layer);
			for (int i = 0; i < this.hashes[layer.ordinal()].length; i++) {
				int section = this.minSection + i;
				if (!this.matches(layer, section, listener.getDataLayerData(SectionPos.of(chunk, section)))) {
					return false;
				}
			}
		}

		return true;
	}

	private static long hash(@Nullable DataLayer data) {
		// Empty layers aren't saved.
		if (data == null || data.isEmpty()) {
			return EMPTY;
		}

		// Layers from the disk always have an array. Asking the others for it would create one.
		if (data.isDefinitelyHomogenous()) {
			return ~EMPTY;
		}

		byte[] bytes = data.getData();
		CRC32C crc = new CRC32C();
		crc.update(bytes);
		return crc.getValue() << 32 | Arrays.hashCode(bytes) & 0xFFFFFFFFL | 1L;
	}
}
