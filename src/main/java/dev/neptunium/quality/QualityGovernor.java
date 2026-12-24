package dev.neptunium.quality;

/**
 * Decides how much visual quality the current frame budget can pay for.
 *
 * <p>There are three levers. The render scale mostly costs pixels, the view level mostly costs terrain geometry and the
 * detail level (entity, block entity and particle limits) mostly costs CPU time. The lever that matches the bottleneck
 * is moved first, so a slow GPU doesn't cost any entities and a slow CPU doesn't cost any sharpness.
 *
 * <p>This class has no dependency on the game, so that its behaviour can be unit tested.
 */
public final class QualityGovernor {
	/** Highest view and detail level. Level 0 is the lowest quality that is still allowed. */
	public static final int MAX_LEVEL = 4;

	static final int SCALE_STEP = 5;
	/** How long samples are collected for before each decision. */
	static final long INTERVAL_NS = 500_000_000L;
	/** Frames longer than this are hitches (world loading, a suspended laptop) and say nothing about steady load. */
	static final long HITCH_NS = 1_000_000_000L;
	static final int MIN_SAMPLES = 4;

	/** The part of the budget to aim for when lowering quality, so that it doesn't end up right on the edge. */
	private static final double HEADROOM = 0.92;
	/** Quality is only raised if the predicted cost stays below this part of the budget. */
	private static final double RAISE_LIMIT = 0.85;
	private static final double LEVEL_RAISE_LIMIT = 0.70;
	private static final int CALM_BEFORE_SCALE_RAISE = 3;
	private static final int CALM_BEFORE_LEVEL_RAISE = 6;
	/** A lower scale has to save at least this part of the pixel cost, otherwise resolution isn't the bottleneck. */
	private static final double MIN_SCALE_GAIN = 0.25;
	/** How long the scale is left alone after lowering it didn't help. Doubles every time that happens again. */
	private static final int SCALE_LOCK_INTERVALS = 60;
	private static final int MAX_SCALE_LOCK_INTERVALS = 1200;

	private int minScale = 50;
	private int maxScale = 100;
	private double budgetNs = 1e9 / 60.0;

	private int scale = 100;
	private int view = MAX_LEVEL;
	private int detail = MAX_LEVEL;
	private boolean viewAdjustable = true;

	private long windowNs;
	private double cpuSum;
	private double gpuSum;
	private int cpuSamples;
	private int gpuSamples;

	private int calmScale;
	private int calmView;
	private int calmDetail;
	private int scaleLock;
	private int nextScaleLock = SCALE_LOCK_INTERVALS;
	private int probeFromScale;
	private double probeFromCost;

	/**
	 * @param minScale the lowest render scale in percent
	 * @param maxScale the highest render scale in percent
	 * @param targetFps the frame rate to hold
	 * @param viewAdjustable whether lowering the view level has any effect
	 */
	public void configure(int minScale, int maxScale, int targetFps, boolean viewAdjustable) {
		this.maxScale = maxScale;
		this.minScale = Math.min(minScale, maxScale);
		this.budgetNs = 1e9 / Math.max(1, targetFps);
		this.scale = Math.clamp(this.scale, this.minScale, this.maxScale);
		this.viewAdjustable = viewAdjustable;
		if (!viewAdjustable) {
			this.view = MAX_LEVEL;
		}
	}

	public void reset() {
		this.scale = this.maxScale;
		this.view = MAX_LEVEL;
		this.detail = MAX_LEVEL;
		this.calmScale = 0;
		this.calmView = 0;
		this.calmDetail = 0;
		this.scaleLock = 0;
		this.nextScaleLock = SCALE_LOCK_INTERVALS;
		this.probeFromScale = 0;
		this.clearWindow();
	}

	public int scale() {
		return this.scale;
	}

	public int view() {
		return this.view;
	}

	public int detail() {
		return this.detail;
	}

	/**
	 * Records one frame.
	 *
	 * @param intervalNs time since the previous frame, including any waiting
	 * @param cpuNs time the render thread spent working on the frame, excluding waiting
	 */
	public void recordFrame(long intervalNs, long cpuNs) {
		if (intervalNs > HITCH_NS) {
			this.clearWindow();
			return;
		}

		this.windowNs += intervalNs;
		this.cpuSum += cpuNs;
		this.cpuSamples++;

		if (this.windowNs >= INTERVAL_NS && this.cpuSamples >= MIN_SAMPLES) {
			double cpu = this.cpuSum / this.cpuSamples;
			double gpu = this.gpuSamples == 0 ? 0.0 : this.gpuSum / this.gpuSamples;
			this.clearWindow();
			this.evaluate(cpu, gpu);
		}
	}

