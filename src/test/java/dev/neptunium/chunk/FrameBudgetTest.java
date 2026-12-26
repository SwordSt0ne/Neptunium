package dev.neptunium.chunk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FrameBudgetTest {
	private static final long MILLISECOND = 1_000_000L;

	private final FrameBudget budget = new FrameBudget(10L);
	private long now;
	private long frameLength = 16 * MILLISECOND;

	/** Works on tasks that take the given time until the budget is exhausted, and returns how many were done. */
	private int frame(int tasks, long nanosPerTask) {
		this.now += this.frameLength;
		this.budget.beginFrame(this.now);
		int done = 0;
		while (done < tasks && this.budget.allowsMore()) {
			this.budget.spend(nanosPerTask);
			done++;
		}

		return done;
	}

	@Test
	void stopsWhenTheBudgetIsUsedUp() {
		assertEquals(5, this.frame(20, 2L));
	}

	@Test
	void doesEverythingIfThereIsEnoughTime() {
		assertEquals(4, this.frame(4, 2L));
		assertEquals(4, this.frame(4, 2L));
	}

	@Test
	void alwaysMakesProgress() {
		assertEquals(1, this.frame(5, 1000L));
	}

	@Test
	void growsWhileThereIsABacklog() {
		assertEquals(5, this.frame(100, 2L));
		assertEquals(10, this.frame(100, 2L));
		assertEquals(15, this.frame(100, 2L));
	}

	@Test
	void shrinksBackAfterwards() {
		this.frame(100, 2L);
		this.frame(100, 2L);
		for (int i = 0; i < 3; i++) {
			this.frame(0, 2L);
		}

		assertEquals(5, this.frame(100, 2L));
	}

	@Test
	void isUnlimitedAtAVeryLowFrameRate() {
		this.frame(0, 2L);
		this.frame(0, 2L);
		this.frameLength = 1000 * MILLISECOND;
		this.frame(0, 2L);
		assertEquals(1000, this.frame(1000, 2L));
	}

	@Test
	void doesNotGrowAfterASingleLongFrame() {
		this.frame(0, 2L);
		this.frame(0, 2L);
		this.frameLength = 1000 * MILLISECOND;
		assertEquals(5, this.frame(5, 2L));
		this.frameLength = 16 * MILLISECOND;
		assertEquals(5, this.frame(20, 2L));
	}

	@Test
	void keepsUpWithAConstantOverload() {
		int backlog = 0;
		int largest = 0;
		for (int i = 0; i < 1000; i++) {
			backlog += 20;
			backlog -= this.frame(backlog, 2L);
			largest = Math.max(largest, backlog);
		}

		assertTrue(largest <= 60, "backlog grew to " + largest);
	}
}
