package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.Neptunium;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	/** Players and hostile mobs always keep their vanilla distance. Not seeing them would be a disadvantage. */
	@WrapOperation(
		method = "shouldRender",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;shouldRender(DDD)Z")
	)
	private boolean neptunium$limitDistance(Entity entity, double cameraX, double cameraY, double cameraZ, Operation<Boolean> original) {
		if (!original.call(entity, cameraX, cameraY, cameraZ)) {
			return false;
		}

		double factor = Neptunium.entityDistanceFactor();
		if (factor >= 1.0 || entity instanceof Player || entity instanceof Enemy) {
			return true;
		}

		// Ask the entity about a larger distance instead of changing the limit, because some have their own rules for it
		return entity.shouldRenderAtSqrDistance(entity.distanceToSqr(cameraX, cameraY, cameraZ) / (factor * factor));
	}
}
