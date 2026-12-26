package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.neptunium.chunk.FrameBudget;
import java.util.Deque;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Limits the time for making the light of new chunks available. The game only limits the number of chunks. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Unique
	private final FrameBudget neptunium$lightBudget = new FrameBudget(1_500_000L);

	@Inject(method = "pollLightUpdates", at = @At("HEAD"))
	private void neptunium$beginFrame(CallbackInfo ci) {
		this.neptunium$lightBudget.beginFrame(System.nanoTime());
	}

	/** The game stops when there is nothing left in the queue. */
	@WrapOperation(method = "pollLightUpdates", at = @At(value = "INVOKE", target = "Ljava/util/Deque;poll()Ljava/lang/Object;"))
	private Object neptunium$stopWhenBudgetIsExhausted(Deque<?> queue, Operation<Object> original) {
		return this.neptunium$lightBudget.allowsMore() ? original.call(queue) : null;
	}

	@WrapOperation(method = "pollLightUpdates", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
	private void neptunium$measure(Runnable update, Operation<Void> original) {
		long start = System.nanoTime();
		original.call(update);
		this.neptunium$lightBudget.spend(System.nanoTime() - start);
	}
}
