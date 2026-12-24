package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.light.PagedSectionMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.lighting.BlockLightSectionStorage;
import net.minecraft.world.level.lighting.SkyLightSectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({BlockLightSectionStorage.class, SkyLightSectionStorage.class})
abstract class LightSectionStorageMixin {
	@WrapOperation(method = "<init>", at = @At(value = "NEW", target = "()Lit/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap;"))
	private static Long2ObjectOpenHashMap<?> neptunium$usePagedMap(Operation<Long2ObjectOpenHashMap<?>> original) {
		return new PagedSectionMap<>();
	}
}
