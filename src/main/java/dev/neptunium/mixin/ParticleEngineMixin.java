package dev.neptunium.mixin;

import dev.neptunium.Neptunium;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ParticleEngineMixin {
	@Shadow
	@Final
	private Map<ParticleRenderType, ParticleGroup<?>> particles;

	@Shadow
	@Final
	private Queue<Particle> particlesToAdd;

	/** Vanilla allows 16384 particles of every kind and throws out the oldest ones once there are more. */
	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void neptunium$limitParticles(Particle particle, CallbackInfo ci) {
		int count = this.particlesToAdd.size();
		for (ParticleGroup<?> group : this.particles.values()) {
			count += group.size();
		}

		if (count >= Neptunium.maxParticles()) {
			ci.cancel();
		}
	}
}
