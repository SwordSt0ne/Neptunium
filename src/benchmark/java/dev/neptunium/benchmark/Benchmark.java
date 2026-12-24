package dev.neptunium.benchmark;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development-only frame time benchmark. Creates a fixed-seed world, plays back a fixed set of scenes and writes
 * the results to {@code benchmark.json} in the run directory, then closes the game.
 *
 * <p>This is deliberately independent of Neptunium itself, so the same jar can measure the game without it.
 */
public final class Benchmark {
	private static final Logger LOGGER = LoggerFactory.getLogger("Neptunium Benchmark");
	private static final String[] SCENES = System.getProperty("benchmark.scenes", "terrain,entities,particles").split(",");
	private static final String WORLD = "benchmark";
	private static final long SEED = Long.getLong("benchmark.seed", 8675309L);
	private static final double SETTLE_SECONDS = Double.parseDouble(System.getProperty("benchmark.settle", "12"));
	private static final double WARMUP_SECONDS = Double.parseDouble(System.getProperty("benchmark.warmup", "5"));
	private static final double MEASURE_SECONDS = Double.parseDouble(System.getProperty("benchmark.measure", "12"));

	private enum Stage {
		TITLE, LOADING, SETTLE, WARMUP, MEASURE, DONE
	}

	private static final JsonObject RESULTS = new JsonObject();
	private static final LongArrayList FRAMES = new LongArrayList();
	private static Stage stage = Stage.TITLE;
	private static int scene;
	private static long stageStart;
	private static long lastFrame;
	private static int lastTick;
	private static long particleNanos;
	private static long particleStart;

	private Benchmark() {
	}

	/** Called once at the end of every frame. */
	public static void onFrame(Minecraft minecraft) {
		long now = System.nanoTime();
		double elapsed = (now - stageStart) / 1e9;

		switch (stage) {
			case TITLE -> {
				if (minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
					enter(Stage.LOADING);
					openWorld(minecraft);
				}
			}
			case LOADING -> {
				if (minecraft.level != null && minecraft.player != null && minecraft.screen == null) {
					setUpWorld(minecraft);
					enter(Stage.SETTLE);
				}
			}
			case SETTLE -> {
				if (elapsed > SETTLE_SECONDS && minecraft.levelRenderer.hasRenderedAllSections() || elapsed > SETTLE_SECONDS * 5) {
					startScene(minecraft);
					enter(Stage.WARMUP);
				}
			}
			case WARMUP -> {
				animate(minecraft, elapsed / WARMUP_SECONDS);
				if (elapsed > WARMUP_SECONDS) {
					FRAMES.clear();
					particleNanos = 0L;
					enter(Stage.MEASURE);
				}
			}
			case MEASURE -> {
				FRAMES.add(now - lastFrame);
				animate(minecraft, elapsed / MEASURE_SECONDS);
				if (elapsed > MEASURE_SECONDS) {
					finishScene(minecraft);
				}
			}
			case DONE -> {
				if (elapsed > 2.0) {
					minecraft.stop();
				}
			}
		}

		lastFrame = System.nanoTime();
	}

	public static void beginParticles() {
		particleStart = System.nanoTime();
	}

	public static void endParticles() {
		particleNanos += System.nanoTime() - particleStart;
	}

	private static void enter(Stage next) {
		stage = next;
		stageStart = System.nanoTime();
	}

	/** Reuses the world of an earlier run if there is one, so that world generation doesn't affect the results. */
	private static void openWorld(Minecraft minecraft) {
		if (minecraft.getLevelSource().levelExists(WORLD)) {
			minecraft.createWorldOpenFlows().openWorld(WORLD, () -> LOGGER.error("Couldn't open the benchmark world"));
			return;
		}

		LevelSettings settings = new LevelSettings("benchmark", GameType.CREATIVE, false, Difficulty.NORMAL, true,
			new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
		minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings,
			new WorldOptions(SEED, true, false), WorldPresets::createNormalWorldDimensions, new TitleScreen());
	}

	private static void setUpWorld(Minecraft minecraft) {
		command(minecraft, "gamerule advance_time false");
		command(minecraft, "gamerule advance_weather false");
		command(minecraft, "gamerule spawn_mobs false");
		command(minecraft, "gamerule random_tick_speed 0");
		command(minecraft, "time set 6000");
		command(minecraft, "weather clear");
		command(minecraft, "kill @e[type=!player]");
		command(minecraft, "execute positioned 8 0 8 positioned over motion_blocking run tp @p ~ ~ ~ 0 8");
	}

	private static void startScene(Minecraft minecraft) {
		minecraft.setScreen(null);
		startSmokeScene(minecraft, SCENES[scene]);
		if (SCENES[scene].equals("entities")) {
			String[] types = {"cow", "sheep", "villager", "pig", "chicken", "armor_stand"};
			int count = 0;
			for (int x = -9; x <= 9; x++) {
				for (int z = -9; z <= 9; z++) {
					if (Math.abs(x) + Math.abs(z) > 1) {
						String type = types[count++ % types.length];
						command(minecraft, String.format(Locale.ROOT,
							"execute positioned %d 0 %d positioned over motion_blocking run summon %s ~ ~ ~ {NoAI:1b,Silent:1b,PersistenceRequired:1b}",
							8 + x * 5, 8 + z * 5, type));
					}
				}
			}
		}
	}

