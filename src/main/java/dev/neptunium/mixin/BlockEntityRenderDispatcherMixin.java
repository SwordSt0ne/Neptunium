package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.Neptunium;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityRenderDispatcherMixin {
	private static final int DEFAULT_VIEW_DISTANCE = 64;

	/** Block entities with an unusually long view distance, such as beacons, are landmarks and stay visible. */
	@WrapOperation(
		method = "tryExtractRenderState",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"
		)
	)
	private <T extends BlockEntity, S extends BlockEntityRenderState> boolean neptunium$limitDistance(BlockEntityRenderer<T, S> renderer,
			T blockEntity, Vec3 camera, Operation<Boolean> original) {
		double distance = Neptunium.blockEntityDistance();
		if (distance < DEFAULT_VIEW_DISTANCE && renderer.getViewDistance() <= DEFAULT_VIEW_DISTANCE
				&& blockEntity.getBlockPos().distToCenterSqr(camera) > distance * distance) {
			return false;
		}

		return original.call(renderer, blockEntity, camera);
	}
}
