package dev.neptunium.chunk;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;

/**
 * Decides how many chunks the client applies in one frame. The server sends them in batches of up to 64, and the game
 * would apply all of them before it renders the next frame.
 *
 * <p>When the budget is used up, the packets after the next chunk have to wait as well. Many of them depend on the
 * chunks before them, so the order must never change.
 */
public final class ChunkPacketPacer {
	private static final FrameBudget BUDGET = new FrameBudget(2_000_000L);
	private static long chunkStart;
	private static boolean handlingChunk;

	private ChunkPacketPacer() {
	}

	public static void beginFrame() {
		BUDGET.beginFrame(System.nanoTime());
		handlingChunk = false;
	}

	/** Has to be called before every packet. Returns whether it may be handled in this frame. */
	public static boolean mayHandle(Packet<?> packet) {
		if (handlingChunk) {
			BUDGET.spend(System.nanoTime() - chunkStart);
			handlingChunk = false;
		}

		if (!(packet instanceof ClientboundLevelChunkWithLightPacket || packet instanceof ClientboundForgetLevelChunkPacket)) {
			return true;
		}

		// Nobody sees stutters behind the loading screen, but everybody wants it to be gone soon.
		if (!(Minecraft.getInstance().screen instanceof LevelLoadingScreen) && !BUDGET.allowsMore()) {
			return false;
		}

		handlingChunk = true;
		chunkStart = System.nanoTime();
		return true;
	}
}
