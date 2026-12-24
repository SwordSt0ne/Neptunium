package dev.neptunium.mixin;

import com.mojang.serialization.Codec;
import dev.neptunium.storage.CachedNbtDecoder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PalettedContainerFactory.class)
abstract class PalettedContainerFactoryMixin {
	@Unique
	private static final Codec<BlockState> NEPTUNIUM$CACHED_BLOCK_STATES = CachedNbtDecoder.wrap(BlockState.CODEC);

	@ModifyArg(
		method = "create",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/PalettedContainer;codecRW(Lcom/mojang/serialization/Codec;Lnet/minecraft/world/level/chunk/Strategy;Ljava/lang/Object;)Lcom/mojang/serialization/Codec;")
	)
	private static Codec<BlockState> neptunium$cacheBlockStates(Codec<BlockState> codec) {
		return codec == BlockState.CODEC ? NEPTUNIUM$CACHED_BLOCK_STATES : codec;
	}

	/** Biomes are different in every world, so this cache can't be shared. */
	@ModifyArg(
		method = "create",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/PalettedContainer;codecRO(Lcom/mojang/serialization/Codec;Lnet/minecraft/world/level/chunk/Strategy;Ljava/lang/Object;)Lcom/mojang/serialization/Codec;")
	)
	private static Codec<Holder<Biome>> neptunium$cacheBiomes(Codec<Holder<Biome>> codec) {
		return CachedNbtDecoder.wrap(codec);
	}
}
