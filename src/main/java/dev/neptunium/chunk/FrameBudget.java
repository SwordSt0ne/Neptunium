package dev.neptunium.chunk;

/**
 * Spreads work over several frames. The budget grows for as long as it isn't enough to finish the work, so that the
 * backlog stays small on devices that are too slow for the regular budget.
 */
public final class FrameBudget {
	/** Nobody notices stutters below 5 FPS, for example while the window is in the background. The work would only pile up. */
	private static final long LONG_FRAME = 200_000_000L;

	private final long nanosPerFrame;
	private long lastFrame;
	private long lastFrameLength;
	private long budget;
	private long spent;
	private int overload;
	private boolean exhausted;

	public FrameBudget(long nanosPerFrame) {
		this.nanosPerFrame = nanosPerFrame;
		this.budget = nanosPerFrame;
	}

	/** @param now the current value of {@link System#nanoTime()} */
	public void beginFrame(long now) {
		// Without this, the work would pile up at a very low frame rate, for example while the window is in the background.
		// A single long frame doesn't count, the next one shouldn't be long as well.
		long frameLength = now - this.lastFrame;
		boolean unlimited = Math.min(frameLength, this.lastFrameLength) > LONG_FRAME;
		this.lastFrameLength = frameLength;
		this.lastFrame = now;
		this.overload = this.exhausted ? this.overload + 1 : Math.max(0, this.overload - 1);
		this.exhausted = false;
		this.spent = 0L;
		this.budget = unlimited ? Long.MAX_VALUE : this.nanosPerFrame * (1 + this.overload);
	}

	/** Always allows some work in every frame. */
	public boolean allowsMore() {
		if (this.spent < this.budget) {
			return true;
		}

		this.exhausted = true;
		return false;
	}

	public void spend(long nanos) {
		this.spent += nanos;
	}
}
