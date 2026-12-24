package dev.neptunium.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** All options. The field names are the names used in {@code config/neptunium.json}. */
public final class NeptuniumConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("Neptunium");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static final int LOWEST_RENDER_SCALE = 25;
	/** {@link #unfocusedFps} value that turns the limit off. */
	public static final int UNFOCUSED_UNLIMITED = 0;

	/** Lower the quality while the target frame rate can't be reached, and raise it again when there is room. */
	public boolean adaptiveQuality = true;
	public int targetFps = 60;

	/** Resolution of the world in percent of the window. The GUI and the hand always use the full resolution. */
	public int maxRenderScale = 100;
	/** How far {@link #adaptiveQuality} may lower the resolution. */
	public int minRenderScale = 50;
	public boolean sharpen = true;

	/** Percentage that is applied on top of the vanilla entity distance. */
	public int entityDistance = 100;
	/** In blocks. 64 is what vanilla uses for nearly everything. */
	public int blockEntityDistance = 64;

	public int maxParticles = 4000;
	/** Percentage of the vanilla rate at which blocks spawn ambient particles, such as smoke from torches. */
	public int ambientParticles = 100;

	public int unfocusedFps = 15;

	public static NeptuniumConfig load(Path path) {
		NeptuniumConfig config = null;

		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path)) {
				config = GSON.fromJson(reader, NeptuniumConfig.class);
			} catch (IOException | JsonParseException e) {
				LOGGER.error("Couldn't read {}, using the default options", path, e);
				return new NeptuniumConfig();
			}
		}

		if (config == null) {
			config = new NeptuniumConfig();
			config.save(path);
		}

		config.validate();
		return config;
	}

	public void save(Path path) {
		try {
			Files.createDirectories(path.getParent());
			Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
			Files.writeString(temporary, GSON.toJson(this));
			Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			LOGGER.error("Couldn't save {}", path, e);
		}
	}

	/** Brings hand-edited values back into the supported range. */
	public void validate() {
		this.targetFps = Math.clamp(this.targetFps, 20, 240);
		this.maxRenderScale = Math.clamp(this.maxRenderScale, LOWEST_RENDER_SCALE, 100);
		this.minRenderScale = Math.clamp(this.minRenderScale, LOWEST_RENDER_SCALE, 100);
		this.entityDistance = Math.clamp(this.entityDistance, 25, 100);
		this.blockEntityDistance = Math.clamp(this.blockEntityDistance, 16, 64);
		this.maxParticles = Math.clamp(this.maxParticles, 0, 16384);
		this.ambientParticles = Math.clamp(this.ambientParticles, 0, 100);
		this.unfocusedFps = Math.clamp(this.unfocusedFps, UNFOCUSED_UNLIMITED, 240);
	}
}