	/** Scenes that don't measure anything, but show whether something looks wrong or crashes. */
	private static void startSmokeScene(Minecraft minecraft, String name) {
		switch (name) {
			case "glowing" -> command(minecraft, "effect give @e glowing infinite");
			case "fabulous" -> minecraft.options.improvedTransparency().set(true);
			case "rain" -> command(minecraft, "weather rain");
			case "night" -> {
				command(minecraft, "effect clear @e");
				command(minecraft, "weather clear");
				command(minecraft, "time set midnight");
			}
			case "resize" -> minecraft.getWindow().setWindowed(900, 500);
			case "unfocused" -> minecraft.setWindowActive(false);
			case "focused" -> minecraft.setWindowActive(true);
			case "reload" -> minecraft.reloadResourcePacks();
			case "f3" -> minecraft.debugEntries.setOverlayVisible(true);
			case "options" -> openScreen(minecraft, "dev.neptunium.gui.NeptuniumOptionsScreen");
			case "sodium" -> openSodiumScreen(minecraft);
			case "video" -> minecraft.setScreen(new VideoSettingsScreen(null, minecraft, minecraft.options));
			default -> {
			}
		}
	}

	private static void openScreen(Minecraft minecraft, String className) {
		try {
			minecraft.setScreen((Screen) Class.forName(className).getConstructor(Screen.class).newInstance((Screen) null));
		} catch (ReflectiveOperationException e) {
			LOGGER.error("Couldn't open {}", className, e);
		}
	}

	private static void openSodiumScreen(Minecraft minecraft) {
		try {
			Class<?> type = Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen");
			minecraft.setScreen((Screen) type.getMethod("createScreen", Screen.class).invoke(null, (Screen) null));
		} catch (ReflectiveOperationException e) {
			LOGGER.error("Couldn't open Sodium's options", e);
		}
	}

	private static void animate(Minecraft minecraft, double progress) {
		LocalPlayer player = minecraft.player;
		if (player == null || minecraft.level == null) {
			return;
		}

		float yaw = (float) (progress * 360.0);
		player.setYRot(yaw);
		player.yRotO = yaw;
		player.setYHeadRot(yaw);
		player.setXRot(8.0F);
		player.xRotO = 8.0F;

		if (SCENES[scene].equals("particles") && player.tickCount != lastTick) {
			lastTick = player.tickCount;
			for (int i = 0; i < 150; i++) {
				double angle = minecraft.level.random.nextDouble() * Math.PI * 2.0;
				double distance = 3.0 + minecraft.level.random.nextDouble() * 25.0;
				minecraft.level.addParticle(i % 2 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.FLAME,
					player.getX() + Math.cos(angle) * distance, player.getY() + 1.0 + minecraft.level.random.nextDouble() * 4.0,
					player.getZ() + Math.sin(angle) * distance, 0.0, 0.02, 0.0);
			}
		}
	}

	private static void finishScene(Minecraft minecraft) {
		long[] sorted = FRAMES.toLongArray();
		Arrays.sort(sorted);
		long total = Arrays.stream(sorted).sum();
		int worst = Math.max(1, sorted.length / 100);
		long worstTotal = 0;
		for (int i = sorted.length - worst; i < sorted.length; i++) {
			worstTotal += sorted[i];
		}

		JsonObject result = new JsonObject();
		result.addProperty("frames", sorted.length);
		result.addProperty("fps", round(sorted.length * 1e9 / total));
		result.addProperty("low1_fps", round(worst * 1e9 / worstTotal));
		result.addProperty("median_ms", round(sorted[sorted.length / 2] / 1e6));
		result.addProperty("p99_ms", round(sorted[(int) (sorted.length * 0.99)] / 1e6));
		result.addProperty("particle_extract_us", round(particleNanos / 1e3 / sorted.length));
		result.addProperty("particles", minecraft.particleEngine.countParticles());
		result.addProperty("entities", minecraft.levelRenderer.getEntityStatistics());
		RESULTS.add(SCENES[scene], result);
		LOGGER.info("RESULT {} {}", SCENES[scene], result);

		Screenshot.grab(minecraft.gameDirectory, "bench_" + SCENES[scene] + ".png", minecraft.getMainRenderTarget(), 1, message -> {
		});

		if (++scene < SCENES.length) {
			startScene(minecraft);
			enter(Stage.WARMUP);
		} else {
			writeResults(minecraft.gameDirectory.toPath().resolve("benchmark.json"));
			enter(Stage.DONE);
		}
	}

	private static double round(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	private static void writeResults(Path path) {
		try {
			Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(RESULTS));
		} catch (IOException e) {
			LOGGER.error("Couldn't write benchmark results", e);
		}
	}

	private static void command(Minecraft minecraft, String command) {
		MinecraftServer server = minecraft.getSingleplayerServer();
		if (server != null) {
			server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command));
		}
	}
}
