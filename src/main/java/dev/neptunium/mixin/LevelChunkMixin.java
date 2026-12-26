package dev.neptunium.mixin;

import dev.neptunium.storage.LoadedChunk;
import dev.neptunium.storage.SavedLight;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
abstract class LevelChunkMixin implements LoadedChunk {
	/** In ticks. Decides how strong monsters in this chunk are, and the game doesn't report when it changes. */
	@Unique
	private static final long NEPTUNIUM$MAX_UNSAVED_INHABITED_TIME = 1200L;

	/** Only known for as long as nothing but the light might have changed since the chunk was loaded. */
	@Unique
	private volatile @Nullable SavedLight neptunium$savedLight;
	@Unique
	private long neptunium$savedInhabitedTime;
	/** The thread that is reporting a change of the light. Other threads might report real changes at the same time. */
	@Unique
	private volatile @Nullable Thread neptunium$lightReporter;

	/** Required, because real changes might not be saved without it. */
	@Inject(method = "markUnsaved", at = @At("HEAD"), require = 1)
	private void neptunium$onChanged(CallbackInfo ci) {
		if (this.neptunium$lightReporter != Thread.currentThread()) {
			this.neptunium$savedLight = null;
		}
	}

	/**
	 * The game doesn't report all changes. For example, a furnace only does when an item is finished. Its progress is
	 * saved because something else has changed in the meantime, which is often only the light.
	 */
	@Inject(method = "unpackTicks", at = @At("HEAD"), require = 1)
	private void neptunium$onStartTicking(CallbackInfo ci) {
		if (!((LevelChunk) (Object) this).getBlockEntities().isEmpty()) {
			this.neptunium$savedLight = null;
		}
	}

	@Override
	public void neptunium$setUnchanged(SavedLight light) {
		LevelChunk chunk = (LevelChunk) (Object) this;
		chunk.tryMarkSaved();
		this.neptunium$savedInhabitedTime = chunk.getInhabitedTime();
		this.neptunium$savedLight = light;
	}

	@Override
	public void neptunium$markLightChanged() {
		this.neptunium$lightReporter = Thread.currentThread();
		try {
			((LevelChunk) (Object) this).markUnsaved();
		} finally {
			this.neptunium$lightReporter = null;
		}
	}

	@Override
	public boolean neptunium$needsSaving(LevelLightEngine engine) {
		LevelChunk chunk = (LevelChunk) (Object) this;
		SavedLight light = this.neptunium$savedLight;
		if (light != null
				&& chunk.getInhabitedTime() - this.neptunium$savedInhabitedTime < NEPTUNIUM$MAX_UNSAVED_INHABITED_TIME
				&& light.matches(engine, chunk.getPos())) {
			return false;
		}

		// From now on, the light on the disk isn't known anymore.
		this.neptunium$savedLight = null;
		return true;
	}
}
