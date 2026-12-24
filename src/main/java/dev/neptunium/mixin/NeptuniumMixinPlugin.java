package dev.neptunium.mixin;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Leaves out the features that another installed mod already provides. */
public final class NeptuniumMixinPlugin implements IMixinConfigPlugin {
	private static final Map<String, String> PROVIDED_BY = Map.of(
		"FramerateLimitTrackerMixin", "dynamic_fps"
	);

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		String mod = PROVIDED_BY.get(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1));
		return mod == null || !FabricLoader.getInstance().isModLoaded(mod);
	}

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
