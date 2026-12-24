package dev.neptunium.storage;

import net.minecraft.world.level.lighting.LevelLightEngine;

/**
 * Knows whether a chunk has changed since it was read from the disk. Implemented by
 * {@link net.minecraft.world.level.chunk.LevelChunk}.
 */
public interface LoadedChunk {
	/** Has to be called after reading the chunk, if it is the same as on the disk. */
	void neptunium$setUnchanged(SavedLight light);

	/** Marks the chunk as changed because of its light. The light engine also reports that if the light stays the same. */
	void neptunium$markLightChanged();

	/** Has to be called before saving the chunk. */
	boolean neptunium$needsSaving(LevelLightEngine engine);
}
