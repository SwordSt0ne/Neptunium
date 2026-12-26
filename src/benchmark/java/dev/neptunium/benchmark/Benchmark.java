package dev.neptunium.benchmark;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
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
 * Development-only benchmark for stutters while chunks are loading. Runs a fixed set of scenes in a fixed-seed world,
 * writes the results to {@code benchmark.json} in the run directory and closes the game.
 *
 * <p>The scenes {@code edit} and {@code check} don't measure anything, see {@link WorldCheck}.
 *
 * <p>For measuring multiplayer, one game can host its world with {@code -Dbenchmark.host=<port>} for the duration of its
 * scene, for example {@code idle}. Another one joins it with {@code -Dbenchmark.join=<port>}.
 *
 * <p>This is deliberately independent of Neptunium itself, so that the same jar can measure the game without it.
 */
public final class Benchmark {
	private static final Logger LOGGER = LoggerFactory.getLogger("Neptunium Benchmark");
	private static final String[] SCENES = System.getProperty("benchmark.scenes", "fly,teleport").split(",");
	private static final String WORLD = "benchmark";
	private static final long SEED = Long.getLong("benchmark.seed", 8675309L);
	private static final double SETTLE_SECONDS = Double.parseDouble(System.getProperty("benchmark.settle", "12"));
	private static final double MEASURE_SECONDS = Double.parseDouble(System.getProperty("benchmark.measure", "20"));
	/** In blocks per second. An elytra with rockets reaches about 33. */
	private static final double SPEED = Double.parseDouble(System.getProperty("benchmark.speed", "33"));
	private static final double FLY_HEIGHT = 140.0;
	private static final double TELEPORT_DISTANCE = 1500.0;

	/** Leaves out all draw calls, as if the GPU was infinitely fast. Only what happens on the CPU is measured then. */
	public static final boolean SKIP_DRAWS = Boolean.getBoolean("benchmark.skipDraws");

	private static final int HOST_PORT = Integer.getInteger("benchmark.host", 0);
	private static final int JOIN_PORT = Integer.getInteger("benchmark.join", 0);

	private enum State {
		TITLE, LOADING, SETTLE, MEASURE, DONE
	}

	private static final JsonObject RESULTS = new JsonObject();
	private static final FrameLog FRAMES = new FrameLog();
	private static State state = State.TITLE;
	private static int scene;
	private static double startX;
	private static double startZ;
	private static long stateStart;
	private static long lastFrame;
	private static long lastGc;
	private static int chunks;

	private Benchmark() {
	}

	public static void onChunkReady() {
		chunks++;
	}

	/** Called once at the end of every frame. */
	public static void onFrame(Minecraft minecraft) {
		long now = System.nanoTime();
		double elapsed = (now - stateStart) / 1e9;

		switch (state) {
			case TITLE -> {
				if (minecraft.screen instanceof TitleScreen && minecraft.getOverlay() == null) {
					enter(State.LOADING);
					if (JOIN_PORT == 0) {
						openWorld(minecraft);
					} else {
						String address = "127.0.0.1:" + JOIN_PORT;
						ConnectScreen.startConnecting(minecraft.screen, minecraft, ServerAddress.parseString(address),
							new ServerData("benchmark", address, ServerData.Type.OTHER), false, null);
					}
				}
			}
			case LOADING -> {
				if (minecraft.level != null && minecraft.player != null && minecraft.screen == null) {
					setUpWorld(minecraft);
					if (HOST_PORT != 0) {
						// Only for the local test, the players of the benchmark don't have accounts.
						minecraft.getSingleplayerServer().setUsesAuthentication(false);
						LOGGER.info("HOSTING {}", minecraft.getSingleplayerServer().publishServer(GameType.CREATIVE, true, HOST_PORT));
					}

					startX = 8.0;
					startZ = 8.0;
					teleportOnServer(minecraft.player);
					enter(State.SETTLE);
				}
			}
			case SETTLE -> {
				hover(minecraft.player, startX, startZ);
				if (elapsed > SETTLE_SECONDS) {
					FRAMES.clear();
					chunks = 0;
					lastGc = gcMillis();
					enter(State.MEASURE);
					startScene(minecraft.player);
				}
			}
			case MEASURE -> {
				long gc = gcMillis();
				FRAMES.add(now - lastFrame, gc - lastGc, chunks);
				SlowFrameEvent.record(SCENES[scene], now - lastFrame);
				lastGc = gc;
				chunks = 0;
				WorldCheck.onFrame(minecraft, SCENES[scene], elapsed);
				if (SCENES[scene].equals("fly")) {
					hover(minecraft.player, startX + elapsed * SPEED, startZ);
				} else {
					hover(minecraft.player, startX, startZ);
				}

				if (elapsed > MEASURE_SECONDS) {
					finishScene(minecraft);
				}
			}
			case DONE -> {
				if (elapsed > 1.0) {
					minecraft.stop();
				}
			}
		}

		lastFrame = System.nanoTime();
	}

