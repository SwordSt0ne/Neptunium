package dev.neptunium.chunk;

/**
 * Spreads work over several frames. The budget grows for as long as it isn't enough to finish the work, so that the
 * backlog stays small on devices that are too slow for the regular budget.
 */
public final class FrameBudget {
	private final long nanosPerFrame;
	private long spent;
	private int overload;
	private boolean exhausted;

	public FrameBudget(long nanosPerFrame) {
		this.nanosPerFrame = nanosPerFrame;
	}

	public void beginFrame() {
		this.overload = this.exhausted ? this.overload + 1 : Math.max(0, this.overload - 1);
		this.exhausted = false;
		this.spent = 0L;
	}

	/** Always allows some work in every frame. */
	public boolean allowsMore() {
		if (this.spent < this.nanosPerFrame * (1 + this.overload)) {
			return true;
		}

		this.exhausted = true;
		return false;
	}

	public void spend(long nanos) {
		this.spent += nanos;
	}
}
