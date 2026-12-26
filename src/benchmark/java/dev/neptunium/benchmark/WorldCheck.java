package dev.neptunium.benchmark;

import java.util.zip.CRC32;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Makes sure that changes in chunks that were only just loaded are saved. The scene {@code edit} changes some of them
 * and moves away, so that they are unloaded. The scene {@code check} has to print the same lines after a restart.
 *
 * <p>The scene {@code furnace} places furnaces that never finish. The scene {@code cook} prints their progress after a
 * restart and moves away. Running {@code cook} again has to continue from there.
 */
final class WorldCheck {
	private static final Logger LOGGER = LoggerFactory.getLogger("Neptunium Benchmark");
	/** In chunks. The furthest ones are loaded, but too far away to be ticking. */
	private static final int[] OFFSETS = {-14, -9, -3, 0, 4, 11, 15};
	private static final int Y = 150;

	/** Seconds until the chunks are changed again, and until they are unloaded. */
	private static final double SECOND_EDIT = Double.parseDouble(System.getProperty("benchmark.secondEdit", "5"));
	private static final double LEAVE = Double.parseDouble(System.getProperty("benchmark.leave", "11"));

	private static int step;

	private WorldCheck() {
	}

	static void onFrame(Minecraft minecraft, String scene, double seconds) {
		if (scene.equals("edit")) {
			if (step == 0) {
				step++;
				forEach((index, pos) -> {
					set(minecraft, pos, "glowstone");
					set(minecraft, pos.above(3), "chest{Items:[{Slot:0b,id:\"minecraft:diamond\",count:1}]}");
				});
			} else if (step == 1 && seconds > SECOND_EDIT) {
				step++;
				forEach((index, pos) -> {
					Benchmark.command(minecraft, "item replace block " + coordinates(pos.above(3)) + " container.5 with emerald " + (index % 60 + 1));
					if (index % 2 == 0) {
						set(minecraft, pos.above(6), "gold_block");
					} else {
						set(minecraft, pos, "sea_lantern");
					}
				});
			} else if (step == 2 && seconds > LEAVE - 0.5) {
				step++;
				print(minecraft);
			} else if (step == 3 && seconds > LEAVE) {
				step++;
				Benchmark.moveAway(minecraft.player);
			}
		} else if (scene.equals("furnace")) {
			if (step == 0) {
				step++;
				forEach((index, pos) -> set(minecraft, pos, "furnace[lit=true]{cooking_total_time:30000s,lit_time_remaining:30000s,lit_total_time:30000s,"
					+ "Items:[{Slot:0b,id:\"minecraft:raw_iron\",count:64}]}"));
			} else if (step == 1 && seconds > LEAVE) {
				step++;
				Benchmark.moveAway(minecraft.player);
			}
		} else if (scene.equals("cook")) {
			if (step == 0) {
				step++;
				printFurnaces(minecraft, "start");
			} else if (step == 1 && seconds > LEAVE) {
				step++;
				printFurnaces(minecraft, "end");
				Benchmark.moveAway(minecraft.player);
			}
		} else if (scene.equals("check") && step == 0) {
			step++;
			print(minecraft);
		}
	}

	private interface Action {
		void run(int index, BlockPos pos);
	}

	/** The positions are at the edge of their chunk, so that the light of the neighbors changes as well. */
	private static void forEach(Action action) {
		int index = 0;
		for (int x : OFFSETS) {
			for (int z : OFFSETS) {
				action.run(index++, new BlockPos(x * 16 + 15, Y, z * 16));
			}
		}
	}

	private static void printFurnaces(Minecraft minecraft, String when) {
		MinecraftServer server = minecraft.getSingleplayerServer();
		server.execute(() -> {
			ServerLevel level = server.overworld();
			StringBuilder progress = new StringBuilder();
			forEach((index, pos) -> {
				BlockEntity furnace = level.getBlockEntity(pos);
				progress.append(' ').append(furnace == null ? "none" : furnace.saveWithoutMetadata(level.registryAccess()).getShortOr("cooking_time_spent", (short) -1));
			});
			LOGGER.info("COOK {}{}", when, progress);
		});
	}

	private static void print(Minecraft minecraft) {
		MinecraftServer server = minecraft.getSingleplayerServer();
		server.execute(() -> {
			ServerLevel level = server.overworld();
			forEach((index, pos) -> {
				BlockEntity chest = level.getBlockEntity(pos.above(3));
				CRC32 light = new CRC32();
				for (BlockPos other : BlockPos.betweenClosed(pos.offset(-15, -15, -15), pos.offset(15, 15, 15))) {
					light.update(level.getBrightness(LightLayer.BLOCK, other) << 4 | level.getBrightness(LightLayer.SKY, other));
				}

				LOGGER.info("CHECK {} {} {} {} light {} {}", index, level.getBlockState(pos), level.getBlockState(pos.above(6)),
					chest == null ? "no chest" : chest.saveWithoutMetadata(level.registryAccess()),
					level.getBrightness(LightLayer.BLOCK, pos.offset(5, 0, 0)), Long.toHexString(light.getValue()));
			});
		});
	}

	private static void set(Minecraft minecraft, BlockPos pos, String block) {
		Benchmark.command(minecraft, "setblock " + coordinates(pos) + " " + block);
	}

	private static String coordinates(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}
}