	/** Records the GPU time of a recently finished frame. If this is never called, the bottleneck is found by trying. */
	public void recordGpuTime(long gpuNs) {
		this.gpuSum += gpuNs;
		this.gpuSamples++;
	}

	private void clearWindow() {
		this.windowNs = 0L;
		this.cpuSum = 0.0;
		this.gpuSum = 0.0;
		this.cpuSamples = 0;
		this.gpuSamples = 0;
	}

	private void evaluate(double cpu, double gpu) {
		double cost = Math.max(cpu, gpu);
		if (this.scaleLock > 0) {
			this.scaleLock--;
		}

		if (this.probeFromScale != 0 && this.finishProbe(cost)) {
			return;
		}

		if (cost > this.budgetNs) {
			this.calmScale = 0;
			this.calmView = 0;
			this.calmDetail = 0;
			this.lower(cpu, gpu, cost);
			return;
		}

		// Raise one lever at a time and in the reverse order of lowering, so that the effect of each step can be measured
		this.calmDetail = cpu < this.budgetNs * LEVEL_RAISE_LIMIT ? this.calmDetail + 1 : 0;
		if (this.detail < MAX_LEVEL && this.calmDetail >= CALM_BEFORE_LEVEL_RAISE) {
			this.detail++;
			this.calmDetail = 0;
			return;
		}

		this.calmView = cost < this.budgetNs * LEVEL_RAISE_LIMIT ? this.calmView + 1 : 0;
		if (this.view < MAX_LEVEL && this.calmView >= CALM_BEFORE_LEVEL_RAISE) {
			this.view++;
			this.calmView = 0;
			return;
		}

		int raised = Math.min(this.maxScale, this.scale + SCALE_STEP);
		double growth = (double) (raised * raised) / (this.scale * this.scale);
		this.calmScale = cost * growth < this.budgetNs * RAISE_LIMIT ? this.calmScale + 1 : 0;
		if (raised > this.scale && this.calmScale >= CALM_BEFORE_SCALE_RAISE) {
			this.scale = raised;
			this.calmScale = 0;
		}
	}

	private void lower(double cpu, double gpu, double cost) {
		// Some drivers make the render thread wait inside of draw calls, and the GPU time includes the time spent waiting
		// for a slow CPU. Unless the difference is clear, lower the scale and see whether that helps.
		boolean cpuLimited = gpu > 0.0 && gpu < cpu * 0.7;
		boolean gpuLimited = gpu > cpu * 1.1;

		if (!cpuLimited && this.scale > this.minScale && this.scaleLock == 0) {
			this.lowerScale(cost);
		} else if (!gpuLimited && this.detail > 0) {
			this.detail--;
		} else if (this.viewAdjustable && this.view > 0) {
			this.view--;
	} else if (this.detail > 0) {
			this.detail--;
		}
	}

	private void lowerScale(double cost) {
		double wanted = this.scale * Math.sqrt(this.budgetNs * HEADROOM / cost);
		int stepped = (int) Math.floor(wanted / SCALE_STEP) * SCALE_STEP;
		this.probeFromScale = this.scale;
		this.probeFromCost = cost;
		this.scale = Math.clamp(stepped, this.minScale, Math.max(this.minScale, this.scale - SCALE_STEP));
	}

	/** Checks whether the last reduction paid off. Undoes it if it didn't: blurry and slow is the worst outcome. */
	private boolean finishProbe(double cost) {
		int previous = this.probeFromScale;
		this.probeFromScale = 0;

		double savedPixels = 1.0 - (double) (this.scale * this.scale) / (previous * previous);
		if (cost > this.budgetNs && cost > this.probeFromCost * (1.0 - savedPixels * MIN_SCALE_GAIN)) {
			this.scale = Math.min(previous, this.maxScale);
			this.scaleLock = this.nextScaleLock;
			this.nextScaleLock = Math.min(this.nextScaleLock * 2, MAX_SCALE_LOCK_INTERVALS);
			return true;
		}

		return false;
	}
}
