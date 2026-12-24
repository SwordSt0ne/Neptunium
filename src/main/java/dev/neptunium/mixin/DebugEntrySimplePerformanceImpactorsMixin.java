package dev.neptunium.mixin;

import dev.neptunium.Neptunium;
import net.minecraft.client.gui.components.debug.DebugEntrySimplePerformanceImpactors;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugEntrySimplePerformanceImpactors.class)
abstract class DebugEntrySimplePerformanceImpactorsMixin {
	@Inject(method = "display", at = @At("TAIL"))
	private void neptunium$displayQuality(DebugScreenDisplayer displayer, @Nullable Level serverOrClientLevel, @Nullable LevelChunk clientChunk,
			@Nullable LevelChunk serverChunk, CallbackInfo ci) {
		displayer.addLine(Neptunium.debugText());
	}
}
