package dev.neptunium.mixin;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Allows to turn off single features for troubleshooting, for example {@code -Dneptunium.disable=Util,ClientLevel}. */
public final class NeptuniumMixinPlugin implements IMixinConfigPlugin {
	private static final Set<String> DISABLED = Set.copyOf(Arrays.asList(System.getProperty("neptunium.disable", "").trim().split("\\s*,\\s*")));

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		String name = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
		return !DISABLED.contains(name.replaceFirst("Mixin$", ""));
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
