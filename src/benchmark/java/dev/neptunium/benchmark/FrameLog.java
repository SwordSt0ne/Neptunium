package dev.neptunium.benchmark;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The frames of one scene, with the time of every {@link Stage}. */
final class FrameLog {
	private static final Stage[] STAGES = Stage.values();

	private record Frame(long total, long[] stages, long gc, int chunks) {
	}

	private final List<Frame> frames = new ArrayList<>();

	void clear() {
		this.frames.clear();
		for (Stage stage : STAGES) {
			stage.take();
		}
	}

	void add(long nanos, long gcMillis, int chunks) {
		long[] stages = new long[STAGES.length];
		for (Stage stage : STAGES) {
			stages[stage.ordinal()] = stage.take();
		}

		this.frames.add(new Frame(nanos, stages, gcMillis, chunks));
	}

	JsonObject summarize() {
		long[] sorted = this.frames.stream().mapToLong(Frame::total).sorted().toArray();
		long total = Arrays.stream(sorted).sum();
		JsonObject result = new JsonObject();
		result.addProperty("frames", sorted.length);
		result.addProperty("chunks", this.frames.stream().mapToInt(Frame::chunks).sum());
		result.addProperty("fps", round(sorted.length * 1e9 / total));
		result.addProperty("median_ms", ms(sorted[sorted.length / 2]));
		result.addProperty("p99_ms", ms(sorted[(int) (sorted.length * 0.99)]));
		result.addProperty("p999_ms", ms(sorted[(int) (sorted.length * 0.999)]));
		result.addProperty("max_ms", ms(sorted[sorted.length - 1]));
		for (int limit : new int[] {20, 33, 50, 100}) {
			result.addProperty("over_" + limit + "ms", Arrays.stream(sorted).filter(nanos -> nanos > limit * 1_000_000L).count());
		}

		// How long the game was stuck beyond what a steady 50 FPS would need.
		result.addProperty("stutter_ms", ms(Arrays.stream(sorted).map(nanos -> Math.max(0L, nanos - 20_000_000L)).sum()));
		result.addProperty("chunks_ready_s", this.secondsUntilReady());
		result.addProperty("gc_ms", this.frames.stream().mapToLong(Frame::gc).sum());
		for (Stage stage : STAGES) {
			long[] values = this.frames.stream().mapToLong(frame -> frame.stages[stage.ordinal()]).sorted().toArray();
			result.addProperty(stage.name().toLowerCase(Locale.ROOT), String.format(Locale.ROOT, "total %.0f, p99 %.2f, max %.2f",
				Arrays.stream(values).sum() / 1e6, values[(int) (values.length * 0.99)] / 1e6, values[values.length - 1] / 1e6));
		}

		return result;
	}

	/** Time until 95% of the chunks could be rendered. */
	private double secondsUntilReady() {
		int remaining = (int) (this.frames.stream().mapToInt(Frame::chunks).sum() * 0.95);
		long elapsed = 0L;
		for (Frame frame : this.frames) {
			elapsed += frame.total;
			remaining -= frame.chunks;
			if (remaining <= 0) {
				break;
			}
		}

		return round(elapsed / 1e9);
	}

	List<String> worst(int count) {
		return this.frames.stream().sorted(Comparator.comparingLong(Frame::total).reversed()).limit(count).map(frame -> {
			StringBuilder line = new StringBuilder(String.format(Locale.ROOT, "%.1f ms: chunks %d, gc %d", frame.total / 1e6, frame.chunks, frame.gc));
			for (Stage stage : STAGES) {
				line.append(String.format(Locale.ROOT, ", %s %.1f", stage.name().toLowerCase(Locale.ROOT), frame.stages[stage.ordinal()] / 1e6));
			}

			return line.toString();
		}).toList();
	}

	private static double ms(long nanos) {
		return round(nanos / 1e6);
	}

	private static double round(double value) {
		return Math.round(value * 100.0) / 100.0;
	}
}
