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
	@Unique
	private @Nullable SavedLight neptunium$savedLight;
	@Unique
	private boolean neptunium$onlyLightChanged;

	/** Required, because real changes might not be saved without it. */
	@Inject(method = "markUnsaved", at = @At("HEAD"), require = 1)
	private void neptunium$onChanged(CallbackInfo ci) {
		this.neptunium$onlyLightChanged = false;
	}

	@Override
	public void neptunium$setUnchanged(SavedLight light) {
		((LevelChunk) (Object) this).tryMarkSaved();
		this.neptunium$savedLight = light;
	}

	@Override
	public void neptunium$markLightChanged() {
		LevelChunk chunk = (LevelChunk) (Object) this;
		boolean onlyLight = this.neptunium$onlyLightChanged || !chunk.isUnsaved();
		chunk.markUnsaved();
		this.neptunium$onlyLightChanged = onlyLight;
	}

	@Override
	public boolean neptunium$needsSaving(LevelLightEngine engine) {
		if (this.neptunium$onlyLightChanged && this.neptunium$savedLight != null
				&& this.neptunium$savedLight.matches(engine, ((LevelChunk) (Object) this).getPos())) {
			return false;
		}

		// From now on, the light on the disk isn't known anymore.
		this.neptunium$savedLight = null;
		return true;
	}
}
