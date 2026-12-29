package com.thaumaturgictinkerer.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets = "modernmods.modernfoundry.library.tools.helper.ToolDamageUtil", remap = false)
public abstract class ModernFoundryWearMixin {
    @Inject(method = "directDamage(Lmodernmods/modernfoundry/library/tools/nbt/IToolStackView;ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void tinkerer$preserveWear(modernmods.modernfoundry.library.tools.nbt.IToolStackView tool, int damage, net.minecraft.world.entity.LivingEntity user,
                                 net.minecraft.world.item.ItemStack stack, CallbackInfoReturnable<Boolean> ci) {
        if (damage > 0 && com.thaumaturgictinkerer.TTConfig.kami() && com.thaumaturgictinkerer.compat.ModernFoundryIchorium.parts(tool) >= 2) ci.setReturnValue(false);
    }
}