	private static void enter(State next) {
		state = next;
		stateStart = System.nanoTime();
	}

	static void moveAway(LocalPlayer player) {
		startZ += TELEPORT_DISTANCE;
		if (JOIN_PORT == 0) {
			hover(player, startX, startZ);
		} else {
			teleportOnServer(player);
		}
	}

	private static void startScene(LocalPlayer player) {
		if (SCENES[scene].equals("teleport")) {
			moveAway(player);
		}
	}

	/** Other servers than the one in singleplayer don't let players move this far on their own. */
	private static void teleportOnServer(LocalPlayer player) {
		if (JOIN_PORT != 0) {
			player.connection.sendCommand("tp @s " + startX + " " + FLY_HEIGHT + " " + startZ);
		}
	}

	private static void hover(LocalPlayer player, double x, double z) {
		if (JOIN_PORT != 0 && player.position().distanceToSqr(x, FLY_HEIGHT, z) > 100.0 * 100.0) {
			return;
		}

		player.getAbilities().flying = true;
		player.setDeltaMovement(0.0, 0.0, 0.0);
		player.setPos(x, FLY_HEIGHT, z);
		player.xo = player.xOld = x;
		player.yo = player.yOld = FLY_HEIGHT;
		player.zo = player.zOld = z;
		player.setYRot(-90.0F);
		player.yRotO = -90.0F;
		player.setXRot(20.0F);
		player.xRotO = 20.0F;
	}

	/** Reuses the world of an earlier run if there is one, so that world generation doesn't affect the results. */
	private static void openWorld(Minecraft minecraft) {
		if (minecraft.getLevelSource().levelExists(WORLD)) {
			minecraft.createWorldOpenFlows().openWorld(WORLD, () -> LOGGER.error("Couldn't open the benchmark world"));
			return;
		}

		LevelSettings settings = new LevelSettings("benchmark", GameType.CREATIVE, false, Difficulty.NORMAL, true,
			new GameRules(FeatureFlags.DEFAULT_FLAGS), WorldDataConfiguration.DEFAULT);
		minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(SEED, true, false),
			WorldPresets::createNormalWorldDimensions, new TitleScreen());
	}

	private static void setUpWorld(Minecraft minecraft) {
		command(minecraft, "gamerule advance_time false");
		command(minecraft, "gamerule advance_weather false");
		command(minecraft, "gamerule spawn_mobs false");
		command(minecraft, "gamerule random_tick_speed 0");
		command(minecraft, "time set 6000");
		command(minecraft, "weather clear");
	}

	private static void finishScene(Minecraft minecraft) {
		String name = SCENES[scene];
		JsonObject result = FRAMES.summarize();
		List<String> worst = FRAMES.worst(8);
		RESULTS.add(name, result);
		LOGGER.info("RESULT {} {}", name, result);
		worst.forEach(line -> LOGGER.info("WORST {} {}", name, line));
		Screenshot.grab(minecraft.gameDirectory, "bench_" + name + ".png", minecraft.getMainRenderTarget(), 1, message -> {
		});

		if (++scene < SCENES.length) {
			enter(State.SETTLE);
		} else {
			writeResults(minecraft.gameDirectory.toPath().resolve("benchmark.json"));
			enter(State.DONE);
		}
	}

	private static long gcMillis() {
		long millis = 0L;
		for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
			millis += bean.getCollectionTime();
		}

		return millis;
	}

	private static void writeResults(Path path) {
		try {
			Files.writeString(path, new GsonBuilder().setPrettyPrinting().create().toJson(RESULTS));
		} catch (IOException e) {
			LOGGER.error("Couldn't write benchmark results", e);
		}
	}

	static void command(Minecraft minecraft, String command) {
		MinecraftServer server = minecraft.getSingleplayerServer();
		if (server != null) {
			server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command));
		}
	}
}
