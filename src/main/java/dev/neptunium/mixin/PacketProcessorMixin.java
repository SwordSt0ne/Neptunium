package dev.neptunium.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.neptunium.chunk.ChunkPacketPacer;
import java.util.Queue;
import net.minecraft.network.PacketProcessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The integrated server uses the same class, it must keep handling all packets at once. */
@Mixin(PacketProcessor.class)
abstract class PacketProcessorMixin {
	@Shadow
	@Final
	private Queue<?> packetsToBeHandled;

	@Inject(method = "processQueuedPackets", at = @At("HEAD"))
	private void neptunium$beginFrame(CallbackInfo ci) {
		if (RenderSystem.isOnRenderThread()) {
			ChunkPacketPacer.beginFrame();
		}
	}

	@ModifyExpressionValue(method = "processQueuedPackets", at = @At(value = "INVOKE", target = "Ljava/util/Queue;isEmpty()Z"))
	private boolean neptunium$stopWhenBudgetIsExhausted(boolean empty) {
		return empty || RenderSystem.isOnRenderThread()
			&& !ChunkPacketPacer.mayHandle(((ListenerAndPacketAccessor) this.packetsToBeHandled.peek()).neptunium$packet());
	}
}
