package dev.neptunium;

import dev.neptunium.config.NeptuniumConfig;
import dev.neptunium.quality.QualityGovernor;
import dev.neptunium.render.GpuTimer;
import dev.neptunium.render.WorldScaler;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** Holds the options and turns them, together with the current load, into the limits that the mixins apply. */
public final class Neptunium {
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("neptunium.json");
	private static final NeptuniumConfig CONFIG = NeptuniumConfig.load(CONFIG_PATH);

	/** Sodium skips chunks that are hidden by fog. Vanilla doesn't, so moving the fog closer wouldn't gain anything. */
	private static final boolean CULLS_FOGGED_TERRAIN = FabricLoader.getInstance().isModLoaded("sodium");
	private static final int UNLIMITED_FPS = 260;
	private static final int MIN_VIEW_CHUNKS = 4;
	/** Adaptive quality doesn't lower the entity distance below this factor. The option itself can go lower. */
	private static final double MIN_ENTITY_DISTANCE = 0.5;

	private static final QualityGovernor GOVERNOR = new QualityGovernor();
	private static final GpuTimer GPU_TIMER = new GpuTimer();
	private static long frameStart;
	private static long lastFrameEnd;

	private Neptunium() {
	}

	public static NeptuniumConfig config() {
		return CONFIG;
	}

	/** Saves the options and applies them from the next frame on. */
	public static void configChanged() {
		CONFIG.validate();
		CONFIG.save(CONFIG_PATH);
		GOVERNOR.reset();
	}

	public static void beginFrame() {
		if (CONFIG.adaptiveQuality) {
			GPU_TIMER.beginFrame();
		}

		frameStart = System.nanoTime();
	}

	/** Has to be called before the frame is presented, because presenting waits for the display and the frame limit. */
	public static void endFrame(Minecraft minecraft) {
		long now = System.nanoTime();
		long interval = now - lastFrameEnd;
		lastFrameEnd = now;

		GPU_TIMER.endFrame();
		if (!CONFIG.adaptiveQuality) {
			return;
		}

		boolean measurable = minecraft.level != null && !minecraft.isPaused() && minecraft.getOverlay() == null;
		GPU_TIMER.poll(time -> {
			if (measurable) {
				GOVERNOR.recordGpuTime(time);
			}
		});

		if (measurable) {
			int minScale = WorldScaler.isAvailable() ? CONFIG.minRenderScale : 100;
			int maxScale = WorldScaler.isAvailable() ? CONFIG.maxRenderScale : 100;
			GOVERNOR.configure(minScale, maxScale, reachableFps(minecraft), CULLS_FOGGED_TERRAIN);
			GOVERNOR.recordFrame(interval, now - frameStart);
		}
	}

	/** There's no point in giving up quality for frames that the frame rate limit doesn't allow anyway. */
	private static int reachableFps(Minecraft minecraft) {
		int target = CONFIG.targetFps;
		int limit = minecraft.options.framerateLimit().get();
		if (limit < UNLIMITED_FPS) {
			target = Math.min(target, limit);
		}

		if (minecraft.options.enableVsync().get()) {
			int refreshRate = minecraft.getWindow().getRefreshRate();
			if (refreshRate > 0) {
				target = Math.min(target, refreshRate);
			}
		}

		return target;
	}

	/** Resolution of the world, in percent of the window. */
	public static int renderScale() {
		return CONFIG.adaptiveQuality ? GOVERNOR.scale() : CONFIG.maxRenderScale;
	}

	/** Shortens the distance at which terrain is covered by fog. */
	public static int fogDistance(int chunks) {
		if (!CONFIG.adaptiveQuality || GOVERNOR.view() == QualityGovernor.MAX_LEVEL) {
			return chunks;
		}

		return Math.min(chunks, Math.max(MIN_VIEW_CHUNKS, Math.round(chunks * levelFactor(GOVERNOR.view(), 0.5F))));
	}

	public static double entityDistanceFactor() {
		double configured = CONFIG.entityDistance / 100.0;
		return Math.max(Math.min(MIN_ENTITY_DISTANCE, configured), configured * detailFactor(0.5F));
	}

	public static double blockEntityDistance() {
		return CONFIG.blockEntityDistance * detailFactor(0.5F);
	}

	public static int maxParticles() {
		return (int) (CONFIG.maxParticles * detailFactor(0.25F));
	}

	/** Scales the number of blocks that get to spawn ambient particles. */
	public static int ambientTicks(int ticks) {
		return Math.round(ticks * CONFIG.ambientParticles / 100.0F * detailFactor(0.25F));
	}

	public static String debugText() {
		String text = "Neptunium: " + (WorldScaler.isAvailable() ? renderScale() + "% resolution" : "resolution not scaled");
		if (CONFIG.adaptiveQuality) {
			text += ", view " + GOVERNOR.view() + "/" + QualityGovernor.MAX_LEVEL
				+ ", detail " + GOVERNOR.detail() + "/" + QualityGovernor.MAX_LEVEL;
		}

		return text;
	}

	private static float detailFactor(float lowest) {
		return CONFIG.adaptiveQuality ? levelFactor(GOVERNOR.detail(), lowest) : 1.0F;
	}

	private static float levelFactor(int level, float lowest) {
		return lowest + (1.0F - lowest) * level / QualityGovernor.MAX_LEVEL;
	}
}
