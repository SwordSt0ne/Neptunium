package dev.neptunium.config;

/** A starting point for the options. Selecting one overwrites the individual options. */
public enum Preset {
	/** Looks like vanilla unless the target frame rate can't be reached, and even then it stays close to it. */
	QUALITY,
	/** Looks like vanilla unless the target frame rate can't be reached. */
	BALANCED,
	/** For devices that struggle to run the game at all. Always looks worse than vanilla. */
	POTATO;

	public void apply(NeptuniumConfig config) {
		NeptuniumConfig defaults = new NeptuniumConfig();
		config.adaptiveQuality = true;
		config.targetFps = defaults.targetFps;

		switch (this) {
			case QUALITY -> {
				config.maxRenderScale = 100;
				config.minRenderScale = 75;
				config.sharpen = true;
				config.entityDistance = 100;
				config.blockEntityDistance = 64;
				config.maxParticles = 8000;
				config.ambientParticles = 100;
			}
			case BALANCED -> {
				config.maxRenderScale = defaults.maxRenderScale;
				config.minRenderScale = defaults.minRenderScale;
				config.sharpen = defaults.sharpen;
				config.entityDistance = defaults.entityDistance;
				config.blockEntityDistance = defaults.blockEntityDistance;
				config.maxParticles = defaults.maxParticles;
				config.ambientParticles = defaults.ambientParticles;
			}
			case POTATO -> {
				config.maxRenderScale = 65;
				config.minRenderScale = 35;
				config.sharpen = false;
				config.entityDistance = 70;
				config.blockEntityDistance = 32;
				config.maxParticles = 1000;
				config.ambientParticles = 40;
			}
		}
	}
}
