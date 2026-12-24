package dev.neptunium.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs the governor against simulated devices. All times are in milliseconds. */
class QualityGovernorTest {
	private static final int TARGET_FPS = 60;
	private static final double BUDGET = 1000.0 / TARGET_FPS;

	private QualityGovernor governor;

	@BeforeEach
	void setUp() {
		this.governor = new QualityGovernor();
		this.governor.configure(50, 100, TARGET_FPS, true);
	}

	/** Cost of a frame, depending on the quality that the governor currently picks. */
	private interface Device {
		double cpu(QualityGovernor governor);

		double gpu(QualityGovernor governor);
	}

	private static Device device(double cpuFixed, double cpuDetail, double gpuFixed, double gpuPixels, double gpuTerrain) {
		return new Device() {
			@Override
			public double cpu(QualityGovernor governor) {
				return cpuFixed + cpuDetail * (0.4 + 0.6 * governor.detail() / QualityGovernor.MAX_LEVEL);
			}

			@Override
			public double gpu(QualityGovernor governor) {
				double pixels = governor.scale() * governor.scale() / 10000.0;
				double terrain = 0.3 + 0.7 * governor.view() / QualityGovernor.MAX_LEVEL;
				return gpuFixed + gpuPixels * pixels + gpuTerrain * terrain;
			}
		};
	}

	private void run(Device device, double seconds) {
		this.run(device, seconds, true);
	}

	private void run(Device device, double seconds, boolean gpuTimer) {
		for (double time = 0.0; time < seconds * 1000.0; ) {
			double cpu = device.cpu(this.governor);
			double gpu = device.gpu(this.governor);
			double interval = Math.max(BUDGET, Math.max(cpu, gpu));
			if (gpuTimer) {
				this.governor.recordGpuTime((long) (gpu * 1e6));
			}

			this.governor.recordFrame((long) (interval * 1e6), (long) (cpu * 1e6));
			time += interval;
		}
	}

	private double cost(Device device) {
		return Math.max(device.cpu(this.governor), device.gpu(this.governor));
	}

	@Test
	void fastDeviceKeepsFullQuality() {
		this.run(device(3.0, 3.0, 2.0, 5.0, 3.0), 60.0);
		assertEquals(100, this.governor.scale());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.view());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.detail());
	}

	@Test
	void slowPixelsOnlyLowerTheScale() {
		Device device = device(4.0, 2.0, 2.0, 25.0, 3.0);
		this.run(device, 20.0);
		assertTrue(this.cost(device) <= BUDGET, "target not reached: " + this.cost(device));
		assertTrue(this.governor.scale() < 100);
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.view());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.detail());
	}

	@Test
	void slowTerrainKeepsTheResolution() {
		Device device = device(4.0, 2.0, 1.0, 1.0, 20.0);
		this.run(device, 20.0);
		assertTrue(this.cost(device) <= BUDGET, "target not reached: " + this.cost(device));
		assertEquals(100, this.governor.scale());
		assertTrue(this.governor.view() < QualityGovernor.MAX_LEVEL);
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.detail());
	}

	@Test
	void slowCpuOnlyLowersTheDetail() {
		Device device = device(8.0, 12.0, 1.0, 3.0, 2.0);
		this.run(device, 20.0);
		assertTrue(this.cost(device) <= BUDGET, "target not reached: " + this.cost(device));
		assertEquals(100, this.governor.scale());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.view());
		assertTrue(this.governor.detail() < QualityGovernor.MAX_LEVEL);
	}

	@Test
	void findsTheBottleneckWithoutGpuTimer() {
		Device device = device(8.0, 12.0, 1.0, 3.0, 2.0);
		this.run(device, 20.0, false);
		assertTrue(this.cost(device) <= BUDGET, "target not reached: " + this.cost(device));
		assertEquals(100, this.governor.scale());
	}

	@Test
	void hopelesslySlowDeviceEndsAtTheLimits() {
		this.run(device(40.0, 20.0, 40.0, 60.0, 40.0), 60.0);
		assertEquals(50, this.governor.scale());
		assertEquals(0, this.governor.view());
		assertEquals(0, this.governor.detail());
	}

	@Test
	void qualityReturnsWhenTheLoadIsGone() {
		this.run(device(8.0, 15.0, 5.0, 40.0, 20.0), 30.0);
		assertTrue(this.governor.scale() < 100);
		this.run(device(2.0, 2.0, 1.0, 4.0, 2.0), 60.0);
		assertEquals(100, this.governor.scale());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.view());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.detail());
	}

	@Test
	void doesNotOscillate() {
		Device device = device(4.0, 2.0, 2.0, 25.0, 3.0);
		this.run(device, 20.0);
		int changes = 0;
		int scale = this.governor.scale();
		for (int i = 0; i < 120; i++) {
			this.run(device, 0.5);
			if (this.governor.scale() != scale) {
				scale = this.governor.scale();
				changes++;
			}
		}

		assertEquals(0, changes);
	}

	@Test
	void singleHitchIsIgnored() {
		this.governor.recordFrame(3_000_000_000L, 3_000_000_000L);
		this.run(device(3.0, 3.0, 2.0, 5.0, 3.0), 5.0);
		assertEquals(100, this.governor.scale());
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.detail());
	}

	@Test
	void staysInsideTheConfiguredScale() {
		this.governor.configure(70, 80, TARGET_FPS, true);
		this.governor.reset();
		assertEquals(80, this.governor.scale());
		this.run(device(1.0, 1.0, 1.0, 100.0, 1.0), 20.0);
		assertEquals(70, this.governor.scale());
	}

	@Test
	void doesNotTouchTheViewIfThatIsPointless() {
		this.governor.configure(50, 100, TARGET_FPS, false);
		this.run(device(40.0, 20.0, 40.0, 60.0, 40.0), 60.0);
		assertEquals(QualityGovernor.MAX_LEVEL, this.governor.view());
	}
}
