package dev.neptunium.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.neptunium.Neptunium;
import dev.neptunium.compat.IrisCompat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Renders the world into a smaller target and stretches the result over the window.
 *
 * <p>While the world is being rendered, {@link Minecraft#getMainRenderTarget()} returns the smaller target. Everything
 * that renders the world, including Sodium, asks for the main target there, so none of it has to know about this.
 */
public final class WorldScaler {
	private static final Logger LOGGER = LoggerFactory.getLogger("Neptunium");

	private static final Identifier SHADER = Identifier.fromNamespaceAndPath("neptunium", "upscale");
	private static final RenderPipeline SMOOTH = pipeline("upscale_smooth").build();
	private static final RenderPipeline SHARP = pipeline("upscale_sharp").withShaderDefine("SHARPEN", 6.0F).build();

	@Nullable
	private static RenderTarget target;
	private static boolean active;
	private static boolean broken;

	private WorldScaler() {
	}

	private static RenderPipeline.Builder pipeline(String name) {
		return RenderPipeline.builder()
			.withLocation(Identifier.fromNamespaceAndPath("neptunium", "pipeline/" + name))
			.withVertexShader(SHADER)
			.withFragmentShader(SHADER)
			.withSampler("InSampler")
			.withoutBlend()
			.withDepthWrite(false)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
	}

	/** The target that replaces the main one, or null if the main one should be used. */
	@Nullable
	public static RenderTarget override() {
		return active ? target : null;
	}

	public static boolean isAvailable() {
		return !broken && !IrisCompat.isShaderPackInUse();
	}

	public static void render(Minecraft minecraft, Runnable renderWorld) {
		int scale = Neptunium.renderScale();
		if (scale >= 100 || active || !isAvailable() || minecraft.gameRenderer.isPanoramicMode()) {
			release();
			renderWorld.run();
			return;
		}

		RenderPipeline pipeline = Neptunium.config().sharpen ? SHARP : SMOOTH;
		// The result is cached until the next resource reload. Doing this here instead of letting the game do it on first
		// use means that the shader is read from the mod itself and doesn't depend on any resource pack.
		if (!RenderSystem.getDevice().precompilePipeline(pipeline, WorldScaler::readShader).isValid()) {
			LOGGER.error("Couldn't compile the upscaling shader, render scale is turned off");
			broken = true;
			renderWorld.run();
			return;
		}

		RenderTarget main = minecraft.getMainRenderTarget();
		resize(Math.max(1, main.width * scale / 100), Math.max(1, main.height * scale / 100));

		active = true;
		try {
			renderWorld.run();
		} finally {
			active = false;
		}

		upscale(target, main, pipeline);
	}

	private static void resize(int width, int height) {
		if (target == null) {
			target = new TextureTarget("Neptunium world", width, height, true);
		} else if (target.width != width || target.height != height) {
			target.resize(width, height);
		}
	}

	private static void release() {
		if (target != null && !active) {
			target.destroyBuffers();
			target = null;
		}
	}

	private static void upscale(RenderTarget from, RenderTarget to, RenderPipeline pipeline) {
		try (RenderPass pass = RenderSystem.getDevice()
				.createCommandEncoder()
				.createRenderPass(() -> "Neptunium upscale", to.getColorTextureView(), OptionalInt.empty())) {
			pass.setPipeline(pipeline);
			RenderSystem.bindDefaultUniforms(pass);
			pass.bindTexture("InSampler", from.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			pass.draw(0, 3);
		}
	}

	@Nullable
	private static String readShader(Identifier id, ShaderType type) {
		String path = "/assets/" + id.getNamespace() + "/shaders/" + id.getPath() + (type == ShaderType.VERTEX ? ".vsh" : ".fsh");
		try (InputStream stream = WorldScaler.class.getResourceAsStream(path)) {
			return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LOGGER.error("Couldn't read {}", path, e);
			return null;
		}
	}
}
