package com.thaumaturgictinkerer.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets = "modernmods.modernfoundry.library.tools.helper.ToolDamageUtil", remap = false)
public abstract class ModernFoundryWearMixin {
    @Inject(method = "directDamage", at = @At("HEAD"), cancellable = true, remap = false)
    private static void preserve(modernmods.modernfoundry.library.tools.nbt.IToolStackView tool, int damage, net.minecraft.world.entity.LivingEntity user,
                                 net.minecraft.world.item.ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (damage > 0 && com.thaumaturgictinkerer.compat.ModernFoundryIchorium.parts(tool) >= 2) ci.setReturnValue(false);
    }
}
