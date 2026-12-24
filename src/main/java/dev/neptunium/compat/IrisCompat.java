package dev.neptunium.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;

/** Shader packs manage their own render targets and usually have their own render scale. */
public final class IrisCompat {
	private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("iris");

	private IrisCompat() {
	}

	public static boolean isShaderPackInUse() {
		return LOADED && Api.isShaderPackInUse();
	}

	/** Separate class, so that the Iris API is only loaded if Iris is there. */
	private static final class Api {
		private static boolean isShaderPackInUse() {
			return IrisApi.getInstance().isShaderPackInUse();
		}
	}
}
