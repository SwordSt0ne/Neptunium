package dev.neptunium.render;

import java.util.function.LongConsumer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL33C;

/**
 * Measures the GPU time of whole frames without ever waiting for the GPU.
 *
 * <p>Uses timestamps instead of {@code GL_TIME_ELAPSED}, because only one elapsed time query can be active at a time
 * and the game's own GPU utilization counter already uses it.
 */
public final class GpuTimer {
	/** Frames that can be in flight. If the GPU falls further behind than this, frames are simply not measured. */
	private static final int SLOTS = 6;

	private final int[] begin = new int[SLOTS];
	private final int[] end = new int[SLOTS];
	private boolean initialized;
	private boolean supported;
	private boolean recording;
	private int head;
	private int pending;

	public void beginFrame() {
		if (!this.initialized) {
			this.initialize();
		}

		this.recording = this.supported && this.pending < SLOTS;
		if (this.recording) {
			GL33C.glQueryCounter(this.begin[this.head], GL33C.GL_TIMESTAMP);
		}
	}

	public void endFrame() {
		if (this.recording) {
			this.recording = false;
			GL33C.glQueryCounter(this.end[this.head], GL33C.GL_TIMESTAMP);
			this.head = (this.head + 1) % SLOTS;
			this.pending++;
		}
	}

	/** Passes on the times, in nanoseconds, of all frames that the GPU has finished since the last call. */
	public void poll(LongConsumer consumer) {
		while (this.pending > 0) {
			int slot = Math.floorMod(this.head - this.pending, SLOTS);
			if (GL15C.glGetQueryObjecti(this.end[slot], GL15C.GL_QUERY_RESULT_AVAILABLE) == 0) {
				return;
			}

			long time = GL33C.glGetQueryObjecti64(this.end[slot], GL15C.GL_QUERY_RESULT)
				- GL33C.glGetQueryObjecti64(this.begin[slot], GL15C.GL_QUERY_RESULT);
			this.pending--;
			if (time > 0L) {
				consumer.accept(time);
			}
		}
	}

	private void initialize() {
		this.initialized = true;
		this.supported = GL.getCapabilities().OpenGL33
			&& GL15C.glGetQueryi(GL33C.GL_TIMESTAMP, GL15C.GL_QUERY_COUNTER_BITS) > 0;
		if (this.supported) {
			GL15C.glGenQueries(this.begin);
			GL15C.glGenQueries(this.end);
		}
	}
}
