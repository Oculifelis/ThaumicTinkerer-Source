package com.thaumaturgictinkerer.mixin;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class OptionalMixinWarnings implements IMixinConfigPlugin {
    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        String mixin = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        String handler = switch (mixin) {
            case "NeoTinkersWearMixin", "ModernFoundryWearMixin" -> "tinkerer$preserveWear";
            case "WindowNoFocusMixin" -> "thaumaturgictinkerer$noFocus";
            default -> null;
        };
        if (handler == null) {
            return;
        }
        // Mixin merges the callback method even when it finds no instruction to inject at.
        for (var method : targetClass.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(targetClass.name)
                        && call.name.endsWith("$" + handler)) {
                    return;
                }
            }
        }
        LogUtils.getLogger().warn("{} could not attach to {}. Its hook is disabled.", mixin, targetClassName);
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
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
}
